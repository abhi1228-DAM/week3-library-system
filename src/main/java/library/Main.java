package library;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Entry point and text-based user interface for the Library Management System. */
public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final int MENU_EXIT = 14;

    public static void main(String[] args) {
        try {
            Path dataDirectory = args.length > 0 ? Path.of(args[0]) : Path.of("data");
            FileHandler fileHandler = new FileHandler(dataDirectory);
            Library library = new Library(fileHandler);

            System.out.println("=".repeat(74));
            System.out.println("                 CONSOLE LIBRARY MANAGEMENT SYSTEM");
            System.out.println("=".repeat(74));
            System.out.printf("Loaded %d books and %d members.%n",
                    library.getBooks().size(), library.getMembers().size());

            runMenu(library);
        } catch (IOException exception) {
            System.err.println("The library could not start because its data files are unavailable.");
            System.err.println("Details: " + exception.getMessage());
        }
    }

    private static void runMenu(Library library) {
        boolean running = true;
        while (running) {
            printMenu();
            try {
                int choice = readInt("Enter your choice: ", 1, MENU_EXIT);
                System.out.println();

                switch (choice) {
                    case 1 -> addBook(library);
                    case 2 -> displayBooks(library.getBooks());
                    case 3 -> searchBooks(library);
                    case 4 -> removeBook(library);
                    case 5 -> registerMember(library);
                    case 6 -> displayMembers(library.getMembers());
                    case 7 -> borrowBook(library);
                    case 8 -> returnBook(library);
                    case 9 -> reserveBook(library);
                    case 10 -> displayStatistics(library);
                    case 11 -> exportCsv(library);
                    case 12 -> searchMembers(library);
                    case 13 -> cancelReservation(library);
                    case MENU_EXIT -> {
                        library.saveAll();
                        System.out.println("All data saved. Thank you for using the library system.");
                        running = false;
                    }
                    default -> System.out.println("Please select a valid menu option.");
                }
            } catch (NoSuchElementException exception) {
                System.out.println("\nInput stream closed. Saving data before exit.");
                try {
                    library.saveAll();
                } catch (IOException saveException) {
                    System.err.println("Could not save all data: " + saveException.getMessage());
                }
                running = false;
            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println("Operation not completed: " + exception.getMessage());
            } catch (IOException exception) {
                System.out.println("Storage error: " + exception.getMessage());
                System.out.println("Please check the data/ and exports/ folders, then try again.");
            }
            System.out.println();
        }
    }

    private static void printMenu() {
        System.out.println("\n" + "-".repeat(74));
        System.out.println(" LIBRARY MENU");
        System.out.println("-".repeat(74));
        System.out.println(" 1. Add New Book");
        System.out.println(" 2. View All Books");
        System.out.println(" 3. Search Books");
        System.out.println(" 4. Remove Book");
        System.out.println(" 5. Register Member");
        System.out.println(" 6. View All Members");
        System.out.println(" 7. Borrow Book");
        System.out.println(" 8. Return Book");
        System.out.println(" 9. Reserve Book");
        System.out.println("10. View Library Statistics");
        System.out.println("11. Export Data to CSV");
        System.out.println("12. Search Members");
        System.out.println("13. Cancel Reservation");
        System.out.println("14. Save and Exit");
        System.out.println("-".repeat(74));
    }

    private static void addBook(Library library) throws IOException {
        System.out.println("ADD NEW BOOK");
        String isbn = readIsbn();
        String title = readRequired("Title: ");
        String author = readRequired("Author: ");
        int year = readInt("Publication year: ", 1, LocalDate.now().getYear() + 1);

        library.addBook(new Book(isbn, title, author, year));
        System.out.println("Book added successfully.");
    }

    private static void displayBooks(List<Book> books) {
        System.out.println("ALL BOOKS");
        if (books.isEmpty()) {
            System.out.println("No books are currently registered.");
            return;
        }
        System.out.println("-".repeat(110));
        System.out.printf("%-16s %-32s %-24s %-6s %-28s%n",
                "ISBN", "TITLE", "AUTHOR", "YEAR", "STATUS");
        System.out.println("-".repeat(110));
        for (Book book : books) {
            String status;
            if (!book.isAvailable()) {
                status = "Borrowed: " + book.getBorrowedBy();
            } else if (!book.getReservationQueue().isEmpty()) {
                status = "Reserved: " + book.getReservationQueue().get(0);
            } else {
                status = "Available";
            }
            System.out.printf("%-16s %-32s %-24s %-6d %-28s%n",
                    truncate(book.getIsbn(), 15), truncate(book.getTitle(), 31),
                    truncate(book.getAuthor(), 23), book.getYear(), truncate(status, 27));
            if (!book.isAvailable()) {
                System.out.println("  Due date: " + book.getDueDate());
            }
        }
        System.out.println("-".repeat(110));
        System.out.println("Total books: " + books.size());
    }

    private static void searchBooks(Library library) {
        String query = readRequired("Search by ISBN, title or author: ");
        List<Book> results = library.searchBooks(query);
        System.out.printf("%nFound %d matching book(s).%n", results.size());
        displayBooks(results);
    }

    private static void removeBook(Library library) throws IOException {
        String isbn = readIsbn();
        library.removeBook(isbn);
        System.out.println("Book removed successfully.");
    }

    private static void registerMember(Library library) throws IOException {
        System.out.println("REGISTER MEMBER");
        String id = readMemberId();
        String name = readRequired("Member name: ");
        library.registerMember(new Member(id, name));
        System.out.println("Member registered successfully.");
    }

    private static void displayMembers(List<Member> members) {
        System.out.println("REGISTERED MEMBERS");
        if (members.isEmpty()) {
            System.out.println("No members are currently registered.");
            return;
        }
        System.out.println("-".repeat(82));
        System.out.printf("%-18s %-34s %-14s %-14s%n",
                "MEMBER ID", "NAME", "BORROWED", "RESERVATIONS");
        System.out.println("-".repeat(82));
        for (Member member : members) {
            System.out.printf("%-18s %-34s %-14d %-14d%n",
                    member.getId(), truncate(member.getName(), 33),
                    member.getBorrowedIsbns().size(), member.getReservedIsbns().size());
        }
        System.out.println("-".repeat(82));
        System.out.println("Registered members: " + members.size());
    }

    private static void borrowBook(Library library) throws IOException {
        String isbn = readIsbn();
        String memberId = readMemberId();
        LocalDate dueDate = library.borrowBook(isbn, memberId);
        System.out.println("Book borrowed successfully.");
        System.out.println("Loan period: " + Library.LOAN_PERIOD_DAYS + " days.");
        System.out.println("Due date: " + dueDate);
    }

    private static void returnBook(Library library) throws IOException {
        String isbn = readIsbn();
        String memberId = readMemberId();
        BigDecimal fine = library.returnBook(isbn, memberId);
        System.out.println("Book returned successfully.");
        System.out.printf("Overdue fine: ₹%.2f%n", fine);
        if (fine.signum() > 0) {
            System.out.println("Fine rate: ₹" + Library.FINE_PER_OVERDUE_DAY + " per overdue day.");
        }
        Book returned = library.findBookByIsbn(isbn);
        if (returned != null && !returned.getReservationQueue().isEmpty()) {
            System.out.println("Next reservation: " + returned.getReservationQueue().get(0));
        }
    }

    private static void reserveBook(Library library) throws IOException {
        String isbn = readIsbn();
        String memberId = readMemberId();
        library.reserveBook(isbn, memberId);
        Book book = library.findBookByIsbn(isbn);
        System.out.println("Reservation added successfully.");
        System.out.println("Queue position: " + book.getReservationQueue().indexOf(memberId) + 1);
    }

    private static void searchMembers(Library library) {
        String query = readRequired("Search by member ID or name: ");
        List<Member> results = library.searchMembers(query);
        System.out.printf("%nFound %d matching member(s).%n", results.size());
        displayMembers(results);
    }

    private static void cancelReservation(Library library) throws IOException {
        String isbn = readIsbn();
        String memberId = readMemberId();
        library.cancelReservation(isbn, memberId);
        System.out.println("Reservation cancelled successfully.");
    }

    private static void displayStatistics(Library library) {
        long available = library.getAvailableBookCount();
        long borrowed = library.getBorrowedBookCount();
        long overdue = library.getOverdueBookCount(LocalDate.now());
        System.out.println("LIBRARY STATISTICS");
        System.out.println("-".repeat(42));
        System.out.printf("%-26s %10d%n", "Total books:", library.getBooks().size());
        System.out.printf("%-26s %10d%n", "Available copies:", available);
        System.out.printf("%-26s %10d%n", "Borrowed copies:", borrowed);
        System.out.printf("%-26s %10d%n", "Registered members:", library.getMembers().size());
        System.out.printf("%-26s %10d%n", "Overdue books:", overdue);
        System.out.printf("%-26s %10d%n", "Active reservations:", library.getReservationCount());
        System.out.println("-".repeat(42));
    }

    private static void exportCsv(Library library) throws IOException {
        Path exportDirectory = Path.of("exports");
        library.exportBooksCsv(exportDirectory.resolve("books.csv"));
        library.exportMembersCsv(exportDirectory.resolve("members.csv"));
        System.out.println("CSV exports created:");
        System.out.println(" - " + exportDirectory.resolve("books.csv"));
        System.out.println(" - " + exportDirectory.resolve("members.csv"));
    }

    private static String readIsbn() {
        while (true) {
            String value = readRequired("ISBN (10 or 13 characters): ")
                    .replace("-", "").replace(" ", "").toUpperCase();
            if (value.matches("[0-9]{9}[0-9X]") || value.matches("[0-9]{13}")) {
                return value;
            }
            System.out.println("Enter a 10-character ISBN-10 or a 13-digit ISBN-13.");
        }
    }

    private static String readMemberId() {
        while (true) {
            String value = readRequired("Member ID: ").toUpperCase();
            if (value.matches("[A-Z0-9_-]{3,20}")) {
                return value;
            }
            System.out.println("Member ID must contain 3–20 letters, numbers, hyphens or underscores.");
        }
    }

    private static String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("This field is required. Please try again.");
        }
    }

    private static int readInt(String prompt, int minimum, int maximum) {
        while (true) {
            String value = readLine(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= minimum && number <= maximum) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // The message below gives the user one consistent retry instruction.
            }
            System.out.printf("Enter a whole number between %d and %d.%n", minimum, maximum);
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!SCANNER.hasNextLine()) {
            throw new NoSuchElementException("Console input has ended.");
        }
        return SCANNER.nextLine().trim();
    }

    private static String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 1) + "…";
    }
}
