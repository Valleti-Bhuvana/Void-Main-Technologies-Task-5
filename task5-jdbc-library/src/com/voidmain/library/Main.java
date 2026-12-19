package com.voidmain.library;

import com.voidmain.library.config.DatabaseConfig;
import com.voidmain.library.dao.LoanDao;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        LoanDao dao = new LoanDao();
        try {
            DatabaseConfig.initializeDatabase();

            int loanId = dao.borrowBookTransactional(1, 1);
            System.out.println("Created loan #" + loanId);

            System.out.println("\n--- Active & Historical Loans (JOIN) ---");
            dao.listLoansWithJoin().forEach(System.out::println);

            System.out.println("\n--- Member Borrowing Report (GROUP BY + Subquery) ---");
            dao.printBorrowingReport();

            boolean returned = dao.returnBookTransactional(loanId);
            System.out.println("\nReturned loan #" + loanId + ": " + returned);
        } catch (SQLException ex) {
            System.err.println("DB operation failed (rolled back if mid-transaction): " + ex.getMessage());
        }
    }
}
