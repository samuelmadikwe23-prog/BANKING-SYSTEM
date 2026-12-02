package view;

import controller.AccountController;
import controller.CustomerController;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import model.Transaction;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public class CustomerView {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final int customerId;
    private final CustomerController customers = new CustomerController();
    private final AccountController accounts = new AccountController();
    private final Map<String, String> labels = new HashMap<>();
    private boolean loading = false;

    private final StringConverter<String> labelConverter = new StringConverter<String>() {
        @Override
        public String toString(String number) {
            return number == null ? "" : labels.getOrDefault(number, number);
        }

        @Override
        public String fromString(String s) {
            return null;
        }
    };

    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final ComboBox<String> accountBox = new ComboBox<>();

    // overview
    private final Label balanceLabel = new Label("-");
    private final Label nameLabel = new Label();
    private final Label typeLabel = new Label();
    private final Label numberLabel = new Label();

    // deposit
    private final TextField depositField = new TextField();
    private final Label depositMsg = new Label();
    private final Button depositBtn = new Button("Deposit");

    // withdraw
    private final TextField withdrawField = new TextField();
    private final Label withdrawNote = new Label();
    private final Label withdrawMsg = new Label();
    private final Button withdrawBtn = new Button("Withdraw");

    // transfer
    private final ToggleButton ownMode = new ToggleButton("My accounts");
    private final ToggleButton otherMode = new ToggleButton("Someone else");
    private final ComboBox<String> ownDestBox = new ComboBox<>();
    private final TextField otherField = new TextField();
    private final VBox ownBox = new VBox(6);
    private final VBox otherBox = new VBox(6);
    private final TextField transferField = new TextField();
    private final Label transferNote = new Label();
    private final Label transferMsg = new Label();
    private final Button transferBtn = new Button("Send money");

    // history
    private final TableView<Transaction> table = new TableView<>();

    // manage (close account)
    private final Label manageInfo = new Label();
    private final ComboBox<String> closeDestBox = new ComboBox<>();
    private final Label manageMsg = new Label();
    private final Button closeBtn = new Button("Close this account");

    private final VBox overviewPane;
    private final VBox depositPane;
    private final VBox withdrawPane;
    private final VBox transferPane;
    private final VBox historyPane;
    private final VBox managePane;

    public CustomerView(int customerId, Runnable onLogout) {
        this.customerId = customerId;
        root.getStyleClass().add("gradient-bg");

        // ----- header -----
        Label logo = new Label("SP");
        logo.getStyleClass().add("logo-chip");
        Label brand = new Label("SwiftPass");
        brand.getStyleClass().add("brand-small");
        Label who = new Label(customers.getCustomerName(customerId));
        who.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button theme = Theme.toggleButton(root);
        Button logout = new Button("Log out");
        logout.getStyleClass().add("secondary");
        logout.setOnAction(e -> onLogout.run());
        HBox header = new HBox(12, logo, brand, spacer, who, theme, logout);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);

        // ----- account picker -----
        accountBox.setConverter(labelConverter);
        accountBox.setMaxWidth(Double.MAX_VALUE);
        accountBox.setOnAction(e -> {
            if (!loading) {
                clearMessages();
                refresh();
            }
        });

        // ----- overview -----
        nameLabel.getStyleClass().add("section-title");
        typeLabel.getStyleClass().add("muted");
        numberLabel.getStyleClass().add("muted");
        balanceLabel.getStyleClass().add("balance");
        Label balCaption = new Label("Current balance");
        balCaption.getStyleClass().add("muted");
        overviewPane = card(balCaption, balanceLabel, nameLabel, typeLabel, numberLabel);

        // ----- deposit -----
        depositField.setPromptText("0.00");
        depositBtn.setOnAction(e -> deposit());
        depositPane = card(sectionTitle("Deposit money"), fieldLabel("AMOUNT (BWP)"),
                depositField, depositBtn, depositMsg);

        // ----- withdraw -----
        withdrawField.setPromptText("0.00");
        withdrawNote.getStyleClass().add("muted");
        withdrawNote.setWrapText(true);
        withdrawBtn.setOnAction(e -> withdraw());
        withdrawPane = card(sectionTitle("Withdraw money"), fieldLabel("AMOUNT (BWP)"),
                withdrawField, withdrawNote, withdrawBtn, withdrawMsg);

        // ----- transfer -----
        ownMode.getStyleClass().add("nav-button");
        otherMode.getStyleClass().add("nav-button");
        ToggleGroup modeGroup = new ToggleGroup();
        ownMode.setToggleGroup(modeGroup);
        otherMode.setToggleGroup(modeGroup);
        ownMode.setSelected(true);
        modeGroup.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            } else {
                updateTransferMode();
            }
        });

        ownDestBox.setConverter(labelConverter);
        ownDestBox.setPromptText("Choose the account to send to");
        ownDestBox.setMaxWidth(Double.MAX_VALUE);
        ownBox.getChildren().addAll(fieldLabel("SEND TO"), ownDestBox);

        otherField.setPromptText("Recipient's account number");
        otherBox.getChildren().addAll(fieldLabel("RECIPIENT ACCOUNT NUMBER"), otherField);

        transferField.setPromptText("0.00");
        transferNote.getStyleClass().add("muted");
        transferNote.setWrapText(true);
        transferBtn.setOnAction(e -> transfer());
        updateTransferMode();
        transferPane = card(sectionTitle("Transfer money"),
                new HBox(8, ownMode, otherMode), ownBox, otherBox,
                fieldLabel("AMOUNT (BWP)"), transferField, transferNote,
                transferBtn, transferMsg);

        // ----- history -----
        table.getColumns().add(column("Date", t -> STAMP.format(t.createdAt())));
        table.getColumns().add(column("Type", Transaction::type));
        table.getColumns().add(column("Amount", t -> money(t.amount())));
        table.getColumns().add(column("Balance after", t -> money(t.balanceAfter())));
        table.getColumns().add(column("Details",
                t -> t.description() == null ? "" : t.description()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No transactions yet."));
        VBox.setVgrow(table, Priority.ALWAYS);
        historyPane = card(sectionTitle("Transaction history"), table);
        VBox.setVgrow(historyPane, Priority.ALWAYS);

        // ----- manage -----
        manageInfo.setWrapText(true);
        manageInfo.getStyleClass().add("muted");
        closeDestBox.setConverter(labelConverter);
        closeDestBox.setPromptText("Choose an account to receive the balance");
        closeDestBox.setMaxWidth(Double.MAX_VALUE);
        closeBtn.getStyleClass().add("danger");
        closeBtn.setOnAction(e -> closeAccount());
        managePane = card(sectionTitle("Close this account"), manageInfo,
                fieldLabel("MOVE THE REMAINING BALANCE TO"), closeDestBox, closeBtn, manageMsg);

        // ----- tabs -----
        ToggleGroup group = new ToggleGroup();
        ToggleButton overviewTab = nav("Overview", group, overviewPane);
        ToggleButton depositTab = nav("Deposit", group, depositPane);
        ToggleButton withdrawTab = nav("Withdraw", group, withdrawPane);
        ToggleButton transferTab = nav("Transfer", group, transferPane);
        ToggleButton historyTab = nav("History", group, historyPane);
        ToggleButton manageTab = nav("Manage", group, managePane);
        overviewTab.setSelected(true);
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });
        HBox navBar = new HBox(8, overviewTab, depositTab, withdrawTab, transferTab,
                historyTab, manageTab);

        VBox.setVgrow(content, Priority.ALWAYS);
        VBox body = new VBox(16, fieldLabel("ACCOUNT"), accountBox, navBar, content);
        body.setPadding(new Insets(20, 24, 24, 24));

        root.setTop(header);
        root.setCenter(body);

        showPane(overviewPane);
        loadAccounts(null);
    }

    // ----- loading -----

    private void loadAccounts(String keep) {
        loading = true;
        labels.clear();
        List<String> numbers = customers.getAccountNumbers(customerId);
        for (String n : numbers) {
            labels.put(n, accounts.getAccountLabel(n));
        }
        accountBox.getItems().setAll(numbers);
        accountBox.setPromptText(numbers.isEmpty()
                ? "You have no accounts yet - please visit a teller" : "Choose an account");
        if (keep != null && numbers.contains(keep)) {
            accountBox.setValue(keep);
        } else if (!numbers.isEmpty()) {
            accountBox.setValue(numbers.get(0));
        } else {
            accountBox.setValue(null);
        }
        loading = false;
        refresh();
    }

    private void refresh() {
        String acct = accountBox.getValue();
        boolean has = acct != null;
        depositBtn.setDisable(!has);
        depositField.setDisable(!has);

        if (!has) {
            balanceLabel.setText("-");
            nameLabel.setText("");
            typeLabel.setText("");
            numberLabel.setText("");
            withdrawBtn.setDisable(true);
            withdrawField.setDisable(true);
            withdrawNote.setText("");
            transferBtn.setDisable(true);
            transferField.setDisable(true);
            transferNote.setText("");
            ownDestBox.getItems().clear();
            closeDestBox.getItems().clear();
            closeBtn.setDisable(true);
            manageInfo.setText("You have no accounts.");
            table.setItems(FXCollections.observableArrayList());
            return;
        }

        double balance = accounts.getBalance(acct);
        balanceLabel.setText(money(balance));
        nameLabel.setText(accounts.getAccountName(acct));
        typeLabel.setText(accounts.getAccountType(acct) + " account");
        numberLabel.setText("Account number " + acct);

        boolean can = accounts.canWithdraw(acct);
        withdrawBtn.setDisable(!can);
        withdrawField.setDisable(!can);
        withdrawNote.setText(can ? "" : "Savings accounts do not allow withdrawals.");
        transferBtn.setDisable(!can);
        transferField.setDisable(!can);
        transferNote.setText(can ? ""
                : "Savings accounts can receive money but cannot send it.");

        List<String> others = new ArrayList<>(accountBox.getItems());
        others.remove(acct);
        ownDestBox.getItems().setAll(others);
        ownDestBox.setValue(null);
        closeDestBox.getItems().setAll(others);
        closeDestBox.setValue(null);

        boolean mustMove = balance > 0.004;
        closeBtn.setDisable(mustMove && others.isEmpty());
        if (!mustMove) {
            manageInfo.setText("This account has no balance, so it can be closed straight away.");
        } else if (others.isEmpty()) {
            manageInfo.setText("This account holds " + money(balance) + ". Open another account "
                    + "with a teller first, so the balance has somewhere to go.");
        } else {
            manageInfo.setText("This account holds " + money(balance)
                    + ". Choose an account to receive it. Closing cannot be undone.");
        }

        List<Transaction> list = new ArrayList<>(accounts.getHistory(acct));
        Collections.reverse(list);
        table.setItems(FXCollections.observableArrayList(list));
    }

    // ----- actions -----

    private void deposit() {
        String acct = accountBox.getValue();
        try {
            double amount = parseAmount(depositField.getText());
            accounts.deposit(acct, amount);
            depositField.clear();
            setMessage(depositMsg, "Deposited " + money(amount) + ". New balance: "
                    + money(accounts.getBalance(acct)), true);
            refresh();
        } catch (NumberFormatException ex) {
            setMessage(depositMsg, "Enter a valid amount, for example 250 or 250.50", false);
        } catch (IllegalArgumentException | UnsupportedOperationException ex) {
            setMessage(depositMsg, ex.getMessage(), false);
        }
    }

    private void withdraw() {
        String acct = accountBox.getValue();
        try {
            double amount = parseAmount(withdrawField.getText());
            accounts.withdraw(acct, amount);
            withdrawField.clear();
            setMessage(withdrawMsg, "Withdrew " + money(amount) + ". New balance: "
                    + money(accounts.getBalance(acct)), true);
            refresh();
        } catch (NumberFormatException ex) {
            setMessage(withdrawMsg, "Enter a valid amount, for example 250 or 250.50", false);
        } catch (IllegalArgumentException | UnsupportedOperationException ex) {
            setMessage(withdrawMsg, ex.getMessage(), false);
        }
    }

    private void transfer() {
        String from = accountBox.getValue();
        try {
            double amount = parseAmount(transferField.getText());
            String to;
            String who;
            if (ownMode.isSelected()) {
                to = ownDestBox.getValue();
                if (to == null) {
                    throw new IllegalArgumentException("Choose the account to send to");
                }
                who = labels.get(to);
            } else {
                to = otherField.getText().trim();
                who = accounts.lookupRecipient(to);
            }
            if (!confirm("Confirm transfer", "Send " + money(amount) + " to " + who + "?")) {
                return;
            }
            accounts.transfer(customerId, from, to, amount);
            transferField.clear();
            otherField.clear();
            loadAccounts(from);
            setMessage(transferMsg, "Sent " + money(amount) + " to " + who + ".", true);
        } catch (NumberFormatException ex) {
            setMessage(transferMsg, "Enter a valid amount, for example 250 or 250.50", false);
        } catch (IllegalArgumentException | UnsupportedOperationException ex) {
            setMessage(transferMsg, ex.getMessage(), false);
        } catch (RuntimeException ex) {
            setMessage(transferMsg, ex.getMessage(), false);
        }
    }

    private void closeAccount() {
        String acct = accountBox.getValue();
        if (acct == null) {
            return;
        }
        try {
            double balance = accounts.getBalance(acct);
            String dest = closeDestBox.getValue();
            if (balance > 0.004 && dest == null) {
                setMessage(manageMsg, "Choose an account to receive the remaining balance.", false);
                return;
            }
            String text = balance > 0.004
                    ? "The remaining " + money(balance) + " will be moved to " + labels.get(dest)
                    + ". This cannot be undone."
                    : "This cannot be undone.";
            if (!confirm("Close " + labels.get(acct) + "?", text)) {
                return;
            }
            String closedName = labels.get(acct);
            accounts.closeAccount(customerId, acct, dest);
            loadAccounts(dest);
            setMessage(manageMsg, closedName + " was closed.", true);
        } catch (IllegalArgumentException ex) {
            setMessage(manageMsg, ex.getMessage(), false);
        } catch (RuntimeException ex) {
            setMessage(manageMsg, ex.getMessage(), false);
        }
    }

    // ----- helpers -----

    private void updateTransferMode() {
        boolean own = ownMode.isSelected();
        setShown(ownBox, own);
        setShown(otherBox, !own);
    }

    private void showPane(VBox pane) {
        clearMessages();
        content.getChildren().setAll(pane);
    }

    private void clearMessages() {
        depositMsg.setText("");
        withdrawMsg.setText("");
        transferMsg.setText("");
        manageMsg.setText("");
    }

    private ToggleButton nav(String text, ToggleGroup group, VBox pane) {
        ToggleButton b = new ToggleButton(text);
        b.getStyleClass().add("nav-button");
        b.setToggleGroup(group);
        b.setOnAction(e -> showPane(pane));
        return b;
    }

    private TableColumn<Transaction, String> column(String title,
                                                    Function<Transaction, String> f) {
        TableColumn<Transaction, String> col = new TableColumn<>(title);
        col.setCellValueFactory(d -> new SimpleStringProperty(f.apply(d.getValue())));
        return col;
    }

    private VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(24));
        return box;
    }

    private Label sectionTitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private void setShown(Node n, boolean shown) {
        n.setVisible(shown);
        n.setManaged(shown);
    }

    private void setMessage(Label label, String text, boolean success) {
        label.getStyleClass().setAll("label", success ? "success-text" : "error-text");
        label.setWrapText(true);
        label.setText(text);
    }

    private boolean confirm(String title, String text) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle(title);
        a.setHeaderText(title);
        return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private double parseAmount(String text) {
        return Double.parseDouble(text.trim().replace(',', '.'));
    }

    private String money(double v) {
        return String.format(Locale.US, "BWP %,.2f", v);
    }

    public Parent getRoot() {
        return root;
    }
}