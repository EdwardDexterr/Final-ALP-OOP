package com.makanlagi.ui;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.makanlagi.model.BakeryItem;
import com.makanlagi.model.CookedMeal;
import com.makanlagi.model.Donation;
import com.makanlagi.model.DonationBoard;
import com.makanlagi.model.DonationBundle;
import com.makanlagi.model.DonationStatus;
import com.makanlagi.model.FoodItem;
import com.makanlagi.model.FoodProvider;
import com.makanlagi.model.FreshProduce;
import com.makanlagi.model.PickupRequest;
import com.makanlagi.model.Recipient;
import com.makanlagi.model.User;
import com.makanlagi.model.Volunteer;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MakanLagiApp extends Application {

    private enum AccountRole {
        PROVIDER, RECIPIENT, VOLUNTEER
    }

    private static DonationBoard board = new DonationBoard();

    public static void setBoard(DonationBoard sharedBoard) {
        board = (sharedBoard != null) ? sharedBoard : new DonationBoard();
    }

    // Active session (typed references avoid instanceof chains)
    private User currentUser;
    private AccountRole currentRole;
    private FoodProvider activeProvider;
    private Recipient activeRecipient;
    private Volunteer activeVolunteer;

    private final ObservableList<FoodProvider> providerItems = FXCollections.observableArrayList();
    private final ObservableList<Recipient> recipientItems = FXCollections.observableArrayList();
    private final ObservableList<Volunteer> volunteerItems = FXCollections.observableArrayList();
    private final ObservableList<Donation> donationItems = FXCollections.observableArrayList();
    private final ObservableList<PickupRequest> requestItems = FXCollections.observableArrayList();
    private final ObservableList<PickupRequest> myRequestItems = FXCollections.observableArrayList();
    private final ObservableList<PickupRequest> historyItems = FXCollections.observableArrayList();

    private final StackPane rootStack = new StackPane();
    private BorderPane appShell;
    private Node loginScreen;

    // Shared top/bottom controls
    private final Label statusLabel = new Label("Ready");
    private final Label rescuedPill = new Label("0 Portions Rescued");
    private final Label activePill = new Label("0 Active Listings");
    private final Label activeUserPill = new Label("Not signed in");
    private final Label latestPickupLabel = new Label("Latest Completed: None");
    private final Button topPostBtn = new Button("+ Post Donation");

    private final TextField searchField = new TextField();
    private final TextField thresholdField = new TextField("4.0");
    private final FlowPane marketplaceGrid = new FlowPane(16, 16);
    private final Label feedHeaderLabel = new Label("Today's Surplus Picks");
    private final Label feedSubtitleLabel = new Label("Claim available surplus food or inspect bundle details.");

    // Login screen dynamic lists
    private final VBox providerAccountList = new VBox(8);
    private final VBox recipientAccountList = new VBox(8);
    private final VBox volunteerAccountList = new VBox(8);
    private final Label loginImpactLabel = new Label();

    // Post Donation active provider label
    private final Label postingAsLabel = new Label();

    // Queue view active volunteer label & controls
    private final Label volunteerStatusBanner = new Label();
    private final Button acceptNextBtn = new Button("Accept Next Pickup");
    private final Button markPickedUpBtn = new Button("Mark Selected Picked Up");

    // Content views
    private final StackPane contentArea = new StackPane();
    private Node browseView;
    private Node postView;
    private Node queueView;
    private Node myRequestsView;
    private Node communityView;
    private Node historyView;

    // Sidebar navigation buttons
    private Button navBrowseBtn;
    private Button navMyListingsBtn;
    private Button navPostBtn;
    private Button navMyRequestsBtn;
    private Button navQueueBtn;
    private Button navHistoryBtn;
    private Button navCommunityBtn;

    private String currentFilterMode = "ALL"; // ALL, MY_LISTINGS, URGENCY, NEAR_UNSAFE

    @Override
    public void start(Stage stage) {
        browseView = buildBrowseView();
        postView = buildPostDonationView();
        queueView = buildPickupsView();
        myRequestsView = buildMyRequestsView();
        communityView = buildCommunityView();
        historyView = buildHistoryView();

        contentArea.getChildren().addAll(
                browseView, postView, queueView, myRequestsView, communityView, historyView
        );

        appShell = new BorderPane();
        appShell.setTop(buildTopBar());
        appShell.setLeft(buildSidebar());
        appShell.setCenter(contentArea);
        appShell.setBottom(buildStatusBar());

        loginScreen = buildLoginScreen();

        rootStack.getChildren().addAll(appShell, loginScreen);
        showLoginScreen();
        refreshAll();

        // Auto-refresh every 30 seconds as specified in README
        Timeline autoRefresh = new Timeline(new KeyFrame(Duration.seconds(30), e -> {
            board.expireOverdueDonations();
            refreshAll();
        }));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play();

        Scene scene = new Scene(rootStack, 1200, 760);
        String css = getClass().getResource("/com/makanlagi/marketplace.css").toExternalForm();
        scene.getStylesheets().add(css);

        stage.setTitle("MakanLagi — Surplus Food Marketplace");
        stage.setScene(scene);
        stage.show();
    }

    // ==================== LOGIN / ACCOUNT SWITCHER ====================

    private Node buildLoginScreen() {
        Label heroTitle = new Label("MakanLagi");
        heroTitle.getStyleClass().add("login-hero-title");
        Label heroSub = new Label("Surplus food marketplace connecting local food donors, recipients in need, and rescue volunteers.");
        heroSub.getStyleClass().add("login-hero-sub");
        heroSub.setWrapText(true);
        heroSub.setMaxWidth(400);

        loginImpactLabel.getStyleClass().add("stat-pill-green");

        VBox heroBox = new VBox(14, heroTitle, heroSub, loginImpactLabel);
        heroBox.setAlignment(Pos.CENTER_LEFT);
        heroBox.setPrefWidth(410);

        TabPane roleTabs = new TabPane(
                buildLoginRoleTab("Need Food (Recipient)", recipientAccountList, AccountRole.RECIPIENT),
                buildLoginRoleTab("Donate Food (Provider)", providerAccountList, AccountRole.PROVIDER),
                buildLoginRoleTab("Volunteer", volunteerAccountList, AccountRole.VOLUNTEER)
        );
        roleTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        roleTabs.setPrefWidth(520);

        Label cardTitle = new Label("Choose or Create an Account");
        cardTitle.getStyleClass().add("page-title");
        Label cardSub = new Label("Sign in as a Recipient to browse & claim food, a Provider to post surplus listings, or a Volunteer to deliver pickups.");
        cardSub.getStyleClass().add("muted-text");
        cardSub.setWrapText(true);

        VBox loginCard = new VBox(12, cardTitle, cardSub, roleTabs);
        loginCard.getStyleClass().add("panel-card");
        loginCard.setPrefWidth(550);

        HBox layout = new HBox(48, heroBox, loginCard);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(36));

        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.getStyleClass().add("scroll-pane");
        return scroll;
    }

    private Tab buildLoginRoleTab(String tabTitle, VBox existingListBox, AccountRole role) {
        Label existingLbl = new Label("Continue as existing account:");
        existingLbl.getStyleClass().add("section-title");

        ScrollPane listScroll = new ScrollPane(existingListBox);
        listScroll.setFitToWidth(true);
        listScroll.setPrefHeight(200);
        listScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        Label newLbl = new Label("Or create a new account:");
        newLbl.getStyleClass().add("section-title");

        TextField idField = new TextField();
        TextField nameField = new TextField();
        TextField contactField = new TextField();
        TextField extra1Field = new TextField();
        TextField extra2Field = new TextField();

        nameField.setPromptText("Full / Business Name");
        contactField.setPromptText("Phone / Contact");

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("ID:"), idField, new Label("Name:"), nameField);
        form.addRow(1, new Label("Contact:"), contactField);

        if (role == AccountRole.PROVIDER) {
            idField.setPromptText("e.g. P-03");
            extra1Field.setPromptText("Business Type (e.g. Cafe)");
            extra2Field.setPromptText("Pickup Address");
            form.addRow(2, new Label("Type:"), extra1Field, new Label("Address:"), extra2Field);
        } else if (role == AccountRole.RECIPIENT) {
            idField.setPromptText("e.g. R-03");
            extra1Field.setPromptText("Org Type (e.g. Shelter)");
            extra2Field.setPromptText("Address");
            form.addRow(2, new Label("Org Type:"), extra1Field, new Label("Address:"), extra2Field);
        } else {
            idField.setPromptText("e.g. V-03");
        }

        Button registerAndEnterBtn = new Button("Create Account & Continue");
        registerAndEnterBtn.getStyleClass().add("btn-primary");
        registerAndEnterBtn.setMaxWidth(Double.MAX_VALUE);
        registerAndEnterBtn.setOnAction(e -> runSafe(() -> {
            if (role == AccountRole.PROVIDER) {
                FoodProvider p = new FoodProvider(
                        idField.getText(), nameField.getText(), contactField.getText(),
                        extra1Field.getText(), extra2Field.getText());
                board.registerProvider(p);
                clearFields(idField, nameField, contactField, extra1Field, extra2Field);
                signInAsProvider(p);
            } else if (role == AccountRole.RECIPIENT) {
                Recipient r = new Recipient(
                        idField.getText(), nameField.getText(), contactField.getText(),
                        extra1Field.getText(), extra2Field.getText());
                board.registerRecipient(r);
                clearFields(idField, nameField, contactField, extra1Field, extra2Field);
                signInAsRecipient(r);
            } else {
                Volunteer v = new Volunteer(
                        idField.getText(), nameField.getText(), contactField.getText());
                board.registerVolunteer(v);
                clearFields(idField, nameField, contactField);
                signInAsVolunteer(v);
            }
        }));

        VBox content = new VBox(10, existingLbl, listScroll, new Separator(), newLbl, form, registerAndEnterBtn);
        content.setPadding(new Insets(14, 6, 10, 6));
        return new Tab(tabTitle, content);
    }

    private void rebuildLoginAccountLists() {
        providerAccountList.getChildren().clear();
        for (FoodProvider p : board.getProviders()) {
            String sub = p.getRoleLabel() + " · " + p.getAddress() + " · " + p.getDonationsPosted() + " posted";
            providerAccountList.getChildren().add(createAccountButton(p, sub, () -> signInAsProvider(p)));
        }

        recipientAccountList.getChildren().clear();
        for (Recipient r : board.getRecipients()) {
            String sub = r.getRoleLabel() + " · " + r.getAddress() + " · " + r.getPickupsReceived() + " received";
            recipientAccountList.getChildren().add(createAccountButton(r, sub, () -> signInAsRecipient(r)));
        }

        volunteerAccountList.getChildren().clear();
        for (Volunteer v : board.getVolunteers()) {
            String availability = v.isAvailable() ? "Available" : "On Pickup";
            String sub = v.getRoleLabel() + " · " + availability + " · " + v.getCompletedPickups() + " completed";
            volunteerAccountList.getChildren().add(createAccountButton(v, sub, () -> signInAsVolunteer(v)));
        }
    }

    private Button createAccountButton(User user, String subtitle, Runnable onSelect) {
        Label nameLbl = new Label(user.getName() + " (" + user.getUserId() + ")");
        nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #050505;");
        Label subLbl = new Label(subtitle);
        subLbl.getStyleClass().add("muted-text");
        VBox textBox = new VBox(2, nameLbl, subLbl);

        Button btn = new Button();
        btn.setGraphic(textBox);
        btn.getStyleClass().add("account-choice-btn");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> onSelect.run());
        return btn;
    }

    private void signInAsProvider(FoodProvider provider) {
        currentUser = provider;
        currentRole = AccountRole.PROVIDER;
        activeProvider = provider;
        activeRecipient = null;
        activeVolunteer = null;
        enterAppShell();
    }

    private void signInAsRecipient(Recipient recipient) {
        currentUser = recipient;
        currentRole = AccountRole.RECIPIENT;
        activeProvider = null;
        activeRecipient = recipient;
        activeVolunteer = null;
        enterAppShell();
    }

    private void signInAsVolunteer(Volunteer volunteer) {
        currentUser = volunteer;
        currentRole = AccountRole.VOLUNTEER;
        activeProvider = null;
        activeRecipient = null;
        activeVolunteer = volunteer;
        enterAppShell();
    }

    private void showLoginScreen() {
        loginScreen.setVisible(true);
        loginScreen.setManaged(true);
        appShell.setVisible(false);
        appShell.setManaged(false);
        refreshAll();
    }

    private void enterAppShell() {
        loginScreen.setVisible(false);
        loginScreen.setManaged(false);
        appShell.setVisible(true);
        appShell.setManaged(true);

        activeUserPill.setText(currentUser.getName() + " · " + currentUser.getRoleLabel());
        applyRoleNavigationVisibility();

        if (currentRole == AccountRole.PROVIDER) {
            currentFilterMode = "MY_LISTINGS";
            feedHeaderLabel.setText("My Surplus Listings");
            feedSubtitleLabel.setText("Track donations you have posted and their pickup status.");
            postingAsLabel.setText("Posting as: " + activeProvider.getName()
                    + " (" + activeProvider.getUserId() + " · " + activeProvider.getAddress() + ")");
            switchView(browseView, navMyListingsBtn);
        } else if (currentRole == AccountRole.RECIPIENT) {
            currentFilterMode = "ALL";
            feedHeaderLabel.setText("Today's Surplus Picks");
            feedSubtitleLabel.setText("Browse available food nearby and click Request Pickup to claim.");
            switchView(browseView, navBrowseBtn);
        } else {
            currentFilterMode = "ALL";
            feedHeaderLabel.setText("All Surplus Listings");
            feedSubtitleLabel.setText("Monitor urgency and active surplus food across providers.");
            switchView(queueView, navQueueBtn);
        }

        statusLabel.setText("Signed in as " + currentUser.getName() + " (" + currentUser.getRoleLabel() + ")");
        refreshAll();
    }

    private void applyRoleNavigationVisibility() {
        boolean isProvider = (currentRole == AccountRole.PROVIDER);
        boolean isRecipient = (currentRole == AccountRole.RECIPIENT);
        boolean isVolunteer = (currentRole == AccountRole.VOLUNTEER);

        setVisibleManaged(topPostBtn, isProvider);
        setVisibleManaged(navMyListingsBtn, isProvider);
        setVisibleManaged(navPostBtn, isProvider);
        setVisibleManaged(navMyRequestsBtn, isRecipient);
        setVisibleManaged(navQueueBtn, isVolunteer);
        setVisibleManaged(navHistoryBtn, isVolunteer);
        setVisibleManaged(navBrowseBtn, true);
        setVisibleManaged(navCommunityBtn, true);
    }

    private void setVisibleManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    // ==================== MAIN APP SHELL ====================

    private HBox buildTopBar() {
        Label brandTitle = new Label("MakanLagi");
        brandTitle.getStyleClass().add("brand-title");
        Label brandSub = new Label("Surplus Food Marketplace");
        brandSub.getStyleClass().add("brand-subtitle");
        VBox brandBox = new VBox(0, brandTitle, brandSub);

        searchField.setPromptText("Search surplus food, providers, or notes...");
        searchField.getStyleClass().add("search-field");
        searchField.setPrefWidth(300);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> renderMarketplaceCards());

        rescuedPill.getStyleClass().add("stat-pill-green");
        activePill.getStyleClass().add("stat-pill");
        activeUserPill.getStyleClass().add("user-pill");

        topPostBtn.getStyleClass().add("btn-primary");
        topPostBtn.setOnAction(e -> switchView(postView, navPostBtn));

        Button switchAccountBtn = new Button("Switch Account");
        switchAccountBtn.getStyleClass().add("btn-secondary");
        switchAccountBtn.setOnAction(e -> showLoginScreen());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(12,
                brandBox, searchField, spacer,
                rescuedPill, activePill, topPostBtn, activeUserPill, switchAccountBtn
        );
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("topbar");
        return topBar;
    }

    private VBox buildSidebar() {
        Label menuLabel = new Label("MENU");
        menuLabel.getStyleClass().add("sidebar-section-label");

        navMyListingsBtn = createNavButton("My Listings", () -> {
            currentFilterMode = "MY_LISTINGS";
            feedHeaderLabel.setText("My Surplus Listings");
            feedSubtitleLabel.setText("Donations posted by " + activeProvider.getName() + ".");
            refreshAll();
            switchView(browseView, navMyListingsBtn);
        });

        navBrowseBtn = createNavButton("Browse Food", () -> {
            currentFilterMode = "ALL";
            feedHeaderLabel.setText("Today's Surplus Picks");
            feedSubtitleLabel.setText(currentRole == AccountRole.RECIPIENT
                    ? "Click Request Pickup on any available card to claim it for your organization."
                    : "Explore all surplus food currently posted on MakanLagi.");
            refreshAll();
            switchView(browseView, navBrowseBtn);
        });

        navPostBtn = createNavButton("Post Donation", () -> switchView(postView, navPostBtn));
        navMyRequestsBtn = createNavButton("My Requests", () -> {
            refreshAll();
            switchView(myRequestsView, navMyRequestsBtn);
        });
        navQueueBtn = createNavButton("Pickup Queue", () -> {
            refreshAll();
            switchView(queueView, navQueueBtn);
        });
        navHistoryBtn = createNavButton("Pickup History", () -> {
            refreshAll();
            switchView(historyView, navHistoryBtn);
        });
        navCommunityBtn = createNavButton("Community Directory", () -> {
            refreshAll();
            switchView(communityView, navCommunityBtn);
        });

        Label filtersLabel = new Label("FILTERS & URGENCY");
        filtersLabel.getStyleClass().add("sidebar-section-label");

        Button urgencyBtn = new Button("Sort by Urgency");
        urgencyBtn.getStyleClass().add("btn-secondary");
        urgencyBtn.setMaxWidth(Double.MAX_VALUE);
        urgencyBtn.setOnAction(e -> runSafe(() -> {
            currentFilterMode = "URGENCY";
            feedHeaderLabel.setText("Sorted by Urgency (Active)");
            feedSubtitleLabel.setText("Most urgent perishable food shown first.");
            donationItems.setAll(board.getDonationsSortedByUrgency());
            renderMarketplaceCards();
            statusLabel.setText("Sorted active donations by urgency.");
            switchView(browseView, navBrowseBtn);
        }));

        thresholdField.setPromptText("Hours");
        thresholdField.setPrefWidth(60);
        Button nearUnsafeBtn = new Button("Near Unsafe");
        nearUnsafeBtn.getStyleClass().add("btn-secondary");
        HBox.setHgrow(nearUnsafeBtn, Priority.ALWAYS);
        nearUnsafeBtn.setMaxWidth(Double.MAX_VALUE);
        nearUnsafeBtn.setOnAction(e -> runSafe(() -> {
            double hrs = Double.parseDouble(thresholdField.getText().trim());
            currentFilterMode = "NEAR_UNSAFE";
            feedHeaderLabel.setText("Near Unsafe (<= " + hrs + "h left)");
            feedSubtitleLabel.setText("Active food donations approaching unsafe time.");
            donationItems.setAll(board.getDonationsNearUnsafe(hrs));
            renderMarketplaceCards();
            statusLabel.setText("Showing donations <= " + hrs + "h until unsafe.");
            switchView(browseView, navBrowseBtn);
        }));
        HBox nearUnsafeRow = new HBox(6, thresholdField, nearUnsafeBtn);
        nearUnsafeRow.setAlignment(Pos.CENTER_LEFT);

        Button expireBtn = new Button("Expire Overdue");
        expireBtn.getStyleClass().add("btn-danger");
        expireBtn.setMaxWidth(Double.MAX_VALUE);
        expireBtn.setOnAction(e -> runSafe(() -> {
            int count = board.expireOverdueDonations();
            refreshAll();
            statusLabel.setText("Expired " + count + " overdue donation(s).");
        }));

        VBox sidebar = new VBox(6,
                menuLabel,
                navMyListingsBtn,
                navBrowseBtn,
                navPostBtn,
                navMyRequestsBtn,
                navQueueBtn,
                navHistoryBtn,
                navCommunityBtn,
                new Separator(),
                filtersLabel,
                urgencyBtn,
                nearUnsafeRow,
                expireBtn
        );
        sidebar.setPrefWidth(225);
        sidebar.setMinWidth(225);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private Button createNavButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private void switchView(Node target, Button activeNav) {
        for (Node child : contentArea.getChildren()) {
            boolean isTarget = (child == target);
            setVisibleManaged(child, isTarget);
        }
        Button[] navButtons = {
                navMyListingsBtn, navBrowseBtn, navPostBtn,
                navMyRequestsBtn, navQueueBtn, navHistoryBtn, navCommunityBtn
        };
        for (Button btn : navButtons) {
            btn.getStyleClass().removeAll("nav-button", "nav-button-active");
            btn.getStyleClass().add(btn == activeNav ? "nav-button-active" : "nav-button");
        }
    }

    // ==================== 1. BROWSE / MY LISTINGS (FB MARKETPLACE GRID) ====================

    private Node buildBrowseView() {
        feedHeaderLabel.getStyleClass().add("page-title");
        feedSubtitleLabel.getStyleClass().add("muted-text");

        Button refreshBtn = new Button("Refresh Feed");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> runSafe(this::refreshAll));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox headerRow = new HBox(12, new VBox(2, feedHeaderLabel, feedSubtitleLabel), spacer, refreshBtn);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        headerRow.setPadding(new Insets(16, 20, 8, 20));

        marketplaceGrid.setPadding(new Insets(8, 20, 20, 20));
        marketplaceGrid.setPrefWrapLength(900);

        ScrollPane scroll = new ScrollPane(marketplaceGrid);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        return new VBox(4, headerRow, scroll);
    }

    private void renderMarketplaceCards() {
        marketplaceGrid.getChildren().clear();
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        int shown = 0;
        for (Donation donation : donationItems) {
            if ("MY_LISTINGS".equals(currentFilterMode) && activeProvider != null) {
                if (!donation.getProvider().getUserId().equals(activeProvider.getUserId())) {
                    continue;
                }
            }
            if (!matchesSearch(donation, query)) {
                continue;
            }
            marketplaceGrid.getChildren().add(createDonationCard(donation));
            shown++;
        }

        if (shown == 0) {
            VBox emptyCard = new VBox(8);
            emptyCard.getStyleClass().add("panel-card");
            emptyCard.setPrefWidth(420);
            Label emptyTitle = new Label("No matching surplus food listings");
            emptyTitle.getStyleClass().add("section-title");
            Label emptySub = new Label(currentRole == AccountRole.PROVIDER
                    ? "Click + Post Donation to share surplus food with the community."
                    : "Try clearing your search or filter.");
            emptySub.getStyleClass().add("muted-text");
            emptyCard.getChildren().addAll(emptyTitle, emptySub);
            marketplaceGrid.getChildren().add(emptyCard);
        }
    }

    private boolean matchesSearch(Donation d, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return d.getTitle().toLowerCase().contains(query)
                || d.getProvider().getName().toLowerCase().contains(query)
                || d.getProvider().getAddress().toLowerCase().contains(query)
                || d.getPickupNotes().toLowerCase().contains(query)
                || d.getDonationId().toLowerCase().contains(query);
    }

    private VBox createDonationCard(Donation d) {
        VBox card = new VBox(0);
        card.setPrefWidth(275);
        card.setMinWidth(275);
        card.setMaxWidth(275);
        card.getStyleClass().add("listing-card");

        double hoursLeft = d.getMinHoursUntilUnsafe();
        boolean isAvailable = d.getStatus() == DonationStatus.AVAILABLE;
        boolean isClaimed = d.getStatus() == DonationStatus.CLAIMED;
        boolean isUrgent = d.getStatus().isActive() && hoursLeft <= 4.0;

        HBox banner = new HBox(8);
        banner.setAlignment(Pos.CENTER_LEFT);
        if (!d.getStatus().isActive()) {
            banner.getStyleClass().add("listing-banner-inactive");
        } else if (isClaimed) {
            banner.getStyleClass().add("listing-banner-claimed");
        } else if (isUrgent) {
            banner.getStyleClass().add("listing-banner-urgent");
        } else {
            banner.getStyleClass().add("listing-banner-fresh");
        }

        Label statusBadge = new Label(d.getStatus().getLabel().toUpperCase());
        if (!d.getStatus().isActive()) {
            statusBadge.getStyleClass().add("badge-inactive");
        } else if (isClaimed) {
            statusBadge.getStyleClass().add("badge-claimed");
        } else if (isUrgent) {
            statusBadge.getStyleClass().add("badge-urgent");
        } else {
            statusBadge.getStyleClass().add("badge-available");
        }

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        Label portionsLabel = new Label(d.getTotalPortions() + " portions");
        portionsLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #050505;");
        banner.getChildren().addAll(statusBadge, bannerSpacer, portionsLabel);

        VBox body = new VBox(6);
        body.setPadding(new Insets(12, 14, 14, 14));

        Label titleLabel = new Label(d.getTitle());
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #050505;");
        titleLabel.setWrapText(true);

        Label providerLabel = new Label(d.getProvider().getName() + " · " + d.getProvider().getAddress());
        providerLabel.getStyleClass().add("muted-text");
        providerLabel.setWrapText(true);

        String timeText = hoursLeft == Double.MAX_VALUE
                ? "No perishable items"
                : String.format("Safe for %.1f hrs · ID %s", hoursLeft, d.getDonationId());
        Label timeLabel = new Label(timeText);
        timeLabel.setStyle(isUrgent
                ? "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #C25E00;"
                : "-fx-font-size: 12px; -fx-text-fill: #1E7E34;");

        String notes = d.getPickupNotes().isEmpty() ? "No special pickup notes" : d.getPickupNotes();
        Label notesLabel = new Label(notes);
        notesLabel.getStyleClass().add("muted-text");
        notesLabel.setWrapText(true);

        Button detailsBtn = new Button("Details");
        detailsBtn.getStyleClass().add("btn-secondary");
        detailsBtn.setOnAction(e -> showDonationDetails(d));

        HBox cardActions = new HBox(8);
        cardActions.setPadding(new Insets(6, 0, 0, 0));

        if (currentRole == AccountRole.RECIPIENT) {
            Button claimBtn = new Button(isAvailable ? "Request Pickup" : d.getStatus().getLabel());
            claimBtn.getStyleClass().add("btn-primary");
            claimBtn.setDisable(!isAvailable);
            HBox.setHgrow(claimBtn, Priority.ALWAYS);
            claimBtn.setMaxWidth(Double.MAX_VALUE);
            claimBtn.setOnAction(e -> runSafe(() -> {
                PickupRequest req = board.submitPickupRequest(
                        board.nextRequestId(), d.getDonationId(), activeRecipient.getUserId());
                refreshAll();
                statusLabel.setText("Requested pickup " + req.getRequestId() + " for \"" + d.getTitle() + "\"");
                Alert ok = new Alert(Alert.AlertType.INFORMATION);
                ok.setTitle("Pickup Requested");
                ok.setHeaderText("Request " + req.getRequestId() + " Submitted");
                ok.setContentText("Your pickup request for \"" + d.getTitle()
                        + "\" is now in the volunteer queue. Track it under My Requests.");
                ok.showAndWait();
            }));
            cardActions.getChildren().addAll(claimBtn, detailsBtn);
        } else {
            HBox.setHgrow(detailsBtn, Priority.ALWAYS);
            detailsBtn.setMaxWidth(Double.MAX_VALUE);
            cardActions.getChildren().add(detailsBtn);
        }

        body.getChildren().addAll(titleLabel, providerLabel, timeLabel, notesLabel, cardActions);
        card.getChildren().addAll(banner, body);
        return card;
    }

    private void showDonationDetails(Donation d) {
        StringBuilder sb = new StringBuilder();
        sb.append("Donation ID: ").append(d.getDonationId()).append("\n");
        sb.append("Provider: ").append(d.getProvider().getName())
                .append(" (").append(d.getProvider().getRoleLabel()).append(")\n");
        sb.append("Address: ").append(d.getProvider().getAddress()).append("\n");
        sb.append("Status: ").append(d.getStatus().getLabel()).append("\n");
        sb.append("Total Portions: ").append(d.getTotalPortions()).append("\n");
        sb.append("Notes: ").append(d.getPickupNotes().isEmpty() ? "-" : d.getPickupNotes()).append("\n\n");

        if (!d.getItems().isEmpty()) {
            sb.append("Direct Food Items:\n");
            for (FoodItem item : d.getItems()) {
                sb.append("  • ").append(item)
                        .append(String.format(" (%.1fh left)", item.hoursUntilUnsafe()))
                        .append("\n");
            }
        }
        if (!d.getBundles().isEmpty()) {
            sb.append("Bundles:\n");
            for (DonationBundle bundle : d.getBundles()) {
                sb.append("  • ").append(bundle).append("\n");
            }
        }

        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Listing Details");
        info.setHeaderText(d.getTitle());
        info.setContentText(sb.toString());
        info.showAndWait();
    }

    // ==================== 2. POST DONATION (PROVIDER ONLY) ====================

    private Node buildPostDonationView() {
        Label title = new Label("Create Surplus Food Listing");
        title.getStyleClass().add("page-title");
        postingAsLabel.getStyleClass().add("stat-pill");

        TextField titleField = new TextField();
        titleField.setPromptText("Listing Title (e.g. Evening Nasi Padang)");
        TextField notesField = new TextField();
        notesField.setPromptText("Pickup Notes (e.g. Back counter before 9 PM)");

        ComboBox<String> foodTypeBox = new ComboBox<>(FXCollections.observableArrayList(
                "CookedMeal", "BakeryItem", "FreshProduce"
        ));
        foodTypeBox.getSelectionModel().selectFirst();

        TextField itemIdField = new TextField("F-10");
        TextField itemNameField = new TextField();
        itemNameField.setPromptText("Item Name");
        TextField portionsField = new TextField("10");
        TextField hoursAgoField = new TextField("0");
        CheckBox flagBox = new CheckBox("Refrigerated / Cream / Cut");

        CheckBox wrapBundleBox = new CheckBox("Group items into a DonationBundle");
        TextField bundleNameField = new TextField("Surplus Box");

        ObservableList<FoodItem> stagedItems = FXCollections.observableArrayList();
        ListView<FoodItem> stagedView = new ListView<>(stagedItems);
        stagedView.setPrefHeight(160);

        Button addItemBtn = new Button("Add Item to Listing");
        addItemBtn.getStyleClass().add("btn-secondary");
        addItemBtn.setOnAction(e -> runSafe(() -> {
            int portions = Integer.parseInt(portionsField.getText().trim());
            double hrsAgo = Double.parseDouble(hoursAgoField.getText().trim());
            if (hrsAgo < 0 || Double.isNaN(hrsAgo)) {
                throw new IllegalArgumentException("Hours ago must be >= 0.");
            }
            LocalDateTime preparedAt = LocalDateTime.now().minusMinutes(Math.round(hrsAgo * 60));
            boolean flag = flagBox.isSelected();

            FoodItem item;
            switch (foodTypeBox.getValue()) {
                case "CookedMeal":
                    item = new CookedMeal(itemIdField.getText(), itemNameField.getText(), portions, preparedAt, flag);
                    break;
                case "FreshProduce":
                    item = new FreshProduce(itemIdField.getText(), itemNameField.getText(), portions, preparedAt, flag);
                    break;
                default:
                    item = new BakeryItem(itemIdField.getText(), itemNameField.getText(), portions, preparedAt, flag);
                    break;
            }
            stagedItems.add(item);
            itemIdField.setText("F-" + (stagedItems.size() + 10));
            itemNameField.clear();
            statusLabel.setText("Added item to listing draft: " + item.getName());
        }));

        Button removeItemBtn = new Button("Remove Selected Item");
        removeItemBtn.getStyleClass().add("btn-danger");
        removeItemBtn.setOnAction(e -> {
            FoodItem selected = stagedView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                stagedItems.remove(selected);
            }
        });

        Button publishBtn = new Button("Publish Donation");
        publishBtn.getStyleClass().add("btn-primary");
        publishBtn.setOnAction(e -> runSafe(() -> {
            if (activeProvider == null) {
                throw new IllegalStateException("Only a signed-in Food Provider can post donations.");
            }
            if (stagedItems.isEmpty()) {
                throw new IllegalArgumentException("Add at least one food item before publishing.");
            }

            String donationId = board.nextDonationId();
            Donation donation = new Donation(donationId, titleField.getText(), activeProvider, notesField.getText());

            if (wrapBundleBox.isSelected()) {
                DonationBundle bundle = new DonationBundle("B-" + donationId, bundleNameField.getText());
                for (FoodItem item : new ArrayList<>(stagedItems)) {
                    bundle.addItem(item);
                }
                donation.addBundle(bundle);
            } else {
                for (FoodItem item : new ArrayList<>(stagedItems)) {
                    donation.addFoodItem(item);
                }
            }

            board.postDonation(donation);
            stagedItems.clear();
            clearFields(titleField, notesField, itemNameField);
            currentFilterMode = "MY_LISTINGS";
            feedHeaderLabel.setText("My Surplus Listings");
            refreshAll();
            statusLabel.setText("Published donation " + donationId);

            // Required Thank You message from README
            Alert thankYou = new Alert(Alert.AlertType.INFORMATION);
            thankYou.setTitle("Thank You!");
            thankYou.setHeaderText("Donation Posted (" + donationId + ")");
            thankYou.setContentText("Thank you for donating! Your surplus food helps fight hunger and reduce waste.");
            thankYou.showAndWait();

            switchView(browseView, navMyListingsBtn);
        }));

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("Title:"), titleField, new Label("Pickup Notes:"), notesField);
        form.addRow(1, wrapBundleBox, bundleNameField);
        form.addRow(2, new Label("Food Type:"), foodTypeBox, new Label("Item ID:"), itemIdField);
        form.addRow(3, new Label("Item Name:"), itemNameField, new Label("Portions:"), portionsField);
        form.addRow(4, new Label("Prepared (hrs ago):"), hoursAgoField, flagBox, addItemBtn);

        HBox bottomActions = new HBox(10, removeItemBtn, publishBtn);
        bottomActions.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(14, title, postingAsLabel, new Separator(), form,
                new Label("Items in this listing:"), stagedView, bottomActions);
        card.getStyleClass().add("panel-card");
        card.setMaxWidth(820);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(20));
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        return scroll;
    }

    // ==================== 3. MY REQUESTS (RECIPIENT ONLY) ====================

    private Node buildMyRequestsView() {
        Label title = new Label("My Pickup Requests");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Track your claimed donations or cancel a request before pickup.");
        subtitle.getStyleClass().add("muted-text");

        ListView<PickupRequest> myRequestsList = new ListView<>(myRequestItems);
        VBox.setVgrow(myRequestsList, Priority.ALWAYS);

        Button cancelMyReqBtn = new Button("Cancel Selected Request");
        cancelMyReqBtn.getStyleClass().add("btn-danger");
        cancelMyReqBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest selected = myRequestsList.getSelectionModel().getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Select one of your requests to cancel.");
            }
            board.cancelRequest(selected.getRequestId());
            refreshAll();
            statusLabel.setText("Cancelled request " + selected.getRequestId());
        }));

        Button browseMoreBtn = new Button("Browse More Food");
        browseMoreBtn.getStyleClass().add("btn-primary");
        browseMoreBtn.setOnAction(e -> switchView(browseView, navBrowseBtn));

        HBox actions = new HBox(10, browseMoreBtn, cancelMyReqBtn);

        VBox card = new VBox(12, title, subtitle, actions, myRequestsList);
        card.getStyleClass().add("panel-card");
        VBox.setVgrow(card, Priority.ALWAYS);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    // ==================== 4. PICKUP QUEUE (VOLUNTEER) ====================

    private Node buildPickupsView() {
        Label title = new Label("Volunteer Pickup Queue (FIFO)");
        title.getStyleClass().add("page-title");
        volunteerStatusBanner.getStyleClass().add("stat-pill");

        Button peekBtn = new Button("Peek Next in Queue");
        peekBtn.getStyleClass().add("btn-secondary");

        acceptNextBtn.getStyleClass().add("btn-primary");
        markPickedUpBtn.getStyleClass().add("btn-primary");

        Button cancelBtn = new Button("Cancel Selected");
        cancelBtn.getStyleClass().add("btn-danger");

        ListView<PickupRequest> requestsView = new ListView<>(requestItems);
        VBox.setVgrow(requestsView, Priority.ALWAYS);

        peekBtn.setOnAction(e -> runSafe(() -> {
            Optional<PickupRequest> next = board.peekNextRequest();
            statusLabel.setText(next.map(req -> "Next in queue: " + req).orElse("Queue is empty."));
        }));

        acceptNextBtn.setOnAction(e -> runSafe(() -> {
            if (activeVolunteer == null) {
                throw new IllegalStateException("Sign in as a Volunteer to accept pickups.");
            }
            PickupRequest assigned = board.assignNextRequest(activeVolunteer.getUserId());
            refreshAll();
            statusLabel.setText("Assigned to you: " + assigned);
        }));

        markPickedUpBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest selected = requestsView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Select an assigned request to mark as picked up.");
            }
            board.markRequestPickedUp(selected.getRequestId());
            refreshAll();
            statusLabel.setText("Completed pickup: " + selected.getRequestId());
        }));

        cancelBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest selected = requestsView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Select a request to cancel.");
            }
            board.cancelRequest(selected.getRequestId());
            refreshAll();
        }));

        HBox actions = new HBox(10, acceptNextBtn, markPickedUpBtn, peekBtn, cancelBtn);

        VBox card = new VBox(12, title, volunteerStatusBanner, actions, requestsView);
        card.getStyleClass().add("panel-card");
        VBox.setVgrow(card, Priority.ALWAYS);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    // ==================== 5. COMMUNITY DIRECTORY ====================

    private Node buildCommunityView() {
        Label title = new Label("MakanLagi Community Directory");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Registered food providers, recipient organizations, and volunteers.");
        subtitle.getStyleClass().add("muted-text");

        ListView<FoodProvider> providersView = new ListView<>(providerItems);
        ListView<Recipient> recipientsView = new ListView<>(recipientItems);
        ListView<Volunteer> volunteersView = new ListView<>(volunteerItems);

        VBox pCard = createDirectoryCard("Food Providers (Donors)", providersView);
        VBox rCard = createDirectoryCard("Recipients (In Need)", recipientsView);
        VBox vCard = createDirectoryCard("Volunteers", volunteersView);
        HBox.setHgrow(pCard, Priority.ALWAYS);
        HBox.setHgrow(rCard, Priority.ALWAYS);
        HBox.setHgrow(vCard, Priority.ALWAYS);

        HBox lists = new HBox(14, pCard, rCard, vCard);
        VBox.setVgrow(lists, Priority.ALWAYS);

        VBox wrapper = new VBox(12, new VBox(2, title, subtitle), lists);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private VBox createDirectoryCard(String heading, ListView<?> listView) {
        Label lbl = new Label(heading);
        lbl.getStyleClass().add("section-title");
        VBox.setVgrow(listView, Priority.ALWAYS);
        VBox card = new VBox(8, lbl, listView);
        card.getStyleClass().add("panel-card");
        return card;
    }

    // ==================== 6. PICKUP HISTORY (STACK) ====================

    private Node buildHistoryView() {
        Label title = new Label("Completed Pickup History (LIFO Stack)");
        title.getStyleClass().add("page-title");

        ListView<PickupRequest> historyList = new ListView<>(historyItems);
        VBox.setVgrow(historyList, Priority.ALWAYS);
        TextArea detailArea = new TextArea();
        detailArea.setEditable(false);
        detailArea.setPrefRowCount(4);

        historyList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                detailArea.setText(newVal.toString() + " | Status: " + newVal.getStatus().getLabel());
            }
        });

        Button refreshBtn = new Button("Refresh History");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> runSafe(this::refreshAll));

        Button undoBtn = new Button("Undo Latest Pickup");
        undoBtn.getStyleClass().add("btn-danger");
        undoBtn.setOnAction(e -> runSafe(() -> {
            PickupRequest undone = board.undoLatestPickup();
            refreshAll();
            statusLabel.setText("Undid pickup: " + undone);
        }));

        HBox toolbar = new HBox(10, refreshBtn, undoBtn);

        VBox card = new VBox(12, title, toolbar, historyList, detailArea);
        card.getStyleClass().add("panel-card");
        VBox.setVgrow(card, Priority.ALWAYS);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private HBox buildStatusBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        latestPickupLabel.getStyleClass().add("muted-text");
        statusLabel.getStyleClass().add("muted-text");

        HBox bar = new HBox(16, statusLabel, spacer, latestPickupLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    // ==================== REFRESH & HELPERS ====================

    private void refreshAll() {
        providerItems.setAll(board.getProviders());
        recipientItems.setAll(board.getRecipients());
        volunteerItems.setAll(board.getVolunteers());

        if ("URGENCY".equals(currentFilterMode)) {
            donationItems.setAll(board.getDonationsSortedByUrgency());
        } else if ("NEAR_UNSAFE".equals(currentFilterMode)) {
            try {
                double hrs = Double.parseDouble(thresholdField.getText().trim());
                donationItems.setAll(board.getDonationsNearUnsafe(hrs));
            } catch (IllegalArgumentException ex) {
                donationItems.setAll(board.getAllDonations());
            }
        } else {
            donationItems.setAll(board.getAllDonations());
        }

        List<PickupRequest> allReqs = board.getAllRequests();
        requestItems.setAll(allReqs);

        if (activeRecipient != null) {
            List<PickupRequest> mine = new ArrayList<>();
            for (PickupRequest r : allReqs) {
                if (r.getRecipient().getUserId().equals(activeRecipient.getUserId())) {
                    mine.add(r);
                }
            }
            myRequestItems.setAll(mine);
        } else {
            myRequestItems.clear();
        }

        if (activeVolunteer != null) {
            volunteerStatusBanner.setText("Signed in as " + activeVolunteer.getName()
                    + " · Status: " + (activeVolunteer.isAvailable() ? "Available" : "Busy on Pickup")
                    + " · Completed: " + activeVolunteer.getCompletedPickups());
        }

        historyItems.setAll(board.getPickupHistory());

        long activeCount = board.getAllDonations().stream()
                .filter(d -> d.getStatus().isActive())
                .count();
        int rescued = board.getTotalPortionsRescued();
        rescuedPill.setText(rescued + " Portions Rescued");
        activePill.setText(activeCount + " Active Listings");
        loginImpactLabel.setText(rescued + " Portions Rescued · " + activeCount + " Active Listings");
        latestPickupLabel.setText("Latest Completed: " + board.getLatestCompletedPickup()
                .map(PickupRequest::toString)
                .orElse("None"));

        rebuildLoginAccountLists();
        renderMarketplaceCards();
    }

    private void runSafe(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        statusLabel.setText("Error: " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Error");
        alert.setHeaderText("Action rejected");
        alert.showAndWait();
    }

    private void clearFields(TextField... fields) {
        for (TextField f : fields) {
            f.clear();
        }
    }
}
