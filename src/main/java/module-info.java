module org.example.managessh {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires java.desktop;

    opens org.example.managessh to javafx.fxml;
    // Allow JavaFX to reflectively access model getters for TableView cells
    opens org.example.managessh.model to javafx.base;
    exports org.example.managessh;
}