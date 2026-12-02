package controller;

import dao.AccountDAO;
import dao.CustomerDAO;
import dao.TransactionDAO;
import dao.UserDAO;
import model.*;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CustomerController {
    private static final String BRANCH = "Main Mall";

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO userDAO = new UserDAO();
    private final LoginController loginController = new LoginController();
    private final Random random = new Random();

    // ---------- validation helpers ----------

    private String cleanPhone(String phone) {
        String p = phone == null ? "" : phone.replaceAll("[\\s-]", "");
        if (!p.matches("\\+?[0-9]{7,15}")) {
            throw new IllegalArgumentException("Enter a valid phone number, for example 71234567");
        }
        return p;
    }

    private String cleanEmail(String email) {
        String e = email == null ? "" : email.trim();
        if (!e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        return e;
    }

    // ---------- individual customers ----------

    // simple version (used by the tests)
    public Customer register(String firstName, String surname, String address) {
        if (firstName.isBlank() || surname.isBlank() || address.isBlank()) {
            throw new IllegalArgumentException("All customer details are required");
        }
        Customer c = new Customer(firstName.trim(), surname.trim(), address.trim());
        customerDAO.save(c);
        return c;
    }

    // full version with contact details and checks
    public Customer register(String firstName, String surname, String address,
                             String phone, String email, String idNumber, LocalDate dob) {
        if (firstName.isBlank() || surname.isBlank() || address.isBlank()) {
            throw new IllegalArgumentException("First name, surname and address are required");
        }
        String p = cleanPhone(phone);
        String e = cleanEmail(email);
        String id = idNumber == null ? "" : idNumber.trim();
        if (!id.matches("[0-9]{9}")) {
            throw new IllegalArgumentException("ID (Omang) number must be 9 digits");
        }
        if (dob == null) {
            throw new IllegalArgumentException("Enter the date of birth as dd/mm/yyyy");
        }
        if (Period.between(dob, LocalDate.now()).getYears() < 18) {
            throw new IllegalArgumentException("The customer must be at least 18 years old");
        }
        for (Customer other : customerDAO.findAll()) {
            if (id.equals(other.getIdNumber())) {
                throw new IllegalArgumentException("A customer with that ID number is already registered");
            }
        }
        Customer c = new Customer(firstName.trim(), surname.trim(), address.trim(), p, e, id, dob);
        customerDAO.save(c);
        return c;
    }

    public RegistrationResult registerWithLogin(String firstName, String surname, String address,
                                                String phone, String email, String idNumber,
                                                LocalDate dob) {
        return createLogin(register(firstName, surname, address, phone, email, idNumber, dob));
    }

    // ---------- organisation customers ----------

    public Customer registerBusiness(String organisationName, String registrationNumber,
                                     String contactFirst, String contactLast, String address,
                                     String phone, String email) {
        if (organisationName.isBlank() || contactFirst.isBlank()
                || contactLast.isBlank() || address.isBlank()) {
            throw new IllegalArgumentException(
                    "Organisation name, contact person and address are required");
        }
        String reg = registrationNumber == null ? "" : registrationNumber.trim().toUpperCase();
        if (!reg.matches("[A-Z0-9/\\-]{5,20}")) {
            throw new IllegalArgumentException(
                    "Enter a valid registration number (5-20 letters or digits)");
        }
        String p = cleanPhone(phone);
        String e = cleanEmail(email);
        for (Customer other : customerDAO.findAll()) {
            if (reg.equals(other.getRegistrationNumber())) {
                throw new IllegalArgumentException(
                        "An organisation with that registration number is already registered");
            }
        }
        Customer c = Customer.business(organisationName.trim(), reg, contactFirst.trim(),
                contactLast.trim(), address.trim(), p, e);
        customerDAO.save(c);
        return c;
    }

    public RegistrationResult registerBusinessWithLogin(String organisationName,
                                                        String registrationNumber,
                                                        String contactFirst, String contactLast,
                                                        String address, String phone, String email) {
        return createLogin(registerBusiness(organisationName, registrationNumber,
                contactFirst, contactLast, address, phone, email));
    }

    // creates a login (for the contact person of an organisation) with a temporary password
    private RegistrationResult createLogin(Customer c) {
        String username = c.getFirstName().toLowerCase().replaceAll("[^a-z0-9]", "") + c.getId();
        String tempPassword = String.format("%06d", random.nextInt(1_000_000));
        loginController.createUser(username, tempPassword, "CUSTOMER", c.getId());
        return new RegistrationResult(c, username, tempPassword);
    }

    public Customer getCustomer(int customerId) {
        return customerDAO.findById(customerId);
    }

    // ---------- searching ----------

    public List<CustomerSummary> searchCustomers(String text, String accountFilter) {
        return searchCustomers(text, accountFilter, "All types");
    }

    // text matches the name, phone, ID or registration number
    // accountFilter: "All", "With accounts", "Without accounts"
    // typeFilter: "All types", "Individuals", "Organisations"
    public List<CustomerSummary> searchCustomers(String text, String accountFilter,
                                                 String typeFilter) {
        String q = text == null ? "" : text.trim().toLowerCase();
        List<CustomerSummary> result = new ArrayList<>();
        for (Customer c : customerDAO.findAll()) {
            String name = c.getDisplayName();
            boolean matches = q.isEmpty()
                    || name.toLowerCase().contains(q)
                    || (c.getPhone() != null && c.getPhone().contains(q))
                    || (c.getIdNumber() != null && c.getIdNumber().contains(q))
                    || (c.getRegistrationNumber() != null
                    && c.getRegistrationNumber().toLowerCase().contains(q));
            if (!matches) {
                continue;
            }
            if ("Individuals".equals(typeFilter) && c.isBusiness()) {
                continue;
            }
            if ("Organisations".equals(typeFilter) && !c.isBusiness()) {
                continue;
            }
            int count = accountDAO.findByCustomer(c).size();
            if ("With accounts".equals(accountFilter) && count == 0) {
                continue;
            }
            if ("Without accounts".equals(accountFilter) && count > 0) {
                continue;
            }
            result.add(new CustomerSummary(c.getId(), name,
                    c.isBusiness() ? "Organisation" : "Individual",
                    c.getPhone() == null ? "-" : c.getPhone(), c.getAddress(), count));
        }
        return result;
    }

    // teller action: removes the customer's transactions, accounts, login and then the customer
    public void deleteCustomer(int customerId) {
        Customer c = customerDAO.findById(customerId);
        if (c == null) {
            throw new IllegalArgumentException("Customer not found");
        }
        for (Account a : accountDAO.findByCustomer(c)) {
            transactionDAO.deleteByAccount(a.getAccountNumber());
            accountDAO.delete(a.getAccountNumber());
        }
        userDAO.deleteByCustomer(customerId);
        customerDAO.delete(customerId);
    }

    // ---------- opening accounts (numbers are generated, names are optional) ----------

    public Account openSavings(Customer owner, String name) {
        Account a = new SavingsAccount(newAccountNumber('1'), BRANCH, owner);
        a.setName(resolveName(owner, name, "Savings"));
        accountDAO.save(a);
        return a;
    }

    public Account openInvestment(Customer owner, String name, double initialDeposit) {
        Account a = new InvestmentAccount(newAccountNumber('2'), BRANCH, owner, initialDeposit);
        a.setName(resolveName(owner, name, "Investment"));
        accountDAO.save(a);
        transactionDAO.record(a.getAccountNumber(), "DEPOSIT", initialDeposit,
                a.getBalance(), "Opening deposit");
        return a;
    }

    public Account openCheque(Customer owner, String name, String employerName,
                              String employerAddress) {
        Account a = new ChequeAccount(newAccountNumber('3'), BRANCH, owner,
                employerName, employerAddress);
        a.setName(resolveName(owner, name, "Cheque"));
        accountDAO.save(a);
        return a;
    }

    // versions where the number is supplied (used by the tests)

    public Account openSavings(Customer owner, String accountNumber, String branch) {
        Account a = new SavingsAccount(accountNumber, branch, owner);
        accountDAO.save(a);
        return a;
    }

    public Account openInvestment(Customer owner, String accountNumber, String branch,
                                  double initialDeposit) {
        Account a = new InvestmentAccount(accountNumber, branch, owner, initialDeposit);
        accountDAO.save(a);
        return a;
    }

    public Account openCheque(Customer owner, String accountNumber, String branch,
                              String employerName, String employerAddress) {
        Account a = new ChequeAccount(accountNumber, branch, owner, employerName, employerAddress);
        accountDAO.save(a);
        return a;
    }

    // uses the name given, or builds one like "Savings 2"; names must be unique per customer
    private String resolveName(Customer owner, String requested, String base) {
        List<Account> existing = accountDAO.findByCustomer(owner);
        String name = requested == null ? "" : requested.trim();
        if (!name.isEmpty()) {
            if (name.length() > 30) {
                throw new IllegalArgumentException("Account name can be at most 30 characters");
            }
            if (nameTaken(existing, name)) {
                throw new IllegalArgumentException("This customer already has an account called '"
                        + name + "'. Choose a different name.");
            }
            return name;
        }
        String candidate = base;
        int n = 1;
        while (nameTaken(existing, candidate)) {
            n++;
            candidate = base + " " + n;
        }
        return candidate;
    }

    private boolean nameTaken(List<Account> existing, String name) {
        for (Account a : existing) {
            if (a.getDisplayName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    // first digit shows the type: 1 savings, 2 investment, 3 cheque
    private String newAccountNumber(char typeDigit) {
        String number;
        do {
            number = typeDigit + String.format("%09d", random.nextInt(1_000_000_000));
        } while (accountDAO.findByNumber(number) != null);
        return number;
    }

    // ---------- reading ----------

    public List<Account> getAccounts(Customer c) {
        Customer fresh = customerDAO.findById(c.getId());
        return accountDAO.findByCustomer(fresh);
    }

    public List<Customer> getAllCustomers() {
        return customerDAO.findAll();
    }

    public String getCustomerName(int customerId) {
        return customerDAO.findById(customerId).getDisplayName();
    }

    public List<String> getAccountNumbers(int customerId) {
        Customer c = customerDAO.findById(customerId);
        List<String> numbers = new ArrayList<>();
        for (Account a : accountDAO.findByCustomer(c)) {
            numbers.add(a.getAccountNumber());
        }
        return numbers;
    }
}