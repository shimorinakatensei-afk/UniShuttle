package com.unishuttle.client;

import javafx.application.Application; // class that JavaFX app extends
import javafx.fxml.FXMLLoader; // reads fxml file and builds a screen for it
import javafx.scene.Parent; // top element of the screen
import javafx.scene.Scene; // the content shown in the window
import javafx.stage.Stage; // the window

import java.io.IOException; // error type for smth like "file couldnt be found"
import java.net.URL; // the location of the .fxml file

public class ClientMain extends Application {
    // the port server listens to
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

    // loads /fxml/<name> and shows it in the window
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

    // true if the fxml file for a screen exists 
    public static boolean hasScreen(String fxmlName) {
        return ClientMain.class.getResource("/fxml/" + fxmlName) != null;
    }

    // sharing the connection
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
    // main function
    public static void main(String[] args) {
        launch(args);
    }
}