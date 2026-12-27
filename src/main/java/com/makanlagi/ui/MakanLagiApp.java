package com.makanlagi.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.FXCollections;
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
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import com.makanlagi.model.BakeryItem;
import com.makanlagi.model.CookedMeal;
import com.makanlagi.model.Donation;
import com.makanlagi.model.DonationBoard;
import com.makanlagi.model.FoodItem;
import com.makanlagi.model.FoodProvider;
import com.makanlagi.model.FreshProduce;
import com.makanlagi.model.PickupRequest;
import com.makanlagi.model.Recipient;
import com.makanlagi.model.Volunteer;

import java.time.LocalDateTime;

public class MakanLagiApp extends Application {
    private static DonationBoard sharedBoard;
    private DonationBoard board;
    private int itemCounter = 10;

    private final ListView<String> urgencyListView = new ListView<>();
    private final ListView<String> queueListView = new ListView<>();
    private final ListView<String> historyListView = new ListView<>();
    private final Label reportLabel = new Label();

    public static void setBoard(DonationBoard board) {
        sharedBoard = board;
    }

    @Override
    public void start(Stage stage) {
        this.board = sharedBoard != null ? sharedBoard : new DonationBoard();

        TabPane tabs = new TabPane();
        tabs.getTabs().add(buildDonationsTab());
        tabs.getTabs().add(buildQueueTab());
        tabs.getTabs().add(buildReportTab());

        BorderPane root = new BorderPane();
        Label header = new Label("MakanLagi — Surplus Food Rescue");
        header.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        HBox topBar = new HBox(header);
        topBar.setPadding(new Insets(14, 20, 14, 20));
        topBar.setStyle("-fx-background-color: #00aa13;");

        root.setTop(topBar);
        root.setCenter(tabs);

        refreshAll();

        Timeline autoRefresh = new Timeline(new KeyFrame(Duration.seconds(30), e -> {
            board.expireOverdueDonations();
            refreshAll();
        }));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play();

        Scene scene = new Scene(root, 960, 620);
        stage.setTitle("MakanLagi — Surplus Food Rescue");
        stage.setScene(scene);
        stage.show();
    }

    private Tab buildDonationsTab() {
        Tab tab = new Tab("Donations & Post");
        tab.setClosable(false);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(12));

