package controller;

import dao.AccountDAO;
import dao.TransactionDAO;
import dao.TransferDAO;
import model.Account;
import model.InterestBearing;
import model.SavingsAccount;
import model.Transaction;

import java.util.List;

public class AccountController {
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final TransferDAO transferDAO = new TransferDAO();

    private Account find(String accountNumber) {
        Account a = accountDAO.findByNumber(accountNumber);
        if (a == null) {
            throw new IllegalArgumentException("Account not found: " + accountNumber);
        }
        return a;
    }

    private static String shortNumber(String number) {
        return "..." + (number.length() > 4 ? number.substring(number.length() - 4) : number);
    }

    // ---------- deposits and withdrawals ----------

    public double deposit(String accountNumber, double amount) {
        Account a = find(accountNumber);
        a.deposit(amount);
        accountDAO.updateBalance(a);
        transactionDAO.record(accountNumber, "DEPOSIT", amount, a.getBalance());
        return a.getBalance();
    }

    public double withdraw(String accountNumber, double amount) {
        Account a = find(accountNumber);
        a.withdraw(amount);
        accountDAO.updateBalance(a);
        transactionDAO.record(accountNumber, "WITHDRAWAL", amount, a.getBalance());
        return a.getBalance();
    }

    // ---------- transfers ----------

    // shows who owns an account number, so the sender can check before sending
    public String lookupRecipient(String accountNumber) {
        String n = accountNumber == null ? "" : accountNumber.replaceAll("\\s", "");
        if (n.isEmpty()) {
            throw new IllegalArgumentException("Enter the recipient's account number");
        }
        Account a = accountDAO.findByNumber(n);
        if (a == null) {
            throw new IllegalArgumentException("No account found with that number");
        }
        return a.getOwner().getDisplayName() + " (" + a.getTypeName() + " account "
                + shortNumber(n) + ")";
    }

    public double transfer(int customerId, String fromNumber, String toNumber, double amount) {
        String to = toNumber == null ? "" : toNumber.replaceAll("\\s", "");
        if (to.isEmpty()) {
            throw new IllegalArgumentException("Choose or enter the account to send to");
        }
        if (fromNumber.equals(to)) {
            throw new IllegalArgumentException("Choose a different account to send to");
        }
        Account from = find(fromNumber);
        if (from.getOwner().getId() != customerId) {
            throw new IllegalArgumentException("That account does not belong to you");
        }
        Account dest = accountDAO.findByNumber(to);
        if (dest == null) {
            throw new IllegalArgumentException("No account found with that number");
        }

        from.withdraw(amount);   // the account type decides whether it may send money
        dest.deposit(amount);

        transferDAO.transfer(fromNumber, from.getBalance(), to, dest.getBalance(), amount,
                "To " + dest.getOwner().getDisplayName() + " (" + dest.getDisplayName() + ")",
                "From " + from.getOwner().getDisplayName() + " (" + from.getDisplayName() + ")");
        return from.getBalance();
    }

    // ---------- closing an account ----------

    public void closeAccount(int customerId, String accountNumber, String destinationNumber) {
        Account a = find(accountNumber);
        if (a.getOwner().getId() != customerId) {
            throw new IllegalArgumentException("That account does not belong to you");
        }
        double balance = a.getBalance();
        if (balance > 0.004) {
            if (destinationNumber == null || destinationNumber.isBlank()) {
                throw new IllegalArgumentException(
                        "Choose an account to move the remaining balance to");
            }
            if (destinationNumber.equals(accountNumber)) {
                throw new IllegalArgumentException("Choose a different account to receive the balance");
            }
            Account dest = find(destinationNumber);
            if (dest.getOwner().getId() != customerId) {
                throw new IllegalArgumentException("That account does not belong to you");
            }
            double moved = a.closeOut();
            dest.deposit(moved);
            transferDAO.closeAccount(accountNumber, destinationNumber, dest.getBalance(), moved,
                    "Balance from closed account " + a.getDisplayName());
        } else {
            transferDAO.closeAccount(accountNumber, null, 0, 0, null);
        }
    }

    // ---------- reading ----------

    public double getBalance(String accountNumber) {
        return find(accountNumber).getBalance();
    }

    public List<Transaction> getHistory(String accountNumber) {
        return transactionDAO.findByAccount(accountNumber);
    }

    public boolean canWithdraw(String accountNumber) {
        return !(find(accountNumber) instanceof SavingsAccount);
    }

    public String getAccountType(String accountNumber) {
        return find(accountNumber).getTypeName();
    }

    public String getAccountName(String accountNumber) {
        return find(accountNumber).getDisplayName();
    }

    // for lists: "Holiday Fund - Savings ...4821"
    public String getAccountLabel(String accountNumber) {
        Account a = find(accountNumber);
        return a.getDisplayName() + " - " + a.getTypeName() + " " + shortNumber(accountNumber);
    }

    // Stands in for the Scheduler actor: pays interest to every interest-bearing account
    public int payInterestToAll() {
        int paid = 0;
        for (Account a : accountDAO.findAll()) {
            if (a instanceof InterestBearing ib) {
                double before = a.getBalance();
                ib.payInterest();
                accountDAO.updateBalance(a);
                transactionDAO.record(a.getAccountNumber(), "INTEREST",
                        a.getBalance() - before, a.getBalance(), "Monthly interest");
                paid++;
            }
        }
        return paid;
    }
}