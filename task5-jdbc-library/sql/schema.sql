CREATE TABLE IF NOT EXISTS members (
    member_id SERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS books (
    book_id SERIAL PRIMARY KEY,
    isbn VARCHAR(20) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    author VARCHAR(100) NOT NULL,
    total_copies INT NOT NULL CHECK (total_copies >= 0),
    available_copies INT NOT NULL CHECK (available_copies >= 0 AND available_copies <= total_copies)
);

CREATE TABLE IF NOT EXISTS loans (
    loan_id SERIAL PRIMARY KEY,
    member_id INT NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
    book_id INT NOT NULL REFERENCES books(book_id) ON DELETE RESTRICT,
    borrowed_on DATE NOT NULL DEFAULT CURRENT_DATE,
    returned_on DATE NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'RETURNED'))
);

CREATE INDEX IF NOT EXISTS idx_loans_member_status ON loans(member_id, status);
CREATE INDEX IF NOT EXISTS idx_books_title ON books(title);

-- Sample JOIN + Aggregation + Subquery report query:
SELECT
    m.full_name,
    COUNT(l.loan_id) AS total_loans,
    SUM(CASE WHEN l.status = 'ACTIVE' THEN 1 ELSE 0 END) AS active_loans
FROM members m
LEFT JOIN loans l ON m.member_id = l.member_id
WHERE m.member_id IN (SELECT DISTINCT member_id FROM loans)
GROUP BY m.member_id, m.full_name
ORDER BY total_loans DESC;