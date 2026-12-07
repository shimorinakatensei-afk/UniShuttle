package com.unishuttle.client;

import com.unishuttle.model.BusPosition;
import com.unishuttle.model.Route;
import com.unishuttle.model.Stop;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


public class MapCanvas extends Canvas {

    private static final double MARGIN = 30;        // empty space around the map, in pixels
    private static final double STOP_RADIUS = 5;
    private static final double BUS_RADIUS = 8;

    private static final Color BACKGROUND = Color.web("#f4f1ea");
    private static final Color STOP_COLOR = Color.web("#333333");
    private static final Color BUS_ONLINE = Color.web("#1f6feb");
    private static final Color BUS_OFFLINE = Color.GRAY;
    private static final Color[] ROUTE_COLORS = {
            Color.web("#d1495b"), Color.web("#2a9d8f"), Color.web("#e9a03b"), Color.web("#7b5ea7")
    };

    // routeId -> the route's points, each point is {lat, lon}
    private final Map<Integer, List<double[]>> routes = new LinkedHashMap<>();
    private final List<Stop> stops = new ArrayList<>();
    // busId -> latest known position
    private final Map<Integer, BusPosition> buses = new HashMap<>();
    // buses the server reported as offline
    private final Set<Integer> offlineBuses = new HashSet<>();

    // The area of the world that is shown, computed from the routes and stops
    private double minLat, maxLat, minLon, maxLon;

    public MapCanvas() {
        this(600, 400);
    }

    public MapCanvas(double width, double height) {
        super(width, height);
        // Redraw whenever the canvas changes size
        widthProperty().addListener((obs, oldValue, newValue) -> redraw());
        heightProperty().addListener((obs, oldValue, newValue) -> redraw());
        redraw();
    }

    /** Draws each route as a line through its stops, and shows all their stops. */
    public void setRoutes(List<Route> newRoutes) {
        routes.clear();
        Map<Integer, Stop> allStops = new LinkedHashMap<>();   // by id, so a shared stop is drawn once

        for (Route route : newRoutes) {
            List<double[]> points = new ArrayList<>();
            for (Stop stop : route.getStops()) {
                points.add(new double[]{stop.getLatitude(), stop.getLongitude()});
                allStops.put(stop.getId(), stop);
            }
            routes.put(route.getId(), points);
        }

        stops.clear();
        stops.addAll(allStops.values());
        redraw();
    }

    /** The buses that are not offline, for the arrival-time list. */
    public List<BusPosition> getOnlineBuses() {
        List<BusPosition> online = new ArrayList<>();
        for (BusPosition bus : buses.values()) {
            if (!offlineBuses.contains(bus.getBusId()) && !bus.isOffline()) {
                online.add(bus);
            }
        }
        return online;
    }

    public void setStops(List<Stop> newStops) {
        stops.clear();
        stops.addAll(newStops);
        redraw();
    }

    public void updateBus(BusPosition position) {
        buses.put(position.getBusId(), position);
        offlineBuses.remove(position.getBusId());
        redraw();
    }

    public void markOffline(int busId) {
        offlineBuses.add(busId);
        redraw();
    }


    public void redraw() {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();

        g.setFill(BACKGROUND);
        g.fillRect(0, 0, w, h);

        if (!computeBounds()) {
            g.setFill(Color.GRAY);
            g.fillText("No map data yet", MARGIN, MARGIN);
            return;
        }

        drawRoutes(g);
        drawStops(g);
        drawBuses(g);
    }

    private void drawRoutes(GraphicsContext g) {
        g.setLineWidth(3);
        int colorIndex = 0;
        for (List<double[]> points : routes.values()) {
            g.setStroke(ROUTE_COLORS[colorIndex % ROUTE_COLORS.length]);
            colorIndex++;
            for (int i = 1; i < points.size(); i++) {
                double[] a = toPixel(points.get(i - 1)[0], points.get(i - 1)[1]);
                double[] b = toPixel(points.get(i)[0], points.get(i)[1]);
                g.strokeLine(a[0], a[1], b[0], b[1]);
            }
        }
    }

    private void drawStops(GraphicsContext g) {
        for (Stop stop : stops) {
            double[] p = toPixel(stop.getLatitude(), stop.getLongitude());
            g.setFill(Color.WHITE);
            g.fillOval(p[0] - STOP_RADIUS, p[1] - STOP_RADIUS, STOP_RADIUS * 2, STOP_RADIUS * 2);
            g.setStroke(STOP_COLOR);
            g.setLineWidth(2);
            g.strokeOval(p[0] - STOP_RADIUS, p[1] - STOP_RADIUS, STOP_RADIUS * 2, STOP_RADIUS * 2);
            g.setFill(STOP_COLOR);
            g.fillText(stop.getName(), p[0] + STOP_RADIUS + 3, p[1] - STOP_RADIUS);
        }
    }

    private void drawBuses(GraphicsContext g) {
        for (BusPosition bus : buses.values()) {
            double[] p = toPixel(bus.getLatitude(), bus.getLongitude());
            boolean offline = offlineBuses.contains(bus.getBusId()) || bus.isOffline();
            g.setFill(offline ? BUS_OFFLINE : BUS_ONLINE);
            g.fillOval(p[0] - BUS_RADIUS, p[1] - BUS_RADIUS, BUS_RADIUS * 2, BUS_RADIUS * 2);
            g.setFill(Color.BLACK);
            g.fillText("Bus " + bus.getBusId(), p[0] + BUS_RADIUS + 3, p[1] + BUS_RADIUS + 10);
        }
    }

   
    private boolean computeBounds() {
        List<double[]> all = new ArrayList<>();
        for (List<double[]> points : routes.values()) {
            all.addAll(points);
        }
        for (Stop stop : stops) {
            all.add(new double[]{stop.getLatitude(), stop.getLongitude()});
        }
        if (all.isEmpty()) {
            for (BusPosition bus : buses.values()) {
                all.add(new double[]{bus.getLatitude(), bus.getLongitude()});
            }
        }
        if (all.isEmpty()) {
            return false;
        }

        minLat = Double.MAX_VALUE;
        maxLat = -Double.MAX_VALUE;
        minLon = Double.MAX_VALUE;
        maxLon = -Double.MAX_VALUE;
        for (double[] point : all) {
            minLat = Math.min(minLat, point[0]);
            maxLat = Math.max(maxLat, point[0]);
            minLon = Math.min(minLon, point[1]);
            maxLon = Math.max(maxLon, point[1]);
        }
        return true;
    }

    /** Turns a (lat, lon) into an (x, y) pixel on this canvas. */
    double[] toPixel(double lat, double lon) {
        return toPixel(lat, lon, minLat, maxLat, minLon, maxLon, getWidth(), getHeight());
    }

    static double[] toPixel(double lat, double lon,
                            double minLat, double maxLat, double minLon, double maxLon,
                            double width, double height) {
        double lonFactor = Math.cos(Math.toRadians((minLat + maxLat) / 2));

        double spanX = (maxLon - minLon) * lonFactor;
        double spanY = maxLat - minLat;
        // Avoid dividing by zero when everything is on one point or one line
        if (spanX < 1e-9) spanX = 1e-9;
        if (spanY < 1e-9) spanY = 1e-9;

        double usableW = Math.max(1, width - 2 * MARGIN);
        double usableH = Math.max(1, height - 2 * MARGIN);
        double scale = Math.min(usableW / spanX, usableH / spanY);

        // Centre the map in the free space
        double offsetX = MARGIN + (usableW - spanX * scale) / 2;
        double offsetY = MARGIN + (usableH - spanY * scale) / 2;

        double x = offsetX + (lon - minLon) * lonFactor * scale;
        double y = offsetY + (maxLat - lat) * scale;   // flipped
        return new double[]{x, y};
    }

    @Override
    public boolean isResizable() {
        return true;
    }

    @Override
    public double prefWidth(double height) {
        return getWidth();
    }

    @Override
    public double prefHeight(double width) {
        return getHeight();
    }

    @Override
    public double minWidth(double height) {
        return 100;
    }

    @Override
    public double minHeight(double width) {
        return 100;
    }

    @Override
    public double maxWidth(double height) {
        return Double.MAX_VALUE;
    }

    @Override
    public double maxHeight(double width) {
        return Double.MAX_VALUE;
    }

    @Override
    public void resize(double width, double height) {
        setWidth(width);
        setHeight(height);
    }
}
