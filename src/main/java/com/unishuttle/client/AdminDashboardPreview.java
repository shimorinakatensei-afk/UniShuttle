package com.unishuttle.client;

import com.unishuttle.client.screens.AdminDashboard;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class AdminDashboardPreview extends Application {

    @Override
    public void start(Stage stage) {
        AdminDashboard dashboard = new AdminDashboard();

        Scene scene = new Scene(dashboard, 900, 600);

        stage.setTitle("UniShuttle - Admin Dashboard");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}