package com.voidmain.library.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConfig {
    private static final String URL =
            System.getenv().getOrDefault("DB_URL", "jdbc:sqlite:library.db");

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initializeDatabase() throws SQLException {
        String membersSql = """
                CREATE TABLE IF NOT EXISTS members (
                    member_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                )
                """;
        String booksSql = """
                CREATE TABLE IF NOT EXISTS books (
                    book_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    isbn TEXT NOT NULL UNIQUE,
                    title TEXT NOT NULL,
                    author TEXT NOT NULL,
                    total_copies INTEGER NOT NULL CHECK (total_copies >= 0),
                    available_copies INTEGER NOT NULL CHECK (available_copies >= 0 AND available_copies <= total_copies)
                )
                """;
        String loansSql = """
                CREATE TABLE IF NOT EXISTS loans (
                    loan_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    member_id INTEGER NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
                    book_id INTEGER NOT NULL REFERENCES books(book_id) ON DELETE RESTRICT,
                    borrowed_on TEXT NOT NULL DEFAULT (DATE('now')),
                    returned_on TEXT NULL,
                    status TEXT NOT NULL CHECK (status IN ('ACTIVE', 'RETURNED'))
                )
                """;
        String seedMemberSql = """
                INSERT OR IGNORE INTO members (member_id, full_name, email)
                VALUES (1, 'Bhuvana', 'bhuvana@example.com')
                """;
        String seedBookSql = """
                INSERT OR IGNORE INTO books (book_id, isbn, title, author, total_copies, available_copies)
                VALUES (1, '978-0134685991', 'Effective Java', 'Joshua Bloch', 3, 3)
                """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(membersSql);
            stmt.execute(booksSql);
            stmt.execute(loansSql);
            stmt.execute(seedMemberSql);
            stmt.execute(seedBookSql);
        }
    }
}