# Library Management System

A database-driven library management system written in plain **Java 21** with
**PostgreSQL** and **JDBC** (no ORM, no framework). It manages books, members
and borrowing, and produces reports using SQL joins, filtering, sorting,
aggregation and transactions.

## Features

- **Books** — add, list (sorted by title), search by title or author, delete.
- **Members** — register, list, delete.
- **Borrowing** — borrow and return books. Each borrow/return runs as a single
  JDBC **transaction**: the loan row and the book's available-copy count are
  always updated together, or not at all. A book with no copies left cannot be
  borrowed.
- **Reports**
  - Borrowing history (all, or per member) via multi-table **JOIN** + `ORDER BY`.
  - Currently borrowed books (filter on `returned_date IS NULL`).
  - Most-borrowed books via **GROUP BY** + `COUNT` aggregation.

## Tech

- Java 21, Maven
- PostgreSQL (JDBC driver `org.postgresql:postgresql`)
- `PreparedStatement` for every query (no string concatenation → no SQL injection)
- JUnit 5 tests run against in-memory **H2 in PostgreSQL mode**, so the SQL is
  verified without needing a running PostgreSQL server

## Project layout

```
src/main/java/com/sahil/library
├── cli/LibraryApp.java        # interactive menu (main class)
├── service/LibraryService.java
├── dao/                       # BookDao, MemberDao, LoanDao, DataAccessException
├── db/                        # ConnectionFactory, Database (DriverManager)
└── model/                     # Book, Member, Loan, LoanRecord
src/main/resources/schema.sql  # tables, constraints, indexes (IF NOT EXISTS)
src/test/java/...              # JUnit 5 tests against H2 (PostgreSQL mode)
```

## Database setup

Create a PostgreSQL database and point the app at it with environment variables
(no credentials are stored in the code):

```bash
createdb library
export JDBC_URL="jdbc:postgresql://localhost:5432/library"
export JDBC_USER="your_user"
export JDBC_PASSWORD="your_password"
```

Defaults, if the variables are unset:
`jdbc:postgresql://localhost:5432/library`, user `postgres`, password `postgres`.

The schema is created automatically on first run (every statement uses
`IF NOT EXISTS`, so it is safe to run repeatedly).

## Build and run

```bash
mvn test          # run the JUnit tests (uses in-memory H2)
mvn package       # build target/library-management-jdbc.jar
java -jar target/library-management-jdbc.jar
```

You will get an interactive menu:

```
1) Add book        2) List books     3) Search books
4) Add member      5) List members
6) Borrow book     7) Return book    8) Currently borrowed
9) Borrowing history   10) Most borrowed report
0) Exit
```
