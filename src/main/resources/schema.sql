-- Library Management System schema (PostgreSQL).
-- Also loads under H2's PostgreSQL compatibility mode for tests.

CREATE TABLE IF NOT EXISTS books (
    id               SERIAL PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    author           VARCHAR(255) NOT NULL,
    isbn             VARCHAR(32)  NOT NULL UNIQUE,
    total_copies     INT          NOT NULL CHECK (total_copies >= 0),
    available_copies INT          NOT NULL CHECK (available_copies >= 0)
);

CREATE TABLE IF NOT EXISTS members (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    joined_date DATE         NOT NULL
);

CREATE TABLE IF NOT EXISTS loans (
    id            SERIAL PRIMARY KEY,
    book_id       INT  NOT NULL REFERENCES books(id),
    member_id     INT  NOT NULL REFERENCES members(id),
    borrowed_date DATE NOT NULL,
    due_date      DATE NOT NULL,
    returned_date DATE
);

CREATE INDEX IF NOT EXISTS idx_loans_member ON loans(member_id);
CREATE INDEX IF NOT EXISTS idx_loans_book   ON loans(book_id);
