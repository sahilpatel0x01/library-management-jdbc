package com.sahil.library.cli;

import com.sahil.library.db.Database;
import com.sahil.library.model.Book;
import com.sahil.library.model.LoanRecord;
import com.sahil.library.model.Member;
import com.sahil.library.service.LibraryService;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Interactive command-line front end for the library. Reads connection
 * settings from the environment (JDBC_URL / JDBC_USER / JDBC_PASSWORD) and
 * drives the service with a simple text menu.
 */
public class LibraryApp {

    private final LibraryService service;
    private final Scanner in;

    public LibraryApp(LibraryService service, Scanner in) {
        this.service = service;
        this.in = in;
    }

    public static void main(String[] args) throws Exception {
        Database database = Database.fromEnvironment();
        Database.initSchema(database);
        LibraryService service = new LibraryService(database);

        System.out.println("Library Management System");
        new LibraryApp(service, new Scanner(System.in)).run();
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = in.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> addBook();
                    case "2" -> listBooks();
                    case "3" -> searchBooks();
                    case "4" -> addMember();
                    case "5" -> listMembers();
                    case "6" -> borrow();
                    case "7" -> returnBook();
                    case "8" -> currentlyBorrowed();
                    case "9" -> history();
                    case "10" -> mostBorrowed();
                    case "0" -> running = false;
                    default -> System.out.println("Unknown option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
            System.out.println();
        }
        System.out.println("Goodbye.");
    }

    private void printMenu() {
        System.out.println("""
                1) Add book        2) List books     3) Search books
                4) Add member      5) List members
                6) Borrow book     7) Return book    8) Currently borrowed
                9) Borrowing history   10) Most borrowed report
                0) Exit""");
        System.out.print("> ");
    }

    private void addBook() {
        String title = prompt("Title");
        String author = prompt("Author");
        String isbn = prompt("ISBN");
        int copies = promptInt("Copies");
        Book book = service.addBook(title, author, isbn, copies);
        System.out.println("Added book #" + book.getId());
    }

    private void listBooks() {
        List<Book> books = service.listBooks();
        if (books.isEmpty()) {
            System.out.println("No books.");
            return;
        }
        for (Book b : books) {
            System.out.printf("#%d  %s — %s  [%d/%d available]  ISBN %s%n",
                    b.getId(), b.getTitle(), b.getAuthor(),
                    b.getAvailableCopies(), b.getTotalCopies(), b.getIsbn());
        }
    }

    private void searchBooks() {
        String term = prompt("Search term");
        List<Book> books = service.searchBooks(term);
        if (books.isEmpty()) {
            System.out.println("No matches.");
            return;
        }
        for (Book b : books) {
            System.out.printf("#%d  %s — %s%n", b.getId(), b.getTitle(), b.getAuthor());
        }
    }

    private void addMember() {
        String name = prompt("Name");
        String email = prompt("Email");
        Member member = service.addMember(name, email);
        System.out.println("Added member #" + member.getId());
    }

    private void listMembers() {
        List<Member> members = service.listMembers();
        if (members.isEmpty()) {
            System.out.println("No members.");
            return;
        }
        for (Member m : members) {
            System.out.printf("#%d  %s  <%s>  joined %s%n",
                    m.getId(), m.getName(), m.getEmail(), m.getJoinedDate());
        }
    }

    private void borrow() {
        int bookId = promptInt("Book id");
        int memberId = promptInt("Member id");
        int loanId = service.borrowBook(bookId, memberId);
        System.out.println("Borrowed. Loan #" + loanId + " (due in 14 days)");
    }

    private void returnBook() {
        int loanId = promptInt("Loan id");
        boolean ok = service.returnBook(loanId);
        System.out.println(ok ? "Returned." : "No open loan with that id.");
    }

    private void currentlyBorrowed() {
        printLoans(service.currentlyBorrowed());
    }

    private void history() {
        printLoans(service.borrowingHistory());
    }

    private void mostBorrowed() {
        Map<String, Integer> counts = service.mostBorrowed();
        if (counts.isEmpty()) {
            System.out.println("No books.");
            return;
        }
        counts.forEach((title, count) ->
                System.out.printf("%4d  %s%n", count, title));
    }

    private void printLoans(List<LoanRecord> loans) {
        if (loans.isEmpty()) {
            System.out.println("No loans.");
            return;
        }
        for (LoanRecord l : loans) {
            String status = l.returnedDate() == null
                    ? "out, due " + l.dueDate()
                    : "returned " + l.returnedDate();
            System.out.printf("Loan #%d  \"%s\"  by %s  (borrowed %s, %s)%n",
                    l.loanId(), l.bookTitle(), l.memberName(), l.borrowedDate(), status);
        }
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return in.nextLine().trim();
    }

    private int promptInt(String label) {
        System.out.print(label + ": ");
        return Integer.parseInt(in.nextLine().trim());
    }
}
