package library;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Reads and writes the library's simple versioned text data files.
 * Human-readable columns are Base64 URL encoded so punctuation in titles
 * and names cannot break the delimiter-based format.
 */
public class FileHandler {
    private static final String BOOKS_HEADER = "LIBRARY_BOOKS_V1";
    private static final String MEMBERS_HEADER = "LIBRARY_MEMBERS_V1";

    private final Path dataDirectory;
    private final Path booksFile;
    private final Path membersFile;

    public FileHandler(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.booksFile = this.dataDirectory.resolve("books.txt");
        this.membersFile = this.dataDirectory.resolve("members.txt");
        Files.createDirectories(this.dataDirectory);
        ensureFile(booksFile, BOOKS_HEADER);
        ensureFile(membersFile, MEMBERS_HEADER);
    }

    public ArrayList<Book> loadBooks() throws IOException {
        ArrayList<Book> books = new ArrayList<>();
        List<String> lines = Files.readAllLines(booksFile, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !BOOKS_HEADER.equals(lines.get(0))) {
            throw new IOException("The books data file has an unsupported or missing format header: " + booksFile);
        }
        for (int lineNumber = 1; lineNumber < lines.size(); lineNumber++) {
            String line = lines.get(lineNumber);
            if (line.isBlank()) {
                continue;
            }
            try {
                String[] fields = line.split("\\|", -1);
                if (fields.length != 8) {
                    throw new IllegalArgumentException("Expected 8 columns.");
                }
                String isbn = fields[0];
                String title = decode(fields[1]);
                String author = decode(fields[2]);
                int year = Integer.parseInt(fields[3]);
                if (!fields[4].equals("true") && !fields[4].equals("false")) {
                    throw new IllegalArgumentException("Availability must be true or false.");
                }
                boolean available = Boolean.parseBoolean(fields[4]);
                String borrowedBy = fields[5].isBlank() ? null : fields[5];
                LocalDate dueDate = fields[6].isBlank() ? null : LocalDate.parse(fields[6]);
                List<String> reservations = splitList(fields[7]);

                Book book = new Book(isbn, title, author, year);
                book.restoreState(available, borrowedBy, dueDate, reservations);
                books.add(book);
            } catch (RuntimeException exception) {
                System.err.printf("Skipping invalid book record on line %d: %s%n",
                        lineNumber + 1, exception.getMessage());
            }
        }
        return books;
    }

    public ArrayList<Member> loadMembers() throws IOException {
        ArrayList<Member> members = new ArrayList<>();
        List<String> lines = Files.readAllLines(membersFile, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !MEMBERS_HEADER.equals(lines.get(0))) {
            throw new IOException("The members data file has an unsupported or missing format header: " + membersFile);
        }
        for (int lineNumber = 1; lineNumber < lines.size(); lineNumber++) {
            String line = lines.get(lineNumber);
            if (line.isBlank()) {
                continue;
            }
            try {
                String[] fields = line.split("\\|", -1);
                if (fields.length != 4) {
                    throw new IllegalArgumentException("Expected 4 columns.");
                }
                Member member = new Member(fields[0], decode(fields[1]));
                member.restoreBookLists(splitList(fields[2]), splitList(fields[3]));
                members.add(member);
            } catch (RuntimeException exception) {
                System.err.printf("Skipping invalid member record on line %d: %s%n",
                        lineNumber + 1, exception.getMessage());
            }
        }
        return members;
    }

    public void saveBooks(List<Book> books) throws IOException {
        StringBuilder data = new StringBuilder(BOOKS_HEADER).append(System.lineSeparator());
        for (Book book : books) {
            data.append(book.getIsbn()).append('|')
                    .append(encode(book.getTitle())).append('|')
                    .append(encode(book.getAuthor())).append('|')
                    .append(book.getYear()).append('|')
                    .append(book.isAvailable()).append('|')
                    .append(nullToEmpty(book.getBorrowedBy())).append('|')
                    .append(book.getDueDate() == null ? "" : book.getDueDate()).append('|')
                    .append(String.join(",", book.getReservationQueue()))
                    .append(System.lineSeparator());
        }
        writeAtomically(booksFile, data.toString());
    }

    public void saveMembers(List<Member> members) throws IOException {
        StringBuilder data = new StringBuilder(MEMBERS_HEADER).append(System.lineSeparator());
        for (Member member : members) {
            data.append(member.getId()).append('|')
                    .append(encode(member.getName())).append('|')
                    .append(String.join(",", member.getBorrowedIsbns())).append('|')
                    .append(String.join(",", member.getReservedIsbns()))
                    .append(System.lineSeparator());
        }
        writeAtomically(membersFile, data.toString());
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public void exportBooksCsv(List<Book> books, Path destination) throws IOException {
        StringBuilder csv = new StringBuilder("ISBN,Title,Author,Year,Status,Borrowed By,Due Date,Reservations\n");
        for (Book book : books) {
            String status = !book.isAvailable() ? "Borrowed"
                    : book.getReservationQueue().isEmpty() ? "Available" : "Available (reserved)";
            csv.append(csv(book.getIsbn())).append(',')
                    .append(csv(book.getTitle())).append(',')
                    .append(csv(book.getAuthor())).append(',')
                    .append(book.getYear()).append(',')
                    .append(csv(status)).append(',')
                    .append(csv(nullToEmpty(book.getBorrowedBy()))).append(',')
                    .append(csv(book.getDueDate() == null ? "" : book.getDueDate().toString())).append(',')
                    .append(csv(String.join("; ", book.getReservationQueue())))
                    .append('\n');
        }
        writeAtomically(destination.toAbsolutePath().normalize(), csv.toString());
    }

    public void exportMembersCsv(List<Member> members, Path destination) throws IOException {
        StringBuilder csv = new StringBuilder("Member ID,Name,Borrowed ISBNs,Reserved ISBNs\n");
        for (Member member : members) {
            csv.append(csv(member.getId())).append(',')
                    .append(csv(member.getName())).append(',')
                    .append(csv(String.join("; ", member.getBorrowedIsbns()))).append(',')
                    .append(csv(String.join("; ", member.getReservedIsbns())))
                    .append('\n');
        }
        writeAtomically(destination.toAbsolutePath().normalize(), csv.toString());
    }

    private static void ensureFile(Path file, String header) throws IOException {
        if (!Files.exists(file)) {
            Files.writeString(file, header + System.lineSeparator(), StandardCharsets.UTF_8);
        }
    }

    private static void writeAtomically(Path destination, String content) throws IOException {
        Path parent = destination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = destination.resolveSibling(destination.getFileName() + ".tmp");
        Files.writeString(temporary, content, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, destination,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static List<String> splitList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        ArrayList<String> result = new ArrayList<>();
        for (String item : value.split(",")) {
            if (!item.isBlank()) {
                result.add(item.trim());
            }
        }
        return result;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
