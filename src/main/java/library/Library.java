package library;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Coordinates library operations and keeps Book and Member collections consistent.
 */
public class Library {
    public static final int LOAN_PERIOD_DAYS = 14;
    public static final BigDecimal FINE_PER_OVERDUE_DAY = new BigDecimal("5.00");

    private final ArrayList<Book> books;
    private final ArrayList<Member> members;
    private final FileHandler fileHandler;

    public Library(FileHandler fileHandler) throws IOException {
        this.fileHandler = fileHandler;
        this.books = fileHandler.loadBooks();
        this.members = fileHandler.loadMembers();
        repairMemberBookLinks();
    }

    public List<Book> getBooks() {
        return List.copyOf(books);
    }

    public List<Member> getMembers() {
        return List.copyOf(members);
    }

    public Book findBookByIsbn(String isbn) {
        return books.stream()
                .filter(book -> book.getIsbn().equalsIgnoreCase(isbn))
                .findFirst()
                .orElse(null);
    }

    public Member findMemberById(String id) {
        return members.stream()
                .filter(member -> member.getId().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    public List<Book> searchBooks(String keyword) {
        String query = keyword.toLowerCase(Locale.ROOT).trim();
        return books.stream()
                .filter(book -> book.getIsbn().toLowerCase(Locale.ROOT).contains(query)
                        || book.getTitle().toLowerCase(Locale.ROOT).contains(query)
                        || book.getAuthor().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<Member> searchMembers(String keyword) {
        String query = keyword.toLowerCase(Locale.ROOT).trim();
        return members.stream()
                .filter(member -> member.getId().toLowerCase(Locale.ROOT).contains(query)
                        || member.getName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(Comparator.comparing(Member::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public void addBook(Book book) throws IOException {
        if (findBookByIsbn(book.getIsbn()) != null) {
            throw new IllegalArgumentException("A book with this ISBN already exists.");
        }
        books.add(book);
        persist();
    }

    public void removeBook(String isbn) throws IOException {
        Book book = requireBook(isbn);
        if (!book.isAvailable()) {
            throw new IllegalStateException("Return this book before removing it.");
        }
        if (!book.getReservationQueue().isEmpty()) {
            throw new IllegalStateException("Cancel the book's reservations before removing it.");
        }
        books.remove(book);
        persist();
    }

    public void registerMember(Member member) throws IOException {
        if (findMemberById(member.getId()) != null) {
            throw new IllegalArgumentException("A member with this ID is already registered.");
        }
        members.add(member);
        persist();
    }

    public LocalDate borrowBook(String isbn, String memberId) throws IOException {
        return borrowBook(isbn, memberId, LocalDate.now());
    }

    public LocalDate borrowBook(String isbn, String memberId, LocalDate borrowedOn) throws IOException {
        Book book = requireBook(isbn);
        Member member = requireMember(memberId);
        if (!book.isAvailable()) {
            throw new IllegalStateException("This book is already borrowed.");
        }
        if (member.getBorrowedIsbns().contains(book.getIsbn())) {
            throw new IllegalStateException("This member already has this book recorded as borrowed.");
        }

        LocalDate dueDate = borrowedOn.plusDays(LOAN_PERIOD_DAYS);
        book.borrow(member.getId(), dueDate);
        member.addBorrowedBook(book.getIsbn());
        persist();
        return dueDate;
    }

    public BigDecimal returnBook(String isbn, String memberId) throws IOException {
        return returnBook(isbn, memberId, LocalDate.now());
    }

    public BigDecimal returnBook(String isbn, String memberId, LocalDate returnedOn) throws IOException {
        Book book = requireBook(isbn);
        Member member = requireMember(memberId);
        if (book.isAvailable() || !member.getId().equalsIgnoreCase(book.getBorrowedBy())) {
            throw new IllegalStateException("This book is not recorded as borrowed by that member.");
        }

        long overdueDays = 0;
        if (book.getDueDate() != null && returnedOn.isAfter(book.getDueDate())) {
            overdueDays = ChronoUnit.DAYS.between(book.getDueDate(), returnedOn);
        }
        BigDecimal fine = FINE_PER_OVERDUE_DAY.multiply(BigDecimal.valueOf(overdueDays));

        book.returnToShelf();
        member.removeBorrowedBook(book.getIsbn());
        persist();
        return fine;
    }

    public void reserveBook(String isbn, String memberId) throws IOException {
        Book book = requireBook(isbn);
        Member member = requireMember(memberId);
        if (member.getBorrowedIsbns().contains(book.getIsbn())) {
            throw new IllegalStateException("You already have this book borrowed.");
        }
        if (member.getReservedIsbns().contains(book.getIsbn())) {
            throw new IllegalStateException("This member already has a reservation for the book.");
        }
        if (!book.addReservation(member.getId())) {
            throw new IllegalStateException("This member is already in the reservation queue.");
        }
        member.addReservation(book.getIsbn());
        persist();
    }

    public void cancelReservation(String isbn, String memberId) throws IOException {
        Book book = requireBook(isbn);
        Member member = requireMember(memberId);
        if (!book.removeReservation(member.getId())) {
            throw new IllegalStateException("No matching reservation was found.");
        }
        member.removeReservation(book.getIsbn());
        persist();
    }

    public long getAvailableBookCount() {
        return books.stream()
                .filter(book -> book.isAvailable() && book.getReservationQueue().isEmpty())
                .count();
    }

    public long getBorrowedBookCount() {
        return books.stream().filter(book -> !book.isAvailable()).count();
    }

    public long getOverdueBookCount(LocalDate onDate) {
        return books.stream().filter(book -> book.isOverdue(onDate)).count();
    }

    public long getReservationCount() {
        return books.stream().mapToLong(book -> book.getReservationQueue().size()).sum();
    }

    public void exportBooksCsv(Path destination) throws IOException {
        fileHandler.exportBooksCsv(books, destination);
    }

    public void exportMembersCsv(Path destination) throws IOException {
        fileHandler.exportMembersCsv(members, destination);
    }

    public void saveAll() throws IOException {
        persist();
    }

    private Book requireBook(String isbn) {
        Book book = findBookByIsbn(isbn);
        if (book == null) {
            throw new IllegalArgumentException("No book was found with ISBN " + isbn + ".");
        }
        return book;
    }

    private Member requireMember(String id) {
        Member member = findMemberById(id);
        if (member == null) {
            throw new IllegalArgumentException("No member was found with ID " + id + ".");
        }
        return member;
    }

    private void persist() throws IOException {
        fileHandler.saveBooks(books);
        fileHandler.saveMembers(members);
    }

    /*
     * Keeps the member and book files aligned after a manually edited or
     * partially damaged data file. The book record is treated as authoritative.
     */
    private void repairMemberBookLinks() {
        for (Member member : members) {
            ArrayList<String> missingBorrowed = new ArrayList<>();
            for (String isbn : member.getBorrowedIsbns()) {
                Book book = findBookByIsbn(isbn);
                if (book == null || book.isAvailable()
                        || !member.getId().equalsIgnoreCase(book.getBorrowedBy())) {
                    missingBorrowed.add(isbn);
                }
            }
            missingBorrowed.forEach(member::removeBorrowedBook);

            ArrayList<String> missingReservations = new ArrayList<>();
            for (String isbn : member.getReservedIsbns()) {
                Book book = findBookByIsbn(isbn);
                if (book == null || !book.getReservationQueue().contains(member.getId())) {
                    missingReservations.add(isbn);
                }
            }
            missingReservations.forEach(member::removeReservation);
        }

        for (Book book : books) {
            for (String memberId : book.getReservationQueue()) {
                Member member = findMemberById(memberId);
                if (member != null) {
                    member.addReservation(book.getIsbn());
                }
            }
            if (!book.isAvailable()) {
                Member member = findMemberById(book.getBorrowedBy());
                if (member != null) {
                    member.addBorrowedBook(book.getIsbn());
                }
            }
        }
    }
}
