package model;

public abstract class Account {
    private String accountNumber;
    private String name;
    private double balance;
    private String branch;
    private Customer owner;

    public Account(String accountNumber, String branch, Customer owner) {
        this.accountNumber = accountNumber;
        this.branch = branch;
        this.owner = owner;
        this.balance = 0;
        owner.addAccount(this);
    }

    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Enter an amount greater than zero");
        }
        balance += amount;
    }

    public void deposit(double amount, String note) {
        deposit(amount);
        System.out.println("Deposit note: " + note);
    }

    public abstract void withdraw(double amount);

    protected void setBalance(double balance) { this.balance = balance; }

    // Used by the DAO to restore a balance loaded from the database
    public void restoreBalance(double balance) { this.balance = balance; }

    // empties the account when it is closed, and returns what was in it
    public double closeOut() {
        double remaining = balance;
        balance = 0;
        return remaining;
    }

    // "Savings", "Investment" or "Cheque"
    public String getTypeName() {
        return getClass().getSimpleName().replace("Account", "");
    }

    // the name the customer chose, or the type if no name was given
    public String getDisplayName() {
        return (name == null || name.isBlank()) ? getTypeName() : name;
    }

    public void setName(String name) { this.name = name; }
    public String getName() { return name; }
    public double getBalance() { return balance; }
    public String getAccountNumber() { return accountNumber; }
    public String getBranch() { return branch; }
    public Customer getOwner() { return owner; }
}