package com.voidmain.library.model;

public record LoanSummary(int loanId, String memberName, String bookTitle, String status) {
    @Override
    public String toString() {
        return String.format("#%d | %-15s | %-28s | %s", loanId, memberName, bookTitle, status);
    }
}