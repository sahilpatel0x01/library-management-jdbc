package com.sahil.library.service;

import com.sahil.library.dao.BookDao;
import com.sahil.library.dao.LoanDao;
import com.sahil.library.dao.MemberDao;
import com.sahil.library.db.ConnectionFactory;
import com.sahil.library.model.Book;
import com.sahil.library.model.LoanRecord;
import com.sahil.library.model.Member;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Coordinates the DAOs and holds the small amount of business logic that sits
 * above plain data access (default loan length, sensible validation).
 */
public class LibraryService {

    private static final int DEFAULT_LOAN_DAYS = 14;

    private final BookDao books;
    private final MemberDao members;
    private final LoanDao loans;

    public LibraryService(ConnectionFactory factory) {
        this.books = new BookDao(factory);
        this.members = new MemberDao(factory);
        this.loans = new LoanDao(factory);
    }

    // --- books ---

    public Book addBook(String title, String author, String isbn, int copies) {
        if (copies < 0) {
            throw new IllegalArgumentException("Copies cannot be negative");
        }
        Book book = new Book(title, author, isbn, copies, copies);
        return books.create(book);
    }

    public List<Book> listBooks() {
        return books.findAll();
    }

    public List<Book> searchBooks(String term) {
        return books.search(term);
    }

    public boolean removeBook(int id) {
        return books.delete(id);
    }

    // --- members ---

    public Member addMember(String name, String email) {
        Member member = new Member(name, email, LocalDate.now());
        return members.create(member);
    }

    public List<Member> listMembers() {
        return members.findAll();
    }

    public boolean removeMember(int id) {
        return members.delete(id);
    }

    // --- loans ---

    public int borrowBook(int bookId, int memberId) {
        LocalDate today = LocalDate.now();
        return loans.borrow(bookId, memberId, today, today.plusDays(DEFAULT_LOAN_DAYS));
    }

    public boolean returnBook(int loanId) {
        return loans.returnLoan(loanId, LocalDate.now());
    }

    public List<LoanRecord> borrowingHistory() {
        return loans.history();
    }

    public List<LoanRecord> borrowingHistory(int memberId) {
        return loans.historyForMember(memberId);
    }

    public List<LoanRecord> currentlyBorrowed() {
        return loans.activeLoans();
    }

    public Map<String, Integer> mostBorrowed() {
        return loans.borrowCountsByBook();
    }
}
