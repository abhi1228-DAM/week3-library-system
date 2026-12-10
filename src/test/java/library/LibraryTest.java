package library;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LibraryTest {
    @TempDir
    Path tempDirectory;

    @Test
    void addsBooksAndRejectsDuplicateIsbns() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000001", "Test Book", "A. Author"));
        assertEquals(1, library.getBooks().size());
        assertThrows(IllegalArgumentException.class,
                () -> library.addBook(book("9780000000001", "Duplicate", "B. Writer")));
    }

    @Test
    void registersMembersAndRejectsDuplicateIds() throws Exception {
        Library library = newLibrary();
        library.registerMember(new Member("MEM101", "Taylor Reader"));
        assertEquals(1, library.getMembers().size());
        assertThrows(IllegalArgumentException.class,
                () -> library.registerMember(new Member("MEM101", "Duplicate Reader")));
    }

    @Test
    void borrowsAndReturnsBookWithOverdueFine() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000002", "Late Return", "L. Author"));
        library.registerMember(new Member("MEM102", "Morgan Reader"));

        LocalDate dueDate = library.borrowBook("9780000000002", "MEM102",
                LocalDate.of(2026, 1, 1));
        assertEquals(LocalDate.of(2026, 1, 15), dueDate);
        assertEquals(1, library.getBorrowedBookCount());

        BigDecimal fine = library.returnBook("9780000000002", "MEM102",
                LocalDate.of(2026, 1, 18));
        assertEquals(new BigDecimal("15.00"), fine);
        assertEquals(1, library.getAvailableBookCount());
        assertTrue(library.findMemberById("MEM102").getBorrowedIsbns().isEmpty());
    }

    @Test
    void reservationQueueGivesNextMemberBorrowingPriority() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000003", "Reserved Title", "R. Author"));
        library.registerMember(new Member("MEM103", "First Reader"));
        library.registerMember(new Member("MEM104", "Next Reader"));

        library.borrowBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 1));
        library.reserveBook("9780000000003", "MEM104");
        library.returnBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 5));

        assertThrows(IllegalStateException.class,
                () -> library.borrowBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 6)));
        library.borrowBook("9780000000003", "MEM104", LocalDate.of(2026, 1, 6));
        assertFalse(library.findBookByIsbn("9780000000003").isAvailable());
        assertEquals(0, library.getReservationCount());
    }

    @Test
    void booksAndMembersSurviveSaveAndReload() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000004", "Saved Book", "S. Author"));
        library.registerMember(new Member("MEM105", "Saved Reader"));
        library.borrowBook("9780000000004", "MEM105", LocalDate.of(2026, 2, 1));

        Library reloaded = new Library(new FileHandler(tempDirectory));
        Book loadedBook = reloaded.findBookByIsbn("9780000000004");
        assertNotNull(loadedBook);
        assertFalse(loadedBook.isAvailable());
        assertEquals("MEM105", loadedBook.getBorrowedBy());
        assertTrue(reloaded.findMemberById("MEM105").getBorrowedIsbns().contains("9780000000004"));
    }

    @Test
    void cancelsReservationAndRestoresBookToOpenAvailability() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000009", "Open Shelf", "O. Author"));
        library.registerMember(new Member("MEM107", "Reservation Reader"));
        library.reserveBook("9780000000009", "MEM107");

        assertEquals(0, library.getAvailableBookCount(),
                "A reserved copy should not count as freely available.");
        library.cancelReservation("9780000000009", "MEM107");
        assertEquals(1, library.getAvailableBookCount());
        assertTrue(library.findMemberById("MEM107").getReservedIsbns().isEmpty());
    }

    @Test
    void removesOnlyUnborrowedBooksWithoutReservations() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000010", "Removable", "R. Author"));
        library.removeBook("9780000000010");
        assertNull(library.findBookByIsbn("9780000000010"));

        library.addBook(book("9780000000011", "On Loan", "L. Author"));
        library.registerMember(new Member("MEM108", "Borrowing Reader"));
        library.borrowBook("9780000000011", "MEM108", LocalDate.of(2026, 3, 1));
        assertThrows(IllegalStateException.class, () -> library.removeBook("9780000000011"));
    }

    @Test
    void countsOverdueBooksUsingTheRequestedDate() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000012", "Overdue Copy", "D. Author"));
        library.registerMember(new Member("MEM109", "Late Reader"));
        library.borrowBook("9780000000012", "MEM109", LocalDate.of(2026, 1, 1));
        assertEquals(0, library.getOverdueBookCount(LocalDate.of(2026, 1, 15)));
        assertEquals(1, library.getOverdueBookCount(LocalDate.of(2026, 1, 16)));
    }

    @Test
    void searchFindsTitleAuthorAndIsbnMatches() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000005", "Java Foundations", "K. Mentor"));
        library.addBook(book("9780000000006", "Python Notes", "J. Developer"));

        assertEquals(1, library.searchBooks("java").size());
        assertEquals(1, library.searchBooks("mentor").size());
        assertEquals(1, library.searchBooks("0006").size());
    }

    @Test
    void csvExportsHaveHeadersAndEscapeCommasAndQuotes() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000007", "A Title, With Commas", "Writer \"One\""));
        library.registerMember(new Member("MEM106", "CSV Reader"));

        Path booksCsv = tempDirectory.resolve("books.csv");
        Path membersCsv = tempDirectory.resolve("members.csv");
        library.exportBooksCsv(booksCsv);
        library.exportMembersCsv(membersCsv);

        String bookData = Files.readString(booksCsv);
        String memberData = Files.readString(membersCsv);
        assertTrue(bookData.contains("\"A Title, With Commas\""));
        assertTrue(bookData.contains("\"Writer \"\"One\"\"\""));
        assertTrue(memberData.contains("Member ID,Name"));
    }

    @Test
    void invalidIdentifiersAndEmptyNamesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Book("invalid", "Valid title", "Valid author", 2024));
        assertThrows(IllegalArgumentException.class,
                () -> new Member("x|y", "Valid name"));
        assertThrows(IllegalArgumentException.class,
                () -> new Book("9780000000008", " ", "Valid author", 2024));
    }

    private Library newLibrary() throws Exception {
        return new Library(new FileHandler(tempDirectory));
    }

    private static Book book(String isbn, String title, String author) {
        return new Book(isbn, title, author, 2024);
    }
}
