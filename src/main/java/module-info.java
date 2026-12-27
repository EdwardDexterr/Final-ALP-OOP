module com.makanlagi {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.makanlagi to javafx.fxml;
    opens com.makanlagi.ui to javafx.fxml, javafx.graphics;
    exports com.makanlagi;
    exports com.makanlagi.ui;
    exports com.makanlagi.model;
}