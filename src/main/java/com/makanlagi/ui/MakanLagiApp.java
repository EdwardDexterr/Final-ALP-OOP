package com.makanlagi.ui;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.makanlagi.model.BakeryItem;
import com.makanlagi.model.CookedMeal;
import com.makanlagi.model.Donation;
import com.makanlagi.model.DonationBoard;
import com.makanlagi.model.DonationBundle;
import com.makanlagi.model.FoodItem;
import com.makanlagi.model.FoodProvider;
import com.makanlagi.model.FreshProduce;
import com.makanlagi.model.PickupRequest;
import com.makanlagi.model.Recipient;
import com.makanlagi.model.Volunteer;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MakanLagiApp extends Application {

    private static DonationBoard board = new DonationBoard();

    public static void setBoard(DonationBoard sharedBoard) {
    board = (sharedBoard != null) ? sharedBoard : new DonationBoard();
}

    private final ObservableList<FoodProvider> providerItems = FXCollections.observableArrayList();
    private final ObservableList<Recipient> recipientItems = FXCollections.observableArrayList();
    private final ObservableList<Volunteer> volunteerItems = FXCollections.observableArrayList();
    private final ObservableList<Donation> donationItems = FXCollections.observableArrayList();
    private final ObservableList<PickupRequest> requestItems = FXCollections.observableArrayList();
    private final ObservableList<PickupRequest> historyItems = FXCollections.observableArrayList();

    private Label statusLabel = new Label("Ready");
    private Label rescuedLabel = new Label("Total Portions Rescued: 0");
    private Label latestPickupLabel = new Label("Latest Completed: None");

    @Override
    public void start(Stage stage) {
        TabPane tabs = new TabPane(
                buildUsersTab(),
                buildDonationsTab(),
                buildPickupsTab(),
                buildHistoryTab()
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        HBox summaryBar = new HBox(20, rescuedLabel, latestPickupLabel, statusLabel);
        summaryBar.setPadding(new Insets(8, 12, 8, 12));

        BorderPane root = new BorderPane();
        root.setCenter(tabs);
        root.setBottom(summaryBar);

        refreshAll();

        stage.setTitle("MakanLagi — Donation Board");
        stage.setScene(new Scene(root, 960, 620));
        stage.show();
    }

    // 2. Users & Volunteers Tab
    private Tab buildUsersTab() {
        TextField idField = new TextField();
        idField.setPromptText("ID (e.g. P-1, R-1, V-1)");
        TextField nameField = new TextField();
        nameField.setPromptText("Name");
        TextField contactField = new TextField();
        contactField.setPromptText("Contact");
        TextField extra1Field = new TextField();
        extra1Field.setPromptText("Type / Org (Provider/Recipient)");
        TextField extra2Field = new TextField();
        extra2Field.setPromptText("Address (Provider/Recipient)");

        Button addProviderBtn = new Button("Register Provider");
        Button addRecipientBtn = new Button("Register Recipient");
        Button addVolunteerBtn = new Button("Register Volunteer");

        addProviderBtn.setOnAction(e -> runSafe(() -> {
            board.registerProvider(new FoodProvider(
                    idField.getText(), nameField.getText(), contactField.getText(),
                    extra1Field.getText(), extra2Field.getText()));
            clearFields(idField, nameField, contactField, extra1Field, extra2Field);
            refreshAll();
        }));

        addRecipientBtn.setOnAction(e -> runSafe(() -> {
            board.registerRecipient(new Recipient(
                    idField.getText(), nameField.getText(), contactField.getText(),
                    extra1Field.getText(), extra2Field.getText()));
            clearFields(idField, nameField, contactField, extra1Field, extra2Field);
            refreshAll();
        }));

        addVolunteerBtn.setOnAction(e -> runSafe(() -> {
            board.registerVolunteer(new Volunteer(
                    idField.getText(), nameField.getText(), contactField.getText()));
            clearFields(idField, nameField, contactField, extra1Field, extra2Field);
            refreshAll();
        }));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label("ID:"), idField, new Label("Name:"), nameField, new Label("Contact:"), contactField);
        form.addRow(1, new Label("Type/Org:"), extra1Field, new Label("Address:"), extra2Field);

        HBox actions = new HBox(8, addProviderBtn, addRecipientBtn, addVolunteerBtn);
        actions.setPadding(new Insets(0, 10, 10, 10));

        ListView<FoodProvider> providersView = new ListView<>(providerItems);
        ListView<Recipient> recipientsView = new ListView<>(recipientItems);
        ListView<Volunteer> volunteersView = new ListView<>(volunteerItems);

        HBox lists = new HBox(10,
                new VBox(4, new Label("Providers"), providersView),
                new VBox(4, new Label("Recipients"), recipientsView),
                new VBox(4, new Label("Volunteers (shows availability)"), volunteersView)
        );
        lists.setPadding(new Insets(10));

        VBox content = new VBox(8, form, actions, lists);
        return new Tab("Users & Volunteers", content);
    }

    // 3. Donations Tab
    private Tab buildDonationsTab() {
        ComboBox<FoodProvider> providerBox = new ComboBox<>(providerItems);
        providerBox.setPromptText("Select Provider");

        TextField titleField = new TextField();
        titleField.setPromptText("Donation Title");
        TextField notesField = new TextField();
        notesField.setPromptText("Pickup Notes");

        ComboBox<String> foodTypeBox = new ComboBox<>(FXCollections.observableArrayList(
                "BakeryItem", "CookedMeal", "FreshProduce"
        ));
        foodTypeBox.getSelectionModel().selectFirst();

        TextField itemIdField = new TextField("I-1");
        TextField itemNameField = new TextField();
        itemNameField.setPromptText("Item Name");
        TextField portionsField = new TextField("10");
        CheckBox flagBox = new CheckBox("Cream / Refrigerated / Cut");

        Button postBtn = new Button("Post Donation");
        Button urgencyBtn = new Button("Sort by Urgency");
        Button expireBtn = new Button("Expire Overdue");
        Button allBtn = new Button("Show All");
        TextField thresholdField = new TextField("4.0");
        thresholdField.setPrefWidth(60);
        Button nearUnsafeBtn = new Button("Near Unsafe (hrs)");

        ListView<Donation> donationsView = new ListView<>(donationItems);

        postBtn.setOnAction(e -> runSafe(() -> {
            FoodProvider provider = providerBox.getValue();
            if (provider == null) {
                throw new IllegalArgumentException("Please select a provider first.");
            }
            String donationId = board.nextDonationId();
            Donation donation = new Donation(donationId, titleField.getText(), provider, notesField.getText());

            int portions = Integer.parseInt(portionsField.getText().trim());
            boolean flag = flagBox.isSelected();
            LocalDateTime now = LocalDateTime.now();

            FoodItem item;
            switch (foodTypeBox.getValue()) {
                case "CookedMeal":
                    item = new CookedMeal(itemIdField.getText(), itemNameField.getText(), portions, now, flag);
                    break;
                case "FreshProduce":
                    item = new FreshProduce(itemIdField.getText(), itemNameField.getText(), portions, now, flag);
                    break;
                default:
                    item = new BakeryItem(itemIdField.getText(), itemNameField.getText(), portions, now, flag);
                    break;
            }

            // Optional bundle example if you want grouped items later
            DonationBundle bundle = new DonationBundle("B-" + donationId, "Starter Bundle");
            bundle.addItem(item);
            donation.addBundle(bundle);

            board.postDonation(donation);
            clearFields(titleField, notesField, itemNameField);
            refreshAll();
        }));

        urgencyBtn.setOnAction(e -> runSafe(() -> {
            List<Donation> sorted = board.getDonationsSortedByUrgency();
            donationItems.setAll(sorted);
            statusLabel.setText("Sorted active donations by urgency.");
        }));

        expireBtn.setOnAction(e -> runSafe(() -> {
            int count = board.expireOverdueDonations();
            refreshAll();
            statusLabel.setText("Expired " + count + " overdue donation(s).");
        }));

        allBtn.setOnAction(e -> runSafe(this::refreshAll));

        nearUnsafeBtn.setOnAction(e -> runSafe(() -> {
            double hrs = Double.parseDouble(thresholdField.getText().trim());
            donationItems.setAll(board.getDonationsNearUnsafe(hrs));
            statusLabel.setText("Showing donations <= " + hrs + "h until unsafe.");
        }));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label("Provider:"), providerBox, new Label("Title:"), titleField, new Label("Notes:"), notesField);
        form.addRow(1, new Label("Type:"), foodTypeBox, new Label("Item ID:"), itemIdField, new Label("Item:"), itemNameField);
        form.addRow(2, new Label("Portions:"), portionsField, flagBox, postBtn);

        HBox toolbar = new HBox(8, allBtn, urgencyBtn, expireBtn, thresholdField, nearUnsafeBtn);
        toolbar.setPadding(new Insets(0, 10, 8, 10));

        VBox content = new VBox(8, form, toolbar, donationsView);
        content.setPadding(new Insets(6));
        return new Tab("Donations", content);
    }

    // 4. Pickup Queue Tab
    private Tab buildPickupsTab() {
        ComboBox<Donation> donationBox = new ComboBox<>(donationItems);
        donationBox.setPromptText("Select Donation");
        ComboBox<Recipient> recipientBox = new ComboBox<>(recipientItems);
        recipientBox.setPromptText("Select Recipient");
        ComboBox<Volunteer> volunteerBox = new ComboBox<>(volunteerItems);
        volunteerBox.setPromptText("Select Volunteer");
        TextField requestIdField = new TextField();
        requestIdField.setPromptText("Request ID (optional, auto if blank)");

        Button submitBtn = new Button("Submit Request");
        Button peekBtn = new Button("Peek Next");
        Button cancelBtn = new Button("Cancel Selected");
        Button assignBtn = new Button("Assign Next Volunteer");
        Button completeBtn = new Button("Mark Picked Up");
        Button undoBtn = new Button("Undo Latest Pickup");

        ListView<PickupRequest> requestsView = new ListView<>(requestItems);

        submitBtn.setOnAction(e -> runSafe(() -> {
            Donation d = donationBox.getValue();
            Recipient r = recipientBox.getValue();
            if (d == null || r == null) {
                throw new IllegalArgumentException("Select both a donation and a recipient.");
            }
            String reqId = requestIdField.getText().isBlank() ? board.nextRequestId() : requestIdField.getText().trim();
            board.submitPickupRequest(reqId, d.getDonationId(), r.getUserId());
            requestIdField.clear();
            refreshAll();
        }));

        peekBtn.setOnAction(e -> runSafe(() -> {
            Optional<PickupRequest> next = board.peekNextRequest();
            statusLabel.setText(next.map(req -> "Next in queue: " + req).orElse("Queue is empty."));
        }));

        cancelBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest selected = requestsView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Select a request to cancel.");
            }
            board.cancelRequest(selected.getRequestId());
            refreshAll();
        }));

        assignBtn.setOnAction(e -> runSafe(() -> {
            Volunteer v = volunteerBox.getValue();
            if (v == null) {
                throw new IllegalArgumentException("Select a volunteer.");
            }
            PickupRequest assigned = board.assignNextRequest(v.getUserId());
            refreshAll();
            statusLabel.setText("Assigned: " + assigned);
        }));

        completeBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest selected = requestsView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Select a request to mark picked up.");
            }
            board.markRequestPickedUp(selected.getRequestId());
            refreshAll();
        }));

        undoBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest undone = board.undoLatestPickup();
            refreshAll();
            statusLabel.setText("Undid pickup (history pop only): " + undone);
        }));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label("Donation:"), donationBox, new Label("Recipient:"), recipientBox, new Label("Req ID:"), requestIdField);
        form.addRow(1, new Label("Volunteer:"), volunteerBox, submitBtn, peekBtn);

        HBox actions = new HBox(8, cancelBtn, assignBtn, completeBtn, undoBtn);
        actions.setPadding(new Insets(0, 10, 8, 10));

        VBox content = new VBox(8, form, actions, requestsView);
        content.setPadding(new Insets(6));
        return new Tab("Pickups & Queue", content);
    }

    // 5. History Tab
    private Tab buildHistoryTab() {
        ListView<PickupRequest> historyView = new ListView<>(historyItems);
        TextArea detailArea = new TextArea();
        detailArea.setEditable(false);
        detailArea.setPrefRowCount(4);

        historyView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                detailArea.setText(newVal.toString() + " | Status: " + newVal.getStatus().getLabel());
            }
        });

        Button refreshBtn = new Button("Refresh History");
        refreshBtn.setOnAction(e -> runSafe(this::refreshAll));

        VBox content = new VBox(8, refreshBtn, historyView, detailArea);
        content.setPadding(new Insets(10));
        return new Tab("History", content);
    }

    private void refreshAll() {
        providerItems.setAll(board.getProviders());
        recipientItems.setAll(board.getRecipients());
        volunteerItems.setAll(board.getVolunteers());
        donationItems.setAll(board.getAllDonations());
        requestItems.setAll(board.getAllRequests());
        historyItems.setAll(board.getPickupHistory());

        rescuedLabel.setText("Total Portions Rescued: " + board.getTotalPortionsRescued());
        latestPickupLabel.setText("Latest Completed: " + board.getLatestCompletedPickup()
                .map(PickupRequest::toString)
                .orElse("None"));
    }

    private void runSafe(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            statusLabel.setText("Error: " + ex.getMessage());
            Alert alert = new Alert(Alert.AlertType.WARNING, ex.getMessage());
            alert.setHeaderText("Action rejected");
            alert.showAndWait();
        }
    }

    private void clearFields(TextField... fields) {
        for (TextField f : fields) {
            f.clear();
        }
    }
}