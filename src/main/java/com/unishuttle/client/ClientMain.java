package com.unishuttle.client;

import javafx.application.Application; // class that JavaFX app extends
import javafx.fxml.FXMLLoader; // reads fxml file and builds a screen for it
import javafx.scene.Parent; 
import javafx.scene.Scene; 
import javafx.stage.Stage; 

import java.io.IOException;
import java.net.URL;

public class ClientMain extends Application {

    public static final int SERVER_PORT = 5050;

    private static Stage stage;
    private static Connection connection;

    @Override
    public void start(Stage primaryStage) throws IOException {
        stage = primaryStage;
        stage.setTitle("UniShuttle");


        stage.setOnCloseRequest(event -> closeConnection());

        showScreen("login.fxml");
    }

    // Loads /fxml/<name> and shows it in the window
    public static void showScreen(String fxmlName) throws IOException {
        URL location = ClientMain.class.getResource("/fxml/" + fxmlName);

        if (location == null) {
            throw new IOException("Screen not found: " + fxmlName);
        }

        Parent root = FXMLLoader.load(location);
        stage.setScene(new Scene(root));
        stage.sizeToScene();
        stage.show();
    }

    // True if the FXML file for a screen exists (the admin screen may not exist yet)
    public static boolean hasScreen(String fxmlName) {
        return ClientMain.class.getResource("/fxml/" + fxmlName) != null;
    }


    public static synchronized Connection getConnection() {
        return connection;
    }

    public static synchronized void setConnection(Connection newConnection) {
        connection = newConnection;
    }

    private static synchronized void closeConnection() {
        if (connection != null) {
            connection.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}