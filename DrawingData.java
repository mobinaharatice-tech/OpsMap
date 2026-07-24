package com.opsmap.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.paint.Color;

public class DrawingData implements Serializable {
    private String type;
    private double startX, startY, endX, endY;
    private List<Double> points;
    private String color;
    private String username;
    private double eraserSize;
    private double lineThickness = 2;
    private String mapName;

    // Constructor for simple shapes
    public DrawingData(String type, double startX, double startY, double endX, double endY, Color color, String username) {
        this.type = type;
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.color = color.toString();
        this.username = username;
        this.lineThickness = 2;
    }

    // Constructor for eraser
    public DrawingData(String type, double startX, double startY, double endX, double endY, double eraserSize, String username) {
        this.type = type;
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.eraserSize = eraserSize;
        this.lineThickness = eraserSize;
        this.color = Color.TRANSPARENT.toString();
        this.username = username;
    }

    // Constructor for complex shapes
    public DrawingData(String type, List<Double> points, Color color, String username) {
        this.type = type;
        this.points = new ArrayList<>(points);
        this.color = color.toString();
        this.username = username;
        this.lineThickness = 2;
    }

    // Constructor for map change
    public DrawingData(String type, double startX, double startY, double endX, double endY, String mapName, String username) {
        this.type = type;
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.mapName = mapName;
        this.username = username;
    }

    public void setLineThickness(double thickness) { this.lineThickness = thickness; }
    public double getLineThickness() { return lineThickness; }

    public void setMapName(String mapName) { this.mapName = mapName; }
    public String getMapName() { return mapName; }

    // Getters
    public String getType() { return type; }
    public double getStartX() { return startX; }
    public double getStartY() { return startY; }
    public double getEndX() { return endX; }
    public double getEndY() { return endY; }
    public List<Double> getPoints() { return points; }
    public Color getColor() {
        if (color == null) return Color.BLACK;
        if (color.equals("transparent") || color.equals("TRANSPARENT")) {
            return Color.TRANSPARENT;
        }
        try {
            return Color.valueOf(color);
        } catch (Exception e) {
            return Color.BLACK;
        }
    }
    public String getUsername() { return username; }
    public double getEraserSize() {
        return eraserSize > 0 ? eraserSize : lineThickness;
    }
}