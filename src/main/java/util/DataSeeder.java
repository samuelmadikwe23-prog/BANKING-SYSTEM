package util;

import controller.AccountController;
import controller.CustomerController;
import controller.LoginController;
import dao.UserDAO;
import model.Account;
import model.Customer;

import java.time.LocalDate;

public class DataSeeder {

    public static void seedIfNeeded() {
        LoginController lc = new LoginController();
        lc.createUser("teller2", "pass123", "TELLER", null);

        // if teller1 exists, the sample data is already in place
        if (new UserDAO().findByUsername("teller1") != null) {
            return;
        }

        CustomerController cc = new CustomerController();
        AccountController ac = new AccountController();

        lc.createUser("teller1", "pass123", "TELLER", null);

        // ----- 8 individuals -----
        String[][] people = {
                {"Thabo", "Mokoena", "Plot 123, Gaborone"},
                {"Neo", "Kgosi", "Plot 9, Francistown"},
                {"Ann", "Moyo", "Plot 4, Maun"},
                {"Lesego", "Phiri", "Plot 7, Gaborone"},
                {"Kabo", "Seretse", "Block 8, Gaborone"},
                {"Mpho", "Dube", "Plot 21, Palapye"},
                {"Tshepo", "Molefe", "Plot 15, Serowe"},
                {"Boitumelo", "Ntsima", "Plot 3, Lobatse"}
        };

        for (int i = 0; i < people.length; i++) {
            String first = people[i][0];
            String last = people[i][1];
            String phone = String.format("7123%04d", i + 1);
            String email = first.toLowerCase() + "." + last.toLowerCase() + "@example.com";
            String idNumber = "10000000" + i;
            LocalDate dob = LocalDate.of(1985 + i, 3 + (i % 9), 10 + i);

            Customer c = cc.register(first, last, people[i][2], phone, email, idNumber, dob);

            Account savings = cc.openSavings(c, "Main Savings");
            ac.deposit(savings.getAccountNumber(), 1000 + i * 250);

            if (i == 0) {
                Account holiday = cc.openSavings(c, "Holiday Fund");
                ac.deposit(holiday.getAccountNumber(), 400);
            }

            if (i % 2 == 0) {
                cc.openInvestment(c, "Growth Fund", 500 + i * 100);
            }

            if (i % 3 == 0) {
                Account cheque = cc.openCheque(c, "Salary", "Acme Ltd", "Plot 5, Gaborone");
                ac.deposit(cheque.getAccountNumber(), 5000 + i * 300);
                ac.withdraw(cheque.getAccountNumber(), 750);
            }

            lc.createUser(first.toLowerCase(), "pass123", "CUSTOMER", c.getId());
        }

        // ----- 2 organisations (name, registration number, contact first, contact last, address) -----
        String[][] organisations = {
                {"Auris Intelligence (Pty) Ltd", "BW0001234567", "Kagiso", "Mmusi", "Block 5, Selebi-Phikwe"},
                {"Chauffeur (Pty) Ltd", "BW0007654321", "Onkabetse", "Sebina", "Plot 12, Kasane"}
        };

        for (int j = 0; j < organisations.length; j++) {
            String[] o = organisations[j];
            String phone = String.format("7124%04d", j + 1);
            String email = "accounts" + (j + 1) + "@example.com";

            Customer c = cc.registerBusiness(o[0], o[1], o[2], o[3], o[4], phone, email);

            Account savings = cc.openSavings(c, "Operating Savings");
            ac.deposit(savings.getAccountNumber(), 20000 + j * 5000);
            cc.openInvestment(c, "Reserve Fund", 10000 + j * 2500);

            lc.createUser(o[2].toLowerCase(), "pass123", "CUSTOMER", c.getId());
        }
    }
}