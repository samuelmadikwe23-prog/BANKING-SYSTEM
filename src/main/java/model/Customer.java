package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Customer {
    public static final String INDIVIDUAL = "INDIVIDUAL";
    public static final String BUSINESS = "BUSINESS";

    private int id;
    private String customerType = INDIVIDUAL;
    private String firstName;      // for an organisation: the contact person
    private String surname;        // for an organisation: the contact person
    private String organisationName;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;
    private String idNumber;
    private LocalDate dateOfBirth;
    private List<Account> accounts = new ArrayList<>();

    public Customer(String firstName, String surname, String address) {
        this.firstName = firstName;
        this.surname = surname;
        this.address = address;
    }

    public Customer(String firstName, String surname, String address,
                    String phone, String email, String idNumber, LocalDate dateOfBirth) {
        this(firstName, surname, address);
        this.phone = phone;
        this.email = email;
        this.idNumber = idNumber;
        this.dateOfBirth = dateOfBirth;
    }

    // a company or organisation, with a contact person
    public static Customer business(String organisationName, String registrationNumber,
                                    String contactFirstName, String contactSurname,
                                    String address, String phone, String email) {
        Customer c = new Customer(contactFirstName, contactSurname, address);
        c.phone = phone;
        c.email = email;
        c.setBusinessDetails(organisationName, registrationNumber);
        return c;
    }

    public void setBusinessDetails(String organisationName, String registrationNumber) {
        this.customerType = BUSINESS;
        this.organisationName = organisationName;
        this.registrationNumber = registrationNumber;
    }

    public void addAccount(Account account) {
        accounts.add(account);
    }

    public List<Account> getAccounts() {
        return accounts;
    }

    public boolean isBusiness() {
        return BUSINESS.equals(customerType);
    }

    public String getDisplayName() {
        return isBusiness() ? organisationName : firstName + " " + surname;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCustomerType() { return customerType; }
    public String getFirstName() { return firstName; }
    public String getSurname() { return surname; }
    public String getOrganisationName() { return organisationName; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getIdNumber() { return idNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
}