package com.sahil.library.model;

import java.time.LocalDate;

/**
 * A borrowing-history row joining a loan with its book and member. Used for
 * reports produced with SQL joins.
 */
public record LoanRecord(
        int loanId,
        String bookTitle,
        String memberName,
        LocalDate borrowedDate,
        LocalDate dueDate,
        LocalDate returnedDate
) {
    public boolean isReturned() {
        return returnedDate != null;
    }

    @Override
    public String toString() {
        String status = returnedDate != null ? "returned " + returnedDate : "OUT (due " + dueDate + ")";
        return "loan #%d  \"%s\"  ->  %s  borrowed %s  [%s]"
                .formatted(loanId, bookTitle, memberName, borrowedDate, status);
    }
}
