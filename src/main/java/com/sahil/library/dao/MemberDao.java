package com.sahil.library.dao;

import com.sahil.library.db.ConnectionFactory;
import com.sahil.library.model.Member;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access object for {@link Member} rows. */
public class MemberDao {

    private final ConnectionFactory factory;

    public MemberDao(ConnectionFactory factory) {
        this.factory = factory;
    }

    public Member create(Member member) {
        String sql = "INSERT INTO members (name, email, joined_date) VALUES (?, ?, ?)";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setDate(3, Date.valueOf(member.getJoinedDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    member.setId(keys.getInt(1));
                }
            }
            return member;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create member", e);
        }
    }

    public Optional<Member> findById(int id) {
        String sql = "SELECT * FROM members WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load member " + id, e);
        }
    }

    public List<Member> findAll() {
        String sql = "SELECT * FROM members ORDER BY name ASC";
        List<Member> members = new ArrayList<>();
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                members.add(map(rs));
            }
            return members;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list members", e);
        }
    }

    public boolean update(Member member) {
        String sql = "UPDATE members SET name = ?, email = ? WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setInt(3, member.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update member " + member.getId(), e);
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM members WHERE id = ?";
        try (Connection conn = factory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete member " + id, e);
        }
    }

    private Member map(ResultSet rs) throws SQLException {
        Member member = new Member();
        member.setId(rs.getInt("id"));
        member.setName(rs.getString("name"));
        member.setEmail(rs.getString("email"));
        Date joined = rs.getDate("joined_date");
        member.setJoinedDate(joined != null ? joined.toLocalDate() : LocalDate.now());
        return member;
    }
}
