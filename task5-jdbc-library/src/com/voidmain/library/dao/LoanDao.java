package com.voidmain.library.dao;

import com.voidmain.library.config.DatabaseConfig;
import com.voidmain.library.model.LoanSummary;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class LoanDao {

    public int borrowBookTransactional(int memberId, int bookId) throws SQLException {
        String decrementSql = """
                UPDATE books
                SET available_copies = available_copies - 1
                WHERE book_id = ? AND available_copies > 0
                """;
        String insertLoanSql = """
                INSERT INTO loans (member_id, book_id, status)
                VALUES (?, ?, 'ACTIVE')
                """;

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement updateStmt = conn.prepareStatement(decrementSql);
                 PreparedStatement insertStmt = conn.prepareStatement(insertLoanSql, Statement.RETURN_GENERATED_KEYS)) {

                updateStmt.setInt(1, bookId);
                int updated = updateStmt.executeUpdate();
                if (updated == 0) {
                    throw new SQLException("Book unavailable or not found: " + bookId);
                }

                insertStmt.setInt(1, memberId);
                insertStmt.setInt(2, bookId);
                insertStmt.executeUpdate();

                int loanId;
                try (ResultSet keys = insertStmt.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to retrieve generated loan_id.");
                    }
                    loanId = keys.getInt(1);
                }

                conn.commit();
                return loanId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean returnBookTransactional(int loanId) throws SQLException {
        String findLoanSql = "SELECT book_id FROM loans WHERE loan_id = ? AND status = 'ACTIVE'";
        String closeLoanSql = "UPDATE loans SET status = 'RETURNED', returned_on = DATE('now') WHERE loan_id = ?";
        String restoreCopySql = "UPDATE books SET available_copies = available_copies + 1 WHERE book_id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement findStmt = conn.prepareStatement(findLoanSql)) {
                findStmt.setInt(1, loanId);
                int bookId;
                try (ResultSet rs = findStmt.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    bookId = rs.getInt("book_id");
                }

                try (PreparedStatement closeStmt = conn.prepareStatement(closeLoanSql);
                     PreparedStatement restoreStmt = conn.prepareStatement(restoreCopySql)) {
                    closeStmt.setInt(1, loanId);
                    closeStmt.executeUpdate();

                    restoreStmt.setInt(1, bookId);
                    restoreStmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<LoanSummary> listLoansWithJoin() throws SQLException {
        String sql = """
                SELECT l.loan_id, m.full_name, b.title, l.status
                FROM loans l
                JOIN members m ON l.member_id = m.member_id
                JOIN books b ON l.book_id = b.book_id
                ORDER BY l.loan_id DESC
                """;
        List<LoanSummary> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                results.add(new LoanSummary(
                        rs.getInt("loan_id"),
                        rs.getString("full_name"),
                        rs.getString("title"),
                        rs.getString("status")
                ));
            }
        }
        return results;
    }

    public void printBorrowingReport() throws SQLException {
        String sql = """
                SELECT m.full_name,
                       COUNT(l.loan_id) AS total_loans,
                       COALESCE(SUM(CASE WHEN l.status = 'ACTIVE' THEN 1 ELSE 0 END), 0) AS active_loans
                FROM members m
                LEFT JOIN loans l ON m.member_id = l.member_id
                WHERE m.member_id IN (SELECT DISTINCT member_id FROM loans)
                GROUP BY m.member_id, m.full_name
                ORDER BY total_loans DESC
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                System.out.printf("  %s -> total=%d, active=%d%n",
                        rs.getString("full_name"),
                        rs.getInt("total_loans"),
                        rs.getInt("active_loans"));
            }
        }
    }
}