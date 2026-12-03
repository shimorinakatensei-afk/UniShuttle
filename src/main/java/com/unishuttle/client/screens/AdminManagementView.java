package com.unishuttle.client.screens;

import com.unishuttle.client.connection.AdminDataService;
import javafx.geometry.Insets;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

abstract class AdminManagementView extends VBox {

    protected final AdminDataService service;
    protected final Consumer<AdminDataService.DashboardData> onDataLoaded;
    protected final Consumer<String> onStatusChanged;
    protected final Consumer<Exception> onFailure;

    protected AdminManagementView(
            AdminDataService service,
            Consumer<AdminDataService.DashboardData> onDataLoaded,
            Consumer<String> onStatusChanged,
            Consumer<Exception> onFailure) {

        super(10);
        this.service = service;
        this.onDataLoaded = onDataLoaded;
        this.onStatusChanged = onStatusChanged;
        this.onFailure = onFailure;
        setPadding(new Insets(15));
    }

    protected void runMutation(String progress, String success, AdminDataService.Mutation mutation) {
        service.runMutation(progress, success, mutation,
                onDataLoaded, onStatusChanged, onFailure);
    }

    protected void showError(String title, String message) {
        AdminUiDialogs.showError(title, message);
    }
}
