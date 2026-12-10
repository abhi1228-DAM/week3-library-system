package library;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Represents a registered library member. */
public class Member {
    private final String id;
    private String name;
    private final ArrayList<String> borrowedIsbns;
    private final ArrayList<String> reservedIsbns;

    public Member(String id, String name) {
        this.id = requireText(id, "Member ID").toUpperCase();
        if (!this.id.matches("[A-Z0-9_-]{3,20}")) {
            throw new IllegalArgumentException("Member ID must contain 3–20 letters, numbers, hyphens or underscores.");
        }
        setName(name);
        this.borrowedIsbns = new ArrayList<>();
        this.reservedIsbns = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "Member name");
    }

    public List<String> getBorrowedIsbns() {
        return Collections.unmodifiableList(borrowedIsbns);
    }

    public List<String> getReservedIsbns() {
        return Collections.unmodifiableList(reservedIsbns);
    }

    void addBorrowedBook(String isbn) {
        if (!borrowedIsbns.contains(isbn)) {
            borrowedIsbns.add(isbn);
        }
        reservedIsbns.remove(isbn);
    }

    void removeBorrowedBook(String isbn) {
        borrowedIsbns.remove(isbn);
    }

    void addReservation(String isbn) {
        if (!reservedIsbns.contains(isbn)) {
            reservedIsbns.add(isbn);
        }
    }

    void removeReservation(String isbn) {
        reservedIsbns.remove(isbn);
    }

    void restoreBookLists(List<String> borrowed, List<String> reserved) {
        borrowedIsbns.clear();
        reservedIsbns.clear();
        if (borrowed != null) {
            borrowedIsbns.addAll(borrowed);
        }
        if (reserved != null) {
            reservedIsbns.addAll(reserved);
        }
    }

    @Override
    public String toString() {
        return String.format("Member ID: %s | Name: %s | Borrowed: %d | Reservations: %d",
                id, name, borrowedIsbns.size(), reservedIsbns.size());
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        return value.trim();
    }
}
