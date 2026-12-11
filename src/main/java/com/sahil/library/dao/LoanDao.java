package com.sahil.library.dao;

import com.sahil.library.db.ConnectionFactory;
import com.sahil.library.model.LoanRecord;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC data-access for borrowing records. Borrow and return are run inside a
 * single transaction so a loan row and the book's available-copy count always
 * stay consistent.
 */
public class LoanDao {

    private final ConnectionFactory factory;

    public LoanDao(ConnectionFactory factory) {
        this.factory = factory;
    }

    /**
     * Borrows a book for a member: checks availability, inserts a loan row, and
     * decrements the book's available copies — all or nothing.
     *
     * @return the new loan's id
     * @throws DataAccessException if the book has no available copies
     */
    public int borrow(int bookId, int memberId, LocalDate borrowedDate, LocalDate dueDate) {
        Connection conn = null;
        try {
            conn = factory.getConnection();
            conn.setAutoCommit(false);

            int available = lockBookCopies(conn, bookId);
            if (available <= 0) {
                conn.rollback();
                throw new DataAccessException("No available copies for book " + bookId);
            }

            int loanId;
            String insert = "INSERT INTO loans (book_id, member_id, borrowed_date, due_date) " +
                    "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, bookId);
                ps.setInt(2, memberId);
                ps.setDate(3, Date.valueOf(borrowedDate));
                ps.setDate(4, Date.valueOf(dueDate));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    loanId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE books SET available_copies = available_copies - 1 WHERE id = ?")) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }

            conn.commit();
            return loanId;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DataAccessException("Borrow failed", e);
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Returns a borrowed book: marks the loan returned and increments the book's
     * available copies — all or nothing.
     *
     * @return true if an open loan was found and closed
     */
    public boolean returnLoan(int loanId, LocalDate returnedDate) {
        Connection conn = null;
        try {
            conn = factory.getConnection();
            conn.setAutoCommit(false);

            int bookId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT book_id, returned_date FROM loans WHERE id = ?")) {
                ps.setInt(1, loanId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    if (rs.getDate("returned_date") != null) {
                        conn.rollback();
                        return false; // already returned
                    }
                    bookId = rs.getInt("book_id");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE loans SET returned_date = ? WHERE id = ?")) {
                ps.setDate(1, Date.valueOf(returnedDate));
                ps.setInt(2, loanId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE books SET available_copies = available_copies + 1 WHERE id = ?")) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DataAccessException("Return failed", e);
        } finally {
            closeQuietly(conn);
        }
    }

    /** Full borrowing history, newest first (demonstrates multi-table JOIN + ORDER BY). */
    public List<LoanRecord> history() {
        return historyQuery(
                "SELECT l.id, b.title, m.name, l.borrowed_date, l.due_date, l.returned_date " +
                        "FROM loans l " +
                        "JOIN books b ON b.id = l.book_id " +
                        "JOIN members m ON m.id = l.member_id " +
                        "ORDER BY l.borrowed_date DESC, l.id DESC",
                ps -> {});
    }

    /** Borrowing history for one member (JOIN + WHERE). */
    public List<LoanRecord> historyForMember(int memberId) {
        return historyQuery(
                "SELECT l.id, b.title, m.name, l.borrowed_date, l.due_date, l.returned_date " +
                        "FROM loans l " +
                        "JOIN books b ON b.id = l.book_id " +
                        "JOIN members m ON m.id = l.member_id " +
                        "WHERE l.member_id = ? " +
                        "ORDER BY l.borrowed_date DESC, l.id DESC",
                ps -> ps.setInt(1, memberId));
    }

    /** Currently out (not yet returned) loans (JOIN + filter on NULL). */
    public List<LoanRecord> activeLoans() {
        return historyQuery(
                "SELECT l.id, b.title, m.name, l.borrowed_date, l.due_date, l.returned_date " +
                        "FROM loans l " +
                        "JOIN books b ON b.id = l.book_id " +
                        "JOIN members m ON m.id = l.member_id " +
                        "WHERE l.returned_date IS NULL " +
                        "ORDER BY l.due_date ASC",
                ps -> {});
    }

    /**
     * How many times each book has been borrowed, most popular first
     * (demonstrates GROUP BY + COUNT aggregation).
     */
    public Map<String, Integer> borrowCountsByBook() {
        String sql = "SELECT b.title, COUNT(l.id) AS loan_count " +
                "FROM books b LEFT JOIN loans l ON l.book_id = b.id " +
                "GROUP BY b.title " +
                "ORDER BY loan_count DESC, b.title ASC";
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("title"), rs.getInt("loan_count"));
            }
            return counts;
        } catch (SQLException e) {
            throw new DataAccessException("Aggregation failed", e);
        }
    }

    // --- helpers ---

    private int lockBookCopies(Connection conn, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT available_copies FROM books WHERE id = ?")) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Book not found: " + bookId);
                }
                return rs.getInt("available_copies");
            }
        }
    }

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<LoanRecord> historyQuery(String sql, Binder binder) {
        List<LoanRecord> records = new ArrayList<>();
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date returned = rs.getDate("returned_date");
                    records.add(new LoanRecord(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("name"),
                            rs.getDate("borrowed_date").toLocalDate(),
                            rs.getDate("due_date").toLocalDate(),
                            returned != null ? returned.toLocalDate() : null
                    ));
                }
            }
            return records;
        } catch (SQLException e) {
            throw new DataAccessException("History query failed", e);
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
