# Console-Based Library Management System

## Project Description

A Java console application for managing library operations including book tracking, member management, and borrowing system with file-based data persistence.

The application demonstrates object-oriented programming, encapsulation, `ArrayList` collections, console input validation, exception handling and text-file persistence. It starts with a small sample catalog so the menu can be explored immediately.

## Features

- Add and remove books.
- Search books by ISBN, title or author.
- Register, list and search library members.
- Borrow books with a 14-day due date.
- Return books and calculate overdue fines.
- Reserve borrowed or available books using a first-in, first-out queue.
- Cancel an existing reservation.
- Persist books and members in `data/books.txt` and `data/members.txt`.
- Reload saved records automatically when the program starts.
- Validate ISBN, member ID, required fields and year inputs.
- Handle unavailable books, missing members and file errors with clear messages.
- Display library statistics: total, available, borrowed, overdue and reserved.
- Export book and member records to separate CSV files.
- Dependency-based JUnit 5 tests through Maven.

## Technologies Used

- Java 21
- Object-Oriented Programming
- `ArrayList` and Java Collections
- Java NIO file I/O (`Path`, `Files`)
- `LocalDate` and `BigDecimal`
- Maven
- JUnit 5
- Git and GitHub

## Requirements

- JDK 21 or later.
- Apache Maven 3.9 or later for the JUnit test suite and Maven packaging.
- macOS, Windows or Linux terminal.

## How to Run

### Option A — Project run script

From the project root:

```bash
./scripts/run.sh
```

The script compiles the Java source files into `build/classes` and starts the console application using the sample data in `data/`.

To use a different data folder:

```bash
./scripts/run.sh /path/to/library-data
```

### Option B — Maven

Run the test suite:

```bash
mvn test
```

Build the executable JAR:

```bash
mvn package
```

Run the JAR from the project root:

```bash
java -jar target/library-management-system-1.0.0.jar
```

The JAR uses the relative `data/` folder by default. Keep the `data/` folder beside the project when running it.

## Sample Menu

```text
==========================================================================
                 CONSOLE LIBRARY MANAGEMENT SYSTEM
==========================================================================
Loaded 3 books and 5 members.

 1. Add New Book
 2. View All Books
 3. Search Books
 4. Remove Book
 5. Register Member
 6. View All Members
 7. Borrow Book
 8. Return Book
 9. Reserve Book
10. View Library Statistics
11. Export Data to CSV
12. Search Members
13. Cancel Reservation
14. Save and Exit
```

## How to Use

1. Start the application with `./scripts/run.sh`.
2. Enter the number of a menu option.
3. Follow the prompts. Required fields cannot be left blank.
4. To borrow a book, enter its ISBN and a registered member ID.
5. The loan period is 14 days. The due date is displayed after a successful borrow.
6. When returning a book, the system calculates an overdue fine at ₹5 per overdue day.
7. To reserve a title, enter its ISBN and the member ID. Reservations are handled in queue order.
8. Use menu option 11 to export `exports/books.csv` and `exports/members.csv`.
9. Select option 14 to save and exit. Changes are also saved after each successful operation.

## Code Structure

```text
week3-library-system/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── library/
│   │   │       ├── Main.java
│   │   │       ├── Book.java
│   │   │       ├── Member.java
│   │   │       ├── Library.java
│   │   │       └── FileHandler.java
│   │   └── resources/
│   └── test/
│       └── java/
│           └── library/
│               └── LibraryTest.java
├── data/
│   ├── books.txt
│   └── members.txt
├── exports/
├── scripts/
│   ├── java-env.sh
│   ├── run.sh
│   └── test.sh
├── docs/
│   ├── PROJECT_DOCUMENTATION.md
│   └── sample-session.txt
├── images/
│   └── console-menu.png
├── pom.xml
├── README.md
└── .gitignore
```

### Class responsibilities

- `Book.java`: book identity, metadata, availability, current borrower, due date and reservation queue.
- `Member.java`: member identity and the member's borrowed/reserved ISBN lists.
- `Library.java`: business rules for catalog management, borrowing, returning, reservations, searching, statistics and export.
- `FileHandler.java`: versioned text-file loading/saving and CSV generation.
- `Main.java`: console menu, prompts, input validation and user-facing messages.
- `LibraryTest.java`: automated tests for the core business rules and persistence.

## Technical Design

### Object-oriented design

The project separates responsibilities into classes. Fields are private, constructors validate initial values, getters expose object state and collections are returned as unmodifiable views. Mutating operations are performed through methods rather than direct field access.

### Collections and algorithms

- Books and members are held in `ArrayList` collections.
- Search uses Java Stream filtering with case-insensitive matching.
- Duplicate ISBNs and member IDs are rejected.
- A member's borrowed and reserved ISBNs are stored in separate lists.
- Each book maintains a first-in, first-out reservation queue.
- Statistics use stream filters and counts.

### File persistence

- `books.txt` stores book records.
- `members.txt` stores member records.
- Each file begins with a format-version header.
- Title and author/name fields are UTF-8 encoded with URL-safe Base64 before being written to pipe-delimited records. This prevents punctuation inside text values from breaking the record structure.
- Each file is saved through a temporary file and moved into place, using an atomic move when the file system supports it.
- Malformed records are skipped with a line-specific warning. A missing or unsupported file header is treated as a storage error.

### Borrowing and fines

- Standard loan period: 14 calendar days.
- Overdue fee: ₹5 per day after the due date.
- The fine is calculated with `BigDecimal` to avoid floating-point currency arithmetic.
- The fine is displayed on return; the project does not process payments.

## Testing

Run:

```bash
./scripts/test.sh
```

This runs Maven's JUnit test suite. The suite covers:
- Adding books and rejecting duplicate ISBNs.
- Registering members and rejecting duplicate IDs.
- Loan due-date calculation and overdue fine calculation.
- Reservation queue priority.
- Saving and reloading book/member data.
- Searching by title, author and ISBN.
- CSV headers, commas and escaped quotation marks.
- Identifier and required-field validation.
- Reservation cancellation and availability statistics.
- Removing available books while protecting borrowed books.
- Overdue book statistics.

The current test evidence is recorded in `docs/PROJECT_DOCUMENTATION.md`.

## Screenshots and Documentation

- [Console menu screenshot](images/console-menu.png)
- [Sample console session transcript](docs/sample-session.txt)
- [Full project documentation](docs/PROJECT_DOCUMENTATION.md)

## Known Limitations

- Storage is local to the project folder; there is no database, login system or multi-computer synchronization.
- This is a single-process console application, not a concurrent multi-librarian system.
- The overdue fine is calculated and displayed only; there is no payment workflow.
- ISBN input is checked for ISBN-10 / ISBN-13 shape, but the checksum digit is not verified.
- Each text file is written atomically where supported, but saving the two files is not a single cross-file transaction.
- Starter records are demonstration data and can be changed or removed while using the program.

## Remarks

The work is organized to keep the domain model, business operations, persistence layer and console interface separate. This makes the code easier to read, test and extend while demonstrating the Java fundamentals from the Week 3 brief.

## Repository

[Open the public GitHub repository](https://github.com/abhi1228-DAM/week3-library-system)
