package com.sahil.library;

import com.sahil.library.dao.DataAccessException;
import com.sahil.library.db.ConnectionFactory;
import com.sahil.library.db.Database;
import com.sahil.library.model.Book;
import com.sahil.library.model.LoanRecord;
import com.sahil.library.model.Member;
import com.sahil.library.service.LibraryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises the JDBC data-access and transaction logic against an in-memory H2
 * database running in PostgreSQL-compatibility mode, so the same SQL the app
 * sends to PostgreSQL is verified without a running server.
 */
class LibraryServiceTest {

    // A unique in-memory database per test keeps them isolated.
    private static final AtomicInteger DB_COUNTER = new AtomicInteger();

    private ConnectionFactory factory;
    private LibraryService service;

    @BeforeEach
    void setUp() throws SQLException {
        String url = "jdbc:h2:mem:library_" + DB_COUNTER.incrementAndGet()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
        factory = () -> DriverManager.getConnection(url, "sa", "");
        Database.initSchema(factory);
        service = new LibraryService(factory);
    }

    @AfterEach
    void tearDown() throws SQLException {
        try (Connection conn = factory.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
        }
    }

    @Test
    void borrowingDecrementsAvailableCopiesAndReturningRestoresThem() {
        Book book = service.addBook("Clean Code", "Robert C. Martin", "9780132350884", 2);
        Member member = service.addMember("Asha Rao", "asha@example.com");

        int loanId = service.borrowBook(book.getId(), member.getId());
        assertEquals(1, availableCopies(book.getId()), "one copy should be out on loan");

        assertTrue(service.returnBook(loanId));
        assertEquals(2, availableCopies(book.getId()), "returning should restore the copy");
    }

    @Test
    void borrowingWithNoAvailableCopiesFailsAndLeavesCountUnchanged() {
        Book book = service.addBook("The Pragmatic Programmer", "Hunt & Thomas", "9780201616224", 1);
        Member member = service.addMember("Vik Shah", "vik@example.com");

        service.borrowBook(book.getId(), member.getId()); // takes the only copy
        assertEquals(0, availableCopies(book.getId()));

        DataAccessException ex = assertThrows(DataAccessException.class,
                () -> service.borrowBook(book.getId(), member.getId()));
        assertTrue(ex.getMessage().toLowerCase().contains("available"));
        assertEquals(0, availableCopies(book.getId()), "a failed borrow must not change the count");
    }

    @Test
    void returningAnAlreadyReturnedLoanReportsFalseAndDoesNotDoubleCount() {
        Book book = service.addBook("Effective Java", "Joshua Bloch", "9780134685991", 3);
        Member member = service.addMember("Lena Fox", "lena@example.com");

        int loanId = service.borrowBook(book.getId(), member.getId());
        assertTrue(service.returnBook(loanId));
        assertFalse(service.returnBook(loanId), "second return should be rejected");
        assertEquals(3, availableCopies(book.getId()));
    }

    @Test
    void historyJoinsLoansWithBookAndMemberNames() {
        Book book = service.addBook("Refactoring", "Martin Fowler", "9780134757599", 1);
        Member member = service.addMember("Omar Diaz", "omar@example.com");
        service.borrowBook(book.getId(), member.getId());

        List<LoanRecord> history = service.borrowingHistory();
        assertEquals(1, history.size());
        LoanRecord record = history.get(0);
        assertEquals("Refactoring", record.bookTitle());
        assertEquals("Omar Diaz", record.memberName());
        assertFalse(record.isReturned());
    }

    @Test
    void mostBorrowedAggregatesLoanCountsPerBook() {
        Book popular = service.addBook("Design Patterns", "Gang of Four", "9780201633610", 5);
        Book quiet = service.addBook("SQL Antipatterns", "Bill Karwin", "9781934356555", 5);
        Member member = service.addMember("Priya Nair", "priya@example.com");

        int first = service.borrowBook(popular.getId(), member.getId());
        service.returnBook(first);
        service.borrowBook(popular.getId(), member.getId());
        service.borrowBook(quiet.getId(), member.getId());

        Map<String, Integer> counts = service.mostBorrowed();
        assertEquals(2, counts.get("Design Patterns"));
        assertEquals(1, counts.get("SQL Antipatterns"));
        // most popular first
        assertEquals("Design Patterns", counts.keySet().iterator().next());
    }

    @Test
    void searchMatchesTitleOrAuthorCaseInsensitively() {
        service.addBook("Java Concurrency in Practice", "Brian Goetz", "9780321349606", 1);
        service.addBook("Database Internals", "Alex Petrov", "9781492040347", 1);

        assertEquals(1, service.searchBooks("java").size());
        assertEquals(1, service.searchBooks("petrov").size());
        assertTrue(service.searchBooks("nonexistent").isEmpty());
    }

    private int availableCopies(int bookId) {
        return service.listBooks().stream()
                .filter(b -> b.getId() == bookId)
                .findFirst()
                .map(Book::getAvailableCopies)
                .orElseThrow();
    }
}
