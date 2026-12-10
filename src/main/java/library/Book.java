package library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents one book title and its current loan / reservation state.
 * The ISBN is immutable because it is the unique identifier in the library.
 */
public class Book {
    private final String isbn;
    private String title;
    private String author;
    private int year;
    private boolean available;
    private String borrowedBy;
    private LocalDate dueDate;
    private final ArrayList<String> reservationQueue;

    public Book(String isbn, String title, String author, int year) {
        this.isbn = requireText(isbn, "ISBN").toUpperCase();
        if (!(this.isbn.matches("[0-9]{9}[0-9X]") || this.isbn.matches("[0-9]{13}"))) {
            throw new IllegalArgumentException("ISBN must be a valid 10-character ISBN-10 or 13-digit ISBN-13.");
        }
        setTitle(title);
        setAuthor(author);
        setYear(year);
        this.available = true;
        this.borrowedBy = null;
        this.dueDate = null;
        this.reservationQueue = new ArrayList<>();
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "Title");
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = requireText(author, "Author");
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        if (year < 1 || year > LocalDate.now().getYear() + 1) {
            throw new IllegalArgumentException("Publication year is outside the accepted range.");
        }
        this.year = year;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getBorrowedBy() {
        return borrowedBy;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public List<String> getReservationQueue() {
        return Collections.unmodifiableList(reservationQueue);
    }

    public boolean isOverdue(LocalDate onDate) {
        Objects.requireNonNull(onDate, "Date cannot be null.");
        return !available && dueDate != null && onDate.isAfter(dueDate);
    }

    public void borrow(String memberId, LocalDate dueDate) {
        if (!available) {
            throw new IllegalStateException("This book is already borrowed.");
        }
        if (!reservationQueue.isEmpty() && !reservationQueue.get(0).equals(memberId)) {
            throw new IllegalStateException("This book is reserved for member " + reservationQueue.get(0) + ".");
        }
        this.available = false;
        this.borrowedBy = requireText(memberId, "Member ID");
        this.dueDate = Objects.requireNonNull(dueDate, "Due date cannot be null.");
        if (!reservationQueue.isEmpty() && reservationQueue.get(0).equals(memberId)) {
            reservationQueue.remove(0);
        }
    }

    public void returnToShelf() {
        if (available) {
            throw new IllegalStateException("This book is not currently borrowed.");
        }
        this.available = true;
        this.borrowedBy = null;
        this.dueDate = null;
    }

    public boolean addReservation(String memberId) {
        String cleanId = requireText(memberId, "Member ID");
        if (reservationQueue.contains(cleanId)) {
            return false;
        }
        reservationQueue.add(cleanId);
        return true;
    }

    public boolean removeReservation(String memberId) {
        return reservationQueue.remove(memberId);
    }

    /*
     * Used only by FileHandler when rebuilding an object from the data file.
     */
    void restoreState(boolean available, String borrowedBy, LocalDate dueDate, List<String> reservations) {
        this.available = available;
        this.borrowedBy = borrowedBy == null || borrowedBy.isBlank() ? null : borrowedBy;
        this.dueDate = dueDate;
        this.reservationQueue.clear();
        if (reservations != null) {
            this.reservationQueue.addAll(reservations);
        }
        if (available) {
            this.borrowedBy = null;
            this.dueDate = null;
        } else if (this.borrowedBy == null || this.dueDate == null) {
            throw new IllegalArgumentException("Borrowed book data is incomplete for ISBN " + isbn);
        }
    }

    @Override
    public String toString() {
        String status;
        if (!available) {
            status = "Borrowed by " + borrowedBy + " (due " + dueDate + ")";
        } else if (!reservationQueue.isEmpty()) {
            status = "Available · reserved for " + reservationQueue.get(0);
        } else {
            status = "Available";
        }
        return String.format("ISBN: %s | Title: %s | Author: %s | Year: %d | %s",
                isbn, title, author, year, status);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        return value.trim();
    }
}
