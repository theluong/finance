package com.example.finance;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("finance-tracker-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1200, 760);
        scene.getStylesheets().add(HelloApplication.class.getResource("finance-tracker.css").toExternalForm());
        stage.setMinWidth(1080);
        stage.setMinHeight(720);
        stage.setTitle("Finance Tracker");
        stage.setScene(scene);
        stage.show();
    }
}
