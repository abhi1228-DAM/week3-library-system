# Console-Based Library Management System

## Project Description

A Java console application for managing library operations including book tracking, member management, and borrowing system with file-based data persistence.

The application is designed as a beginner-level Java project that demonstrates classes, objects, encapsulation, methods, control structures, collections, console input/output, exception handling and file I/O.

## Project Overview and Objectives

### Goals

- Organize books and library members as Java objects.
- Apply encapsulation by keeping class fields private.
- Store books and members in `ArrayList` collections.
- Implement the library's daily operations through a console menu.
- Persist records to text files so the data remains available after restarting the program.
- Validate user input and show useful messages for invalid operations.
- Test the business rules and file persistence.

### Features

- Add and remove books.
- Search by ISBN, book title or author.
- Register, list and search members.
- Borrow and return books.
- Assign a 14-day due date.
- Calculate overdue fines at ₹5 per overdue day.
- Reserve a book using a first-in, first-out queue.
- Cancel a reservation.
- Save and load books and members from separate text files.
- Display library statistics.
- Export books and members as CSV files.
- Handle missing records, duplicate IDs, invalid input and file errors.

## How to Run

### Requirements

- Java Development Kit (JDK) 21 or later.
- Apache Maven 3.9 or later for tests and Maven packaging.
- A terminal or command prompt.

### Run directly

From the root directory:

```bash
./scripts/run.sh
```

The script compiles files from `src/main/java` and starts `library.Main`. The default data directory is `data/`.

Use a different data directory by passing it as an argument:

```bash
./scripts/run.sh /path/to/library-data
```

### Run with Maven

Run all JUnit tests:

```bash
mvn test
```

Build the JAR:

```bash
mvn package
```

Run the JAR from the project root:

```bash
java -jar target/library-management-system-1.0.0.jar
```

The application reads and writes relative to the current working directory. Keep `data/` beside the project when launching the JAR.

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

1. Start the program using `./scripts/run.sh`.
2. Select a menu option by entering its number.
3. For Add New Book, enter a 10-character ISBN-10 or 13-digit ISBN-13, title, author and publication year.
4. For Register Member, enter a unique member ID and name.
5. For Borrow Book, enter an existing ISBN and a registered member ID.
6. The system sets the due date to 14 days after borrowing.
7. For Return Book, enter the ISBN and the member ID shown as the current borrower.
8. The overdue fine is ₹5 for each day after the due date.
9. A member can reserve a title. The first member in the reservation queue gets borrowing priority after the title is returned.
10. Search, view statistics or export CSV files using the menu.
11. Select Save and Exit when finished. Changes are also saved after each successful operation.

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
├── docs/
├── images/
├── pom.xml
├── README.md
└── .gitignore
```

### Class descriptions

**Book**

Represents one book title. The ISBN is immutable and acts as the unique identifier. Private fields hold the title, author, publication year, availability, borrower, due date and reservation queue. Methods control borrowing, returning and reservation updates.

**Member**

Represents a registered member. It stores the member ID, name, borrowed ISBN list and reserved ISBN list. The lists are exposed as unmodifiable views, and package-level methods update them through the Library workflow.

**Library**

Coordinates the book and member collections. It checks business rules before changing state, handles add/remove/search, borrowing, returning, reservations, statistics and CSV export.

**FileHandler**

Owns text-file persistence. It loads records from `books.txt` and `members.txt`, saves them using a temporary file and exports CSV files.

**Main**

Contains the console menu, prompts, input validation and presentation of results. It delegates business operations to the Library class.

## Technical Details

### Object-Oriented Programming and Encapsulation

The application separates responsibilities by class:
- Book owns book-specific state and actions.
- Member owns member-specific state.
- Library coordinates interactions between books and members.
- FileHandler manages persistence.
- Main handles input and output.

Fields are private. Constructors and setters validate values. Collection getters return unmodifiable lists so external code cannot directly edit internal lists.

### Collections and Arrays

Books and members are stored in `ArrayList<Book>` and `ArrayList<Member>`. A book's reservation queue and a member's borrowed/reserved ISBNs also use `ArrayList<String>`.

The application uses:
- `filter`-style Stream operations for searching.
- `mapToLong` and stream counts for statistics.
- List membership checks for duplicates and borrowing rules.
- A FIFO list for reservation order.

### File I/O

The default persistence files are:
- `data/books.txt`
- `data/members.txt`

Each file begins with a version header. Records are stored as pipe-separated columns. Text fields are encoded with URL-safe Base64 using UTF-8, while dates and numeric fields use standard text forms. This keeps names and titles containing punctuation from breaking the record format.

When saving, the FileHandler writes a temporary sibling file and moves it to the final path. It requests an atomic move and falls back to a replace move if atomic moves are unsupported. Invalid individual records are skipped with a warning; invalid file headers cause a clear IOException.

### Borrowing, Reservations and Fines

- A normal loan lasts 14 days.
- Due dates use `LocalDate`.
- The overdue period is calculated using `ChronoUnit.DAYS`.
- The daily fine is a `BigDecimal` constant of ₹5.00.
- The reservation queue is first-in, first-out. Only the first reserved member can borrow an available reserved copy.
- When the next member borrows the title, their reservation is removed from the queue and from the member's reservation list.

### CSV Export

The export function writes:
- `exports/books.csv`
- `exports/members.csv`

CSV values are quoted, and quotation marks inside text are doubled according to common CSV escaping rules.

## Screenshots of the Working Application

### Console menu and sample catalog

![Console menu screenshot](../images/console-menu.png)

### Sample console session

The full text output captured from a run of the program is available at [sample-session.txt](sample-session.txt).

## Testing Evidence

The Maven/JUnit 5 suite currently passes **11 tests** with no failures or errors.

Test areas:
1. Add a book and reject duplicate ISBNs.
2. Register a member and reject duplicate IDs.
3. Borrow a book, calculate its due date and return fine.
4. Enforce the reservation queue's borrowing priority.
5. Save and reload books and members from files.
6. Search by title, author and ISBN.
7. Export CSV records with headers, commas and escaped quotation marks.
8. Reject invalid identifiers and empty required fields.
9. Cancel a reservation and restore open availability.
10. Prevent removal of borrowed books.
11. Calculate overdue statistics for a requested date.

Run the tests with:

```bash
./scripts/test.sh
```

or:

```bash
mvn test
```

A complete example session transcript is provided in `sample-session.txt`.

## Data and Known Limitations

- The starter `data/` files contain sample records: three books and five members.
- The application uses local text files. It does not include a database, logins or multi-computer sync.
- The application is intended for a single console process at a time.
- A fine is calculated and shown, but no payment is collected.
- ISBN format is checked for 10 or 13 characters, but checksum validation is not implemented.
- Each file is replaced atomically when supported, but saving both files is not one cross-file transaction.
- Sample records can be replaced through the menu.

## Remarks

The code is organized into model, business logic, persistence and console interface classes. This structure demonstrates Java fundamentals while making the project understandable and testable.

## Repository

[Open the public GitHub repository](https://github.com/abhi1228-DAM/week3-library-system)
