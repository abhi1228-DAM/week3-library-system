package library;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Small dependency-free regression test runner.
 * Run with ./scripts/test.sh. It uses temporary folders and does not change data/.
 */
public final class LibrarySelfTest {
    private static int passed;

    private LibrarySelfTest() {
    }

    public static void main(String[] args) throws Exception {
        run("add books and reject duplicate ISBNs", LibrarySelfTest::testAddAndDuplicate);
        run("register members and reject duplicate IDs", LibrarySelfTest::testMembers);
        run("borrow and return a book with an overdue fine", LibrarySelfTest::testBorrowReturnFine);
        run("reservation queue gives the next member borrowing priority", LibrarySelfTest::testReservationQueue);
        run("books and members survive a save/reload cycle", LibrarySelfTest::testPersistence);
        run("search finds title, author and ISBN matches", LibrarySelfTest::testSearch);
        run("CSV exports contain escaped values and headers", LibrarySelfTest::testCsvExport);
        System.out.println("\nTests passed: " + passed + "/7");
    }

    private static void testAddAndDuplicate() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000001", "Test Book", "A. Author"));
        check(library.getBooks().size() == 1, "Book should be added.");
        expect(IllegalArgumentException.class,
                () -> library.addBook(book("9780000000001", "Duplicate", "B. Writer")));
    }

    private static void testMembers() throws Exception {
        Library library = newLibrary();
        library.registerMember(new Member("MEM101", "Taylor Reader"));
        check(library.getMembers().size() == 1, "Member should be registered.");
        expect(IllegalArgumentException.class,
                () -> library.registerMember(new Member("MEM101", "Duplicate Reader")));
    }

    private static void testBorrowReturnFine() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000002", "Late Return", "L. Author"));
        library.registerMember(new Member("MEM102", "Morgan Reader"));

        LocalDate borrowedOn = LocalDate.of(2026, 1, 1);
        LocalDate dueDate = library.borrowBook("9780000000002", "MEM102", borrowedOn);
        check(dueDate.equals(LocalDate.of(2026, 1, 15)), "Loan due date should be 14 days later.");
        check(library.getBorrowedBookCount() == 1, "Borrowed count should be one.");

        BigDecimal fine = library.returnBook("9780000000002", "MEM102", LocalDate.of(2026, 1, 18));
        check(fine.compareTo(new BigDecimal("15.00")) == 0, "Three overdue days should cost 15.00.");
        check(library.getAvailableBookCount() == 1, "Returned book should be available.");
        check(library.findMemberById("MEM102").getBorrowedIsbns().isEmpty(),
                "Member's borrowed list should be cleared.");
    }

    private static void testReservationQueue() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000003", "Reserved Title", "R. Author"));
        library.registerMember(new Member("MEM103", "First Reader"));
        library.registerMember(new Member("MEM104", "Next Reader"));

        library.borrowBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 1));
        library.reserveBook("9780000000003", "MEM104");
        library.returnBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 5));

        expect(IllegalStateException.class,
                () -> library.borrowBook("9780000000003", "MEM103", LocalDate.of(2026, 1, 6)));
        library.borrowBook("9780000000003", "MEM104", LocalDate.of(2026, 1, 6));
        check(!library.findBookByIsbn("9780000000003").isAvailable(),
                "The member at the front of the queue should be able to borrow.");
        check(library.getReservationCount() == 0, "Fulfilled reservation should leave the queue.");
    }

    private static void testPersistence() throws Exception {
        Path directory = Files.createTempDirectory("library-persistence-test");
        FileHandler handler = new FileHandler(directory);
        Library library = new Library(handler);
        library.addBook(book("9780000000004", "Saved Book", "S. Author"));
        library.registerMember(new Member("MEM105", "Saved Reader"));
        library.borrowBook("9780000000004", "MEM105", LocalDate.of(2026, 2, 1));

        Library reloaded = new Library(new FileHandler(directory));
        Book loadedBook = reloaded.findBookByIsbn("9780000000004");
        check(loadedBook != null && !loadedBook.isAvailable(), "Borrowed state should be restored.");
        check("MEM105".equals(loadedBook.getBorrowedBy()), "Borrower should be restored.");
        check(reloaded.findMemberById("MEM105").getBorrowedIsbns().contains("9780000000004"),
                "Member borrowing record should be restored.");
    }

    private static void testSearch() throws Exception {
        Library library = newLibrary();
        library.addBook(book("9780000000005", "Java Foundations", "K. Mentor"));
        library.addBook(book("9780000000006", "Python Notes", "J. Developer"));
        check(library.searchBooks("java").size() == 1, "Search should match title.");
        check(library.searchBooks("mentor").size() == 1, "Search should match author.");
        check(library.searchBooks("0006").size() == 1, "Search should match ISBN.");
    }

    private static void testCsvExport() throws Exception {
        Path directory = Files.createTempDirectory("library-csv-test");
        Library library = new Library(new FileHandler(directory.resolve("data")));
        library.addBook(book("9780000000007", "A Title, With Commas", "Writer \"One\""));
        library.registerMember(new Member("MEM106", "CSV Reader"));

        Path booksCsv = directory.resolve("books.csv");
        Path membersCsv = directory.resolve("members.csv");
        library.exportBooksCsv(booksCsv);
        library.exportMembersCsv(membersCsv);

        String bookData = Files.readString(booksCsv);
        String memberData = Files.readString(membersCsv);
        check(bookData.contains("\"A Title, With Commas\""), "CSV title should be quoted.");
        check(bookData.contains("\"Writer \"\"One\"\"\""), "CSV quotation marks should be escaped.");
        check(memberData.contains("Member ID,Name"), "Members CSV should include its header.");
    }

    private static Library newLibrary() throws Exception {
        Path directory = Files.createTempDirectory("library-test");
        return new Library(new FileHandler(directory));
    }

    private static Book book(String isbn, String title, String author) {
        return new Book(isbn, title, author, 2024);
    }

    private static void run(String name, CheckedRunnable test) throws Exception {
        test.run();
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expect(Class<? extends Throwable> expected, CheckedRunnable action) throws Exception {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) {
                return;
            }
            throw new AssertionError("Expected " + expected.getSimpleName()
                    + " but got " + actual.getClass().getSimpleName(), actual);
        }
        throw new AssertionError("Expected " + expected.getSimpleName() + " but nothing was thrown.");
    }

    @FunctionalInterface
    private interface CheckedRunnable {
        void run() throws Exception;
    }
}
