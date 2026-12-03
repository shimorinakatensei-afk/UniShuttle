package com.unishuttle.client;

import com.unishuttle.model.BusPosition;

// Observer pattern: a class that wants live bus updates implements this
// interface and registers itself with Connection.addListener(...).
//
// Both methods are called on the connection's reader thread, NOT on the
// JavaFX thread. A screen must wrap UI changes in Platform.runLater(...).
public interface PositionListener {

    // Called when the server sends "POS;busId;lat;lon"
    void onPosition(BusPosition position);

    // Called when the server sends "OFFLINE;busId"
    void onOffline(int busId);
}
