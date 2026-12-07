package com.unishuttle.client;

import com.unishuttle.model.BusPosition;

public interface PositionListener {

    // Called when the server sends "POS;busId;lat;lon"
    void onPosition(BusPosition position);

    // Called when the server sends "OFFLINE;busId"
    void onOffline(int busId);
}