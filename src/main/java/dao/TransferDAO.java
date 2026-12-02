package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

// Moves money using ONE database transaction: either every step is saved, or none is.
public class TransferDAO {

    public void transfer(String fromNumber, double newFromBalance,
                         String toNumber, double newToBalance,
                         double amount, String outNote, String inNote) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                setBalance(conn, fromNumber, newFromBalance);
                setBalance(conn, toNumber, newToBalance);
                addTransaction(conn, fromNumber, "TRANSFER OUT", amount, newFromBalance, outNote);
                addTransaction(conn, toNumber, "TRANSFER IN", amount, newToBalance, inNote);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("The transfer failed and no money was moved", e);
        }
    }

    // moves the remaining balance (if any) and then removes the closing account
    public void closeAccount(String closingNumber, String destinationNumber,
                             double newDestinationBalance, double amount, String note) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (destinationNumber != null && amount > 0) {
                    setBalance(conn, destinationNumber, newDestinationBalance);
                    addTransaction(conn, destinationNumber, "TRANSFER IN", amount,
                            newDestinationBalance, note);
                }
                run(conn, "DELETE FROM transactions WHERE account_number = ?", closingNumber);
                run(conn, "DELETE FROM accounts WHERE account_number = ?", closingNumber);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("The account could not be closed and nothing was changed", e);
        }
    }

    private void setBalance(Connection conn, String accountNumber, double balance)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE accounts SET balance = ? WHERE account_number = ?")) {
            ps.setDouble(1, balance);
            ps.setString(2, accountNumber);
            ps.executeUpdate();
        }
    }

    private void addTransaction(Connection conn, String accountNumber, String type,
                                double amount, double balanceAfter, String description)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO transactions (account_number, txn_type, amount, balance_after, "
                        + "description) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, accountNumber);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setDouble(4, balanceAfter);
            ps.setString(5, description);
            ps.executeUpdate();
        }
    }

    private void run(Connection conn, String sql, String param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            ps.executeUpdate();
        }
    }
}