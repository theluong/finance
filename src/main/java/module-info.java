module com.example.finance {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;
    requires org.kordamp.bootstrapfx.core;
    requires java.sql;
    requires org.xerial.sqlitejdbc;

    opens com.example.finance to javafx.fxml;
    opens com.example.finance.model to javafx.base;
    exports com.example.finance;
    exports com.example.finance.model;
}
