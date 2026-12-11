package com.sahil.library.dao;

import com.sahil.library.db.ConnectionFactory;
import com.sahil.library.model.Book;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC data-access object for {@link Book} rows. All queries use
 * {@link PreparedStatement} to avoid SQL injection.
 */
public class BookDao {

    private final ConnectionFactory factory;

    public BookDao(ConnectionFactory factory) {
        this.factory = factory;
    }

    public Book create(Book book) {
        String sql = "INSERT INTO books (title, author, isbn, total_copies, available_copies) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getIsbn());
            ps.setInt(4, book.getTotalCopies());
            ps.setInt(5, book.getAvailableCopies());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    book.setId(keys.getInt(1));
                }
            }
            return book;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create book", e);
        }
    }

    public Optional<Book> findById(int id) {
        String sql = "SELECT * FROM books WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load book " + id, e);
        }
    }

    /** All books, sorted by title (demonstrates ORDER BY). */
    public List<Book> findAll() {
        String sql = "SELECT * FROM books ORDER BY title ASC";
        return query(sql, ps -> {});
    }

    /** Case-insensitive search over title and author (demonstrates LIKE + filtering). */
    public List<Book> search(String term) {
        String sql = "SELECT * FROM books " +
                "WHERE LOWER(title) LIKE ? OR LOWER(author) LIKE ? " +
                "ORDER BY title ASC";
        String like = "%" + term.toLowerCase() + "%";
        return query(sql, ps -> {
            ps.setString(1, like);
            ps.setString(2, like);
        });
    }

    public boolean update(Book book) {
        String sql = "UPDATE books SET title = ?, author = ?, isbn = ?, " +
                "total_copies = ?, available_copies = ? WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getIsbn());
            ps.setInt(4, book.getTotalCopies());
            ps.setInt(5, book.getAvailableCopies());
            ps.setInt(6, book.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update book " + book.getId(), e);
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete book " + id, e);
        }
    }

    // --- helpers ---

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Book> query(String sql, Binder binder) {
        List<Book> books = new ArrayList<>();
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(map(rs));
                }
            }
            return books;
        } catch (SQLException e) {
            throw new DataAccessException("Query failed: " + sql, e);
        }
    }

    private Book map(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setIsbn(rs.getString("isbn"));
        book.setTotalCopies(rs.getInt("total_copies"));
        book.setAvailableCopies(rs.getInt("available_copies"));
        return book;
    }
}