        ComboBox<FoodProvider> providerBox = new ComboBox<>(FXCollections.observableArrayList(board.getProviders()));
        if (!board.getProviders().isEmpty()) {
            providerBox.getSelectionModel().selectFirst();
        }
        TextField titleField = new TextField();
        titleField.setPromptText("e.g. Lunch Surplus");
        TextField notesField = new TextField();
        notesField.setPromptText("Optional pickup notes");

        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("CookedMeal", "BakeryItem", "FreshProduce"));
        typeBox.setValue("CookedMeal");
        TextField itemNameField = new TextField();
        itemNameField.setPromptText("e.g. Ayam Geprek");
        TextField portionsField = new TextField();
        portionsField.setPromptText("e.g. 8");
        CheckBox specialFlag = new CheckBox("Refrigerated / Cream / Cut");

        Button postBtn = new Button("Post Donation");
        postBtn.setStyle("-fx-background-color: #00aa13; -fx-text-fill: white; -fx-font-weight: bold;");

        form.addRow(0, new Label("Provider:"), providerBox);
        form.addRow(1, new Label("Donation Title:"), titleField);
        form.addRow(2, new Label("Pickup Notes:"), notesField);
        form.addRow(3, new Label("Food Type:"), typeBox);
        form.addRow(4, new Label("Item Name:"), itemNameField);
        form.addRow(5, new Label("Portions:"), portionsField);
        form.addRow(6, new Label("Condition:"), specialFlag);
        form.add(postBtn, 1, 7);

        postBtn.setOnAction(e -> {
            try {
                FoodProvider provider = providerBox.getValue();
                int portions = Integer.parseInt(portionsField.getText().trim());
                String itemId = "F-" + (++itemCounter);
                LocalDateTime now = LocalDateTime.now();
                FoodItem item;
                String type = typeBox.getValue();
                if ("BakeryItem".equals(type)) {
                    item = new BakeryItem(itemId, itemNameField.getText(), portions, now, specialFlag.isSelected());
                } else if ("FreshProduce".equals(type)) {
                    item = new FreshProduce(itemId, itemNameField.getText(), portions, now, specialFlag.isSelected());
                } else {
                    item = new CookedMeal(itemId, itemNameField.getText(), portions, now, specialFlag.isSelected());
                }
                Donation donation = new Donation(board.nextDonationId(), titleField.getText(), provider, notesField.getText());
                donation.addFoodItem(item);
                board.postDonation(donation);

                showInfo("Thank You!", "Thank you for donating! Your surplus food helps fight hunger and reduce waste.");
                titleField.clear();
                notesField.clear();
                itemNameField.clear();
                portionsField.clear();
                specialFlag.setSelected(false);
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Portions must be a valid whole number.");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showError(ex.getMessage());
            }
        });

        VBox right = new VBox(8, new Label("Active Donations (Sorted by Urgency):"), urgencyListView);
        right.setPadding(new Insets(12));
        VBox.setVgrow(urgencyListView, Priority.ALWAYS);

        HBox layout = new HBox(16, form, right);
        HBox.setHgrow(right, Priority.ALWAYS);
        tab.setContent(layout);
        return tab;
    }

    private Tab buildQueueTab() {
        Tab tab = new Tab("Pickup Queue");
        tab.setClosable(false);

        TextField donationIdField = new TextField();
        donationIdField.setPromptText("e.g. D-001");
        ComboBox<Recipient> recipientBox = new ComboBox<>(FXCollections.observableArrayList(board.getRecipients()));
        if (!board.getRecipients().isEmpty()) {
            recipientBox.getSelectionModel().selectFirst();
        }
        Button requestBtn = new Button("Submit Pickup Request");

        ComboBox<Volunteer> volunteerBox = new ComboBox<>(FXCollections.observableArrayList(board.getVolunteers()));
        if (!board.getVolunteers().isEmpty()) {
            volunteerBox.getSelectionModel().selectFirst();
        }
        Button assignBtn = new Button("Assign Next Queued Request");

        TextField completeReqIdField = new TextField();
        completeReqIdField.setPromptText("e.g. Q-001");
        Button completeBtn = new Button("Mark Request Picked Up");

        requestBtn.setOnAction(e -> {
            try {
                Recipient rec = recipientBox.getValue();
                if (rec == null) {
                    throw new IllegalArgumentException("Please select a recipient.");
                }
                board.submitPickupRequest(board.nextRequestId(), donationIdField.getText(), rec.getUserId());
                donationIdField.clear();
                refreshAll();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showError(ex.getMessage());
            }
        });

        assignBtn.setOnAction(e -> {
            try {
                Volunteer vol = volunteerBox.getValue();
                if (vol == null) {
                    throw new IllegalArgumentException("Please select a volunteer.");
                }
                board.assignNextRequest(vol.getUserId());
                refreshAll();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showError(ex.getMessage());
            }
        });

        completeBtn.setOnAction(e -> {
            try {
                board.markRequestPickedUp(completeReqIdField.getText());
                completeReqIdField.clear();
                refreshAll();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showError(ex.getMessage());
            }
        });

        HBox reqRow = new HBox(10, new Label("Donation ID:"), donationIdField, new Label("Recipient:"), recipientBox, requestBtn);
        HBox assignRow = new HBox(10, new Label("Volunteer:"), volunteerBox, assignBtn);
        HBox completeRow = new HBox(10, new Label("Request ID:"), completeReqIdField, completeBtn);

        VBox content = new VBox(12, reqRow, assignRow, completeRow, new Label("All Pickup Requests:"), queueListView);
        content.setPadding(new Insets(12));
        VBox.setVgrow(queueListView, Priority.ALWAYS);
        tab.setContent(content);
        return tab;
    }

    private Tab buildReportTab() {
        Tab tab = new Tab("History & Report");
        tab.setClosable(false);

        reportLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Button refreshBtn = new Button("Refresh Now");
        refreshBtn.setOnAction(e -> {
            board.expireOverdueDonations();
            refreshAll();
        });

        VBox content = new VBox(12, reportLabel, refreshBtn, new Label("Recent Pickups (LIFO Stack — Most Recent First):"), historyListView);
        content.setPadding(new Insets(12));
        VBox.setVgrow(historyListView, Priority.ALWAYS);
        tab.setContent(content);
        return tab;
    }

    private void refreshAll() {
        urgencyListView.getItems().clear();
        for (Donation d : board.getDonationsSortedByUrgency()) {
            double hrs = d.getMinHoursUntilUnsafe();
            String urgency = hrs <= 2.0 ? " [URGENT]" : "";
            urgencyListView.getItems().add(String.format("%s | %.1f hrs left%s", d, hrs, urgency));
        }

        queueListView.getItems().clear();
        for (PickupRequest r : board.getAllRequests()) {
            queueListView.getItems().add(r.toString());
        }

        historyListView.getItems().clear();
        for (PickupRequest r : board.getPickupHistory()) {
            historyListView.getItems().add(r.toString());
        }

        reportLabel.setText("Total Portions Rescued: " + board.getTotalPortionsRescued());
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}