package com.opsmap.client;

import com.opsmap.common.Message;
import com.opsmap.models.DrawingData;
import com.opsmap.models.User;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;

public class MapGUI extends Application {

    private Canvas mapCanvas;
    private Canvas drawingCanvas;
    private GraphicsContext drawingGc;
    private GraphicsContext mapGc;
    private Color currentColor = Color.RED;
    private Client client;
    private String username = System.getProperty("app.username", System.getProperty("test.username", "TestUser"));
    private String userRole = System.getProperty("app.role", "Team Member");
    private double startX, startY;
    private String currentTool = "LINE";
    private double lineThickness = 2;
    private boolean isDrawingFree = false;
    private boolean isErasing = false;
    private List<Double> freeDrawPoints = new ArrayList<>();
    private Label statusBar;
    private ComboBox<String> mapCombo;
    private Image currentMapImage = null;
    private ListView<String> userListView;

    @Override
    public void start(Stage primaryStage) {
        client = new Client();
        if (!client.connect("localhost", 5555)) {
            showError("Cannot connect to server");
            return;
        }

        User user = new User(username, userRole, true);
        client.sendMessage(new Message("LOGIN", user));
        System.out.println("Sent login with role: " + userRole);

        startReceiverThread();

        primaryStage.setTitle("OpsMap - Operations - " + username + " (" + userRole + ")");

        BorderPane root = new BorderPane();

        // Top: Toolbar
        HBox toolbar = new HBox(10);
        toolbar.setStyle("-fx-padding: 10; -fx-background-color: #f0f0f0;");

        // ============ TOOLS ============
        MenuButton toolsMenu = new MenuButton("🛠️ Tools");
        toolsMenu.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold;");

        MenuItem lineItem = new MenuItem("━ Line");
        lineItem.setOnAction(e -> {
            currentTool = "LINE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Line");
            toolsMenu.setText("🛠️ Line");
        });

        MenuItem dottedLineItem = new MenuItem("┅ Dotted Line");
        dottedLineItem.setOnAction(e -> {
            currentTool = "DOTTED_LINE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Dotted Line");
            toolsMenu.setText("🛠️ Dotted Line");
        });

        MenuItem rectItem = new MenuItem("▬ Rectangle");
        rectItem.setOnAction(e -> {
            currentTool = "RECTANGLE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Rectangle");
            toolsMenu.setText("🛠️ Rectangle");
        });

        MenuItem circleItem = new MenuItem("⭕ Circle");
        circleItem.setOnAction(e -> {
            currentTool = "CIRCLE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Circle");
            toolsMenu.setText("🛠️ Circle");
        });

        MenuItem triangleItem = new MenuItem("▲ Triangle");
        triangleItem.setOnAction(e -> {
            currentTool = "TRIANGLE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Triangle");
            toolsMenu.setText("🛠️ Triangle");
        });

        MenuItem squareItem = new MenuItem("⬜ Square");
        squareItem.setOnAction(e -> {
            currentTool = "SQUARE";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Square");
            toolsMenu.setText("🛠️ Square");
        });

        MenuItem starItem = new MenuItem("⭐ Star");
        starItem.setOnAction(e -> {
            currentTool = "STAR";
            isDrawingFree = false;
            isErasing = false;
            statusBar.setText("Tool: Star");
            toolsMenu.setText("🛠️ Star");
        });

        toolsMenu.getItems().addAll(
                lineItem, dottedLineItem,
                new SeparatorMenuItem(),
                rectItem, circleItem, triangleItem, squareItem, starItem
        );
        // ========================================

        // Free Draw button
        Button freeDrawBtn = new Button("✏️ Free Draw");
        freeDrawBtn.setOnAction(e -> {
            currentTool = "FREE_DRAW";
            isDrawingFree = true;
            isErasing = false;
            statusBar.setText("Free Draw: Click and drag to draw freely");
        });

        // Eraser button
        Button eraserBtn = new Button("🧽 Eraser");
        eraserBtn.setOnAction(e -> {
            currentTool = "ERASER";
            isErasing = true;
            isDrawingFree = false;
            statusBar.setText("Eraser: Click and drag to erase drawings (Size: " + (int)lineThickness + ")");
        });

        // Color picker
        Label colorLabel = new Label("Color:");
        ComboBox<String> colorCombo = new ComboBox<>();
        colorCombo.getItems().addAll("Red", "Green", "Blue", "Yellow", "Black", "Purple", "Orange", "Pink");
        colorCombo.setValue("Red");
        colorCombo.setOnAction(e -> {
            switch(colorCombo.getValue()) {
                case "Red": currentColor = Color.RED; break;
                case "Green": currentColor = Color.GREEN; break;
                case "Blue": currentColor = Color.BLUE; break;
                case "Yellow": currentColor = Color.YELLOW; break;
                case "Black": currentColor = Color.BLACK; break;
                case "Purple": currentColor = Color.PURPLE; break;
                case "Orange": currentColor = Color.ORANGE; break;
                case "Pink": currentColor = Color.PINK; break;
            }
        });

        // Line thickness
        Label thicknessLabel = new Label("Size:");
        Slider thicknessSlider = new Slider(1, 30, 2);
        thicknessSlider.setShowTickLabels(true);
        thicknessSlider.setShowTickMarks(true);
        thicknessSlider.setMajorTickUnit(5);
        thicknessSlider.setMinorTickCount(4);
        thicknessSlider.setSnapToTicks(true);
        thicknessSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            lineThickness = newVal.doubleValue();
            if (isErasing) {
                statusBar.setText("Eraser: Click and drag to erase drawings (Size: " + (int)lineThickness + ")");
            }
        });

        // Map selection
        Label mapLabel = new Label("Map:");
        mapCombo = new ComboBox<>();
        mapCombo.getItems().addAll("Grid", "Map 1", "Map 2", "Map 3", "Map 4");
        mapCombo.setValue("Grid");

        // ============ SHAPE GUIDE ============
        MenuButton guideMenu = new MenuButton("📋 Shape Guide");
        guideMenu.setStyle("-fx-background-color: #2c3e50; -fx-font-weight: bold;");
        guideMenu.setTextFill(Color.WHITE);

        MenuItem titleItem = new MenuItem("📋 TACTICAL SHAPE GUIDE");
        titleItem.setStyle("-fx-font-weight: bold; -fx-background-color: #34495e; -fx-text-fill: #f1c40f;");
        titleItem.setDisable(true);

        MenuItem starGuide = new MenuItem("⭐ Star: Our Position / Friendly Base");
        starGuide.setOnAction(e -> statusBar.setText("⭐ Star: Mark your team's current position or headquarters"));

        MenuItem circleGuide = new MenuItem("⭕ Circle: Target / Enemy Position");
        circleGuide.setOnAction(e -> statusBar.setText("⭕ Circle: Mark enemy locations, targets, or threats"));

        MenuItem squareGuide = new MenuItem("⬜ Square: Safe Zone / LZ");
        squareGuide.setOnAction(e -> statusBar.setText("⬜ Square: Designate safe areas, landing zones, or rally points"));

        MenuItem triangleGuide = new MenuItem("▲ Triangle: Backup Force / Support");
        triangleGuide.setOnAction(e -> statusBar.setText("▲ Triangle: Mark backup forces, support units, or reinforcements"));

        MenuItem rectGuide = new MenuItem("▬ Rectangle: Patrol Route");
        rectGuide.setOnAction(e -> statusBar.setText("▬ Rectangle: Define patrol areas, operational boundaries, or movement corridors"));

        guideMenu.getItems().addAll(
                titleItem, new SeparatorMenuItem(),
                starGuide, circleGuide, squareGuide, triangleGuide, rectGuide
        );
        // ==============================================

        // ============ ATTACK ROLES ============
        MenuButton attackRolesMenu = new MenuButton("⚔️ Attack Role");
        attackRolesMenu.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-weight: bold;");
        attackRolesMenu.setTextFill(Color.WHITE);

        MenuItem assaultItem = new MenuItem("🔴 Main Attack Force");
        assaultItem.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
        assaultItem.setOnAction(e -> {
            currentColor = Color.RED;
            statusBar.setText("Role: Assault 🔴 | Main Attack Force");
            attackRolesMenu.setText("⚔️ main force 🔴");
        });

        MenuItem defenderItem = new MenuItem("🔵 Defender");
        defenderItem.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold;");
        defenderItem.setOnAction(e -> {
            currentColor = Color.BLUE;
            statusBar.setText("Role: Defender 🔵");
            attackRolesMenu.setText("⚔️ Defender 🔵");
        });

        MenuItem scoutItem = new MenuItem("🟢 Scout - Reconnaissance");
        scoutItem.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;");
        scoutItem.setOnAction(e -> {
            currentColor = Color.GREEN;
            statusBar.setText("Role: Scout 🟢 | Reconnaissance");
            attackRolesMenu.setText("⚔️ Scout 🟢");
        });

        MenuItem airItem = new MenuItem("🟡 Air Support ");
        airItem.setStyle("-fx-text-fill: #f1c40f; -fx-font-weight: bold;");
        airItem.setOnAction(e -> {
            currentColor = Color.YELLOW;
            statusBar.setText("Role: Air Support 🟡 ");
            attackRolesMenu.setText("⚔️ Air Support 🟡");
        });

        MenuItem medicItem = new MenuItem("⚪ Medic");
        medicItem.setStyle("-fx-text-fill: #ecf0f1; -fx-font-weight: bold;");
        medicItem.setOnAction(e -> {
            currentColor = Color.WHITE;
            statusBar.setText("Role: Medic ⚪");
            attackRolesMenu.setText("⚔️ Medic ⚪");
        });

        MenuItem breacherItem = new MenuItem("🟠 Backup Force");
        breacherItem.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold;");
        breacherItem.setOnAction(e -> {
            currentColor = Color.ORANGE;
            statusBar.setText("Role: Backup Force");
            attackRolesMenu.setText("⚔️ Backup Force 🟠");
        });

        attackRolesMenu.getItems().addAll(
                new MenuItem("⚔️ SELECT ATTACK ROLE") {{
                    setStyle("-fx-font-weight: bold; -fx-background-color: #2c3e50; -fx-text-fill: white;");
                    setDisable(true);
                }},
                new SeparatorMenuItem(),
                assaultItem, defenderItem, scoutItem, airItem, medicItem, breacherItem
        );
        // ==============================================

        Button clearBtn = new Button("🗑️ Clear All");

        toolbar.getChildren().addAll(toolsMenu, freeDrawBtn, eraserBtn, attackRolesMenu,
                colorLabel, colorCombo, thicknessLabel, thicknessSlider,
                mapLabel, mapCombo, guideMenu, clearBtn);


        StackPane canvasPane = new StackPane();


        Canvas mapBackground = new Canvas(800, 600);
        mapGc = mapBackground.getGraphicsContext2D();


        drawingCanvas = new Canvas(800, 600);
        drawingGc = drawingCanvas.getGraphicsContext2D();

        canvasPane.getChildren().addAll(mapBackground, drawingCanvas);
        this.mapCanvas = drawingCanvas;

        // Draw initial grid
        drawGrid(mapGc);

        // ============ UPDATED USER PANEL WITH ROLES ============
        VBox userPanel = new VBox(10);
        userPanel.setStyle("-fx-padding: 10; -fx-background-color: #e0e0e0;");
        userPanel.setPrefWidth(250);

        Label userLabel = new Label("👥 Online Personnel:");
        userLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        userListView = new ListView<>();
        userListView.getItems().add("⏳ Loading users...");


        userListView.getItems().clear();
        userListView.getItems().add(getFormattedUserDisplay(username, userRole, true));

        userPanel.getChildren().addAll(userLabel, userListView);
        // ======================================================


        statusBar = new Label("Tool: Line | Color: Red | Connected as: " + username + " (" + userRole + ")");
        statusBar.setStyle("-fx-padding: 5; -fx-background-color: #d0d0d0;");

        // Map combo action
        mapCombo.setOnAction(e -> {
            String selectedMap = mapCombo.getValue();
            loadMap(selectedMap);


            DrawingData mapChange = new DrawingData("MAP_CHANGE", 0, 0, 0, 0, "", username);
            mapChange.setMapName(selectedMap);
            client.sendMessage(new Message("DRAWING", mapChange));
        });


        root.setTop(toolbar);
        root.setCenter(canvasPane);
        root.setRight(userPanel);
        root.setBottom(statusBar);

        // Drawing events
        drawingCanvas.setOnMousePressed(e -> {
            startX = e.getX();
            startY = e.getY();

            if (isDrawingFree) {
                freeDrawPoints.clear();
                freeDrawPoints.add(startX);
                freeDrawPoints.add(startY);
                drawingGc.setStroke(currentColor);
                drawingGc.setLineWidth(lineThickness);
                drawingGc.beginPath();
                drawingGc.moveTo(startX, startY);
            } else if (isErasing) {
                eraseAt(startX, startY, lineThickness * 2);
            }
        });

        drawingCanvas.setOnMouseDragged(e -> {
            double currentX = e.getX();
            double currentY = e.getY();

            if (isDrawingFree) {
                drawingGc.lineTo(currentX, currentY);
                drawingGc.stroke();
                freeDrawPoints.add(currentX);
                freeDrawPoints.add(currentY);
            } else if (isErasing) {
                eraseLine(startX, startY, currentX, currentY, lineThickness * 2);
                startX = currentX;
                startY = currentY;
            }
        });

        drawingCanvas.setOnMouseReleased(e -> {
            double endX = e.getX();
            double endY = e.getY();

            DrawingData drawing = null;

            if (isDrawingFree) {
                freeDrawPoints.add(endX);
                freeDrawPoints.add(endY);
                drawing = new DrawingData("FREE_DRAW", freeDrawPoints, currentColor, username);
                drawing.setLineThickness(lineThickness);
                statusBar.setText("Free drawing sent to server");
            } else if (isErasing) {
                drawing = new DrawingData("ERASER", startX, startY, endX, endY, lineThickness * 2, username);
                drawing.setLineThickness(lineThickness * 2);
                statusBar.setText("Erased area (Size: " + (int)lineThickness + ")");
            } else {
                drawingGc.setStroke(currentColor);
                drawingGc.setLineWidth(lineThickness);

                if (currentTool.equals("DOTTED_LINE")) {
                    drawingGc.setLineDashes(5, 5);
                } else {
                    drawingGc.setLineDashes(null);
                }

                switch(currentTool) {
                    case "LINE":
                    case "DOTTED_LINE":
                        drawing = new DrawingData(currentTool.equals("DOTTED_LINE") ? "DOTTED_LINE" : "LINE",
                                startX, startY, endX, endY, currentColor, username);
                        drawing.setLineThickness(lineThickness);
                        drawingGc.strokeLine(startX, startY, endX, endY);
                        break;
                    case "RECTANGLE":
                        drawing = new DrawingData("RECT", startX, startY, endX, endY, currentColor, username);
                        drawing.setLineThickness(lineThickness);
                        drawRectangle(drawingGc, startX, startY, endX, endY);
                        break;
                    case "CIRCLE":
                        double radius = Math.sqrt(Math.pow(endX - startX, 2) + Math.pow(endY - startY, 2));
                        drawing = new DrawingData("CIRCLE", startX, startY, endX, endY, currentColor, username);
                        drawing.setLineThickness(lineThickness);
                        drawCircle(drawingGc, startX, startY, radius);
                        break;
                    case "TRIANGLE":
                        drawing = new DrawingData("TRIANGLE", startX, startY, endX, endY, currentColor, username);
                        drawing.setLineThickness(lineThickness);
                        drawTriangle(drawingGc, startX, startY, endX, endY);
                        break;
                    case "SQUARE":
                        double side = Math.max(Math.abs(endX - startX), Math.abs(endY - startY));
                        double squareEndX = startX + (endX > startX ? side : -side);
                        double squareEndY = startY + (endY > startY ? side : -side);
                        drawing = new DrawingData("SQUARE", startX, startY, squareEndX, squareEndY, currentColor, username);
                        drawing.setLineThickness(lineThickness);
                        drawSquare(drawingGc, startX, startY, side);
                        break;
                    case "STAR":
                        drawing = createStar(startX, startY, endX, endY);
                        drawing.setLineThickness(lineThickness);
                        drawStar(drawingGc, drawing.getPoints());
                        break;
                }

                if (drawing != null) {
                    statusBar.setText("Sent " + currentTool.toLowerCase().replace("_", " ") + " to server");
                }
            }

            if (drawing != null) {
                client.sendMessage(new Message("DRAWING", drawing));
            }


            drawingGc.setLineDashes(null);
        });

        clearBtn.setOnAction(e -> {
            drawingGc.clearRect(0, 0, drawingCanvas.getWidth(), drawingCanvas.getHeight());
            statusBar.setText("All drawings cleared");

            DrawingData drawing = new DrawingData("CLEAR", 0, 0, 0, 0, currentColor, username);
            client.sendMessage(new Message("DRAWING", drawing));
        });

        Scene scene = new Scene(root, 1300, 700);
        primaryStage.setScene(scene);
        primaryStage.show();

        primaryStage.setOnCloseRequest(e -> {
            client.disconnect();
        });
    }

    // Map loading
    private void loadMap(String mapName) {
        mapGc.clearRect(0, 0, 800, 600);

        try {
            switch(mapName) {
                case "Grid":
                    drawGrid(mapGc);
                    statusBar.setText("Background: Grid");
                    break;
                case "Map 1":
                    currentMapImage = loadMapImage("map1.jpg");
                    mapGc.drawImage(currentMapImage, 0, 0, 800, 600);
                    statusBar.setText("Background: Map 1");
                    break;
                case "Map 2":
                    currentMapImage = loadMapImage("map2.jpg");
                    mapGc.drawImage(currentMapImage, 0, 0, 800, 600);
                    statusBar.setText("Background: Map 2");
                    break;
                case "Map 3":
                    currentMapImage = loadMapImage("map3.jpg");
                    mapGc.drawImage(currentMapImage, 0, 0, 800, 600);
                    statusBar.setText("Background: Map 3");
                    break;
                case "Map 4":
                    currentMapImage = loadMapImage("map4.jpg");
                    mapGc.drawImage(currentMapImage, 0, 0, 800, 600);
                    statusBar.setText("Background: Map 4");
                    break;

            }
        } catch (Exception e) {
            System.out.println("Error loading map: " + e.getMessage());
            drawGrid(mapGc);
        }
    }

    private Image loadMapImage(String fileName) throws FileNotFoundException {
        String path = "resources/maps/" + fileName;
        return new Image(new FileInputStream(path));
    }

    // Eraser
    private void eraseAt(double x, double y, double size) {
        double halfSize = size / 2;
        drawingGc.clearRect(x - halfSize, y - halfSize, size, size);
    }

    private void eraseLine(double x1, double y1, double x2, double y2, double size) {
        double distance = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));

        if (distance < 5) {
            eraseAt(x1, y1, size);
            return;
        }

        int steps = (int) distance;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double x = x1 + (x2 - x1) * t;
            double y = y1 + (y2 - y1) * t;
            eraseAt(x, y, size);
        }
    }

    // Drawing
    private void drawRectangle(GraphicsContext g, double x1, double y1, double x2, double y2) {
        double width = Math.abs(x2 - x1);
        double height = Math.abs(y2 - y1);
        double startX = Math.min(x1, x2);
        double startY = Math.min(y1, y2);
        g.strokeRect(startX, startY, width, height);
    }

    private void drawCircle(GraphicsContext g, double centerX, double centerY, double radius) {
        g.strokeOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
    }

    private void drawTriangle(GraphicsContext g, double x1, double y1, double x2, double y2) {
        double x3 = x1;
        double y3 = y2;
        g.strokePolygon(new double[]{x1, x2, x3}, new double[]{y1, y1, y3}, 3);
    }

    private void drawSquare(GraphicsContext g, double x, double y, double side) {
        g.strokeRect(x, y, side, side);
    }

    private DrawingData createStar(double x1, double y1, double x2, double y2) {
        List<Double> points = calculateStarPoints(x1, y1, x2, y2);
        return new DrawingData("STAR", points, currentColor, username);
    }

    private List<Double> calculateStarPoints(double x1, double y1, double x2, double y2) {
        List<Double> points = new ArrayList<>();
        double centerX = (x1 + x2) / 2;
        double centerY = (y1 + y2) / 2;
        double radius = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2)) / 2;

        for (int i = 0; i < 5; i++) {
            double angle = 2 * Math.PI * i / 5 - Math.PI / 2;
            points.add(centerX + radius * Math.cos(angle));
            points.add(centerY + radius * Math.sin(angle));
            points.add(centerX + (radius / 2) * Math.cos(angle + Math.PI / 5));
            points.add(centerY + (radius / 2) * Math.sin(angle + Math.PI / 5));
        }
        points.add(points.get(0));
        points.add(points.get(1));
        return points;
    }

    private void drawStar(GraphicsContext g, List<Double> points) {
        double[] xPoints = new double[points.size() / 2];
        double[] yPoints = new double[points.size() / 2];

        for (int i = 0; i < points.size(); i += 2) {
            xPoints[i / 2] = points.get(i);
            yPoints[i / 2] = points.get(i + 1);
        }
        g.strokePolygon(xPoints, yPoints, xPoints.length);
    }

    private void drawFreeDraw(GraphicsContext g, List<Double> points) {
        if (points.size() < 4) return;
        g.beginPath();
        g.moveTo(points.get(0), points.get(1));
        for (int i = 2; i < points.size(); i += 2) {
            g.lineTo(points.get(i), points.get(i + 1));
        }
        g.stroke();
    }

    private void drawGrid(GraphicsContext g) {
        g.setStroke(Color.LIGHTGRAY);
        g.setLineWidth(0.5);
        for (int x = 0; x < 800; x += 50) {
            g.strokeLine(x, 0, x, 600);
        }
        for (int y = 0; y < 600; y += 50) {
            g.strokeLine(0, y, 800, y);
        }
    }

    private void startReceiverThread() {
        Thread receiverThread = new Thread(() -> {
            while (client.isConnected()) {
                Message msg = client.receiveMessage();
                if (msg != null) {
                    handleServerMessage(msg);
                }
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        receiverThread.setDaemon(true);
        receiverThread.start();
    }

    private void handleServerMessage(Message msg) {
        if (msg.getType().equals("DRAWING_BROADCAST")) {
            Platform.runLater(() -> {
                DrawingData drawing = (DrawingData) msg.getData();
                System.out.println("📦 Received drawing type: " + drawing.getType() + " from " + drawing.getUsername());
                if (!drawing.getUsername().equals(username)) {
                    drawReceivedDrawing(drawing);
                }
            });
        } else if (msg.getType().equals("USER_LIST")) {
            Platform.runLater(() -> {
                List<User> userList = (List<User>) msg.getData();
                updateUserList(userList);
            });
        }
    }

    private void drawReceivedDrawing(DrawingData drawing) {
        if (drawing.getType().equals("MAP_CHANGE")) {
            Platform.runLater(() -> {
                String mapName = drawing.getMapName();
                System.out.println("Received map change to: " + mapName);
                if (mapName != null && !mapName.isEmpty()) {
                    mapCombo.setValue(mapName);
                    loadMap(mapName);
                }
            });
            return;
        }

        double thickness = drawing.getLineThickness();
        if (thickness > 0) {
            drawingGc.setLineWidth(thickness);
        } else {
            drawingGc.setLineWidth(2);
        }

        drawingGc.setStroke(drawing.getColor());

        if (drawing.getType().equals("DOTTED_LINE")) {
            drawingGc.setLineDashes(5, 5);
        }

        switch(drawing.getType()) {
            case "LINE":
            case "DOTTED_LINE":
                drawingGc.strokeLine(drawing.getStartX(), drawing.getStartY(),
                        drawing.getEndX(), drawing.getEndY());
                break;
            case "RECT":
                drawRectangle(drawingGc, drawing.getStartX(), drawing.getStartY(),
                        drawing.getEndX(), drawing.getEndY());
                break;
            case "CIRCLE":
                double radius = Math.sqrt(Math.pow(drawing.getEndX() - drawing.getStartX(), 2) +
                        Math.pow(drawing.getEndY() - drawing.getStartY(), 2));
                drawCircle(drawingGc, drawing.getStartX(), drawing.getStartY(), radius);
                break;
            case "TRIANGLE":
                drawTriangle(drawingGc, drawing.getStartX(), drawing.getStartY(),
                        drawing.getEndX(), drawing.getEndY());
                break;
            case "SQUARE":
                double side = Math.abs(drawing.getEndX() - drawing.getStartX());
                drawSquare(drawingGc, drawing.getStartX(), drawing.getStartY(), side);
                break;
            case "STAR":
                if (drawing.getPoints() != null) {
                    drawStar(drawingGc, drawing.getPoints());
                }
                break;
            case "FREE_DRAW":
                if (drawing.getPoints() != null) {
                    drawFreeDraw(drawingGc, drawing.getPoints());
                }
                break;
            case "ERASER":
                double size = drawing.getEraserSize();
                System.out.println("ERASER received - size: " + size + ", thickness: " + drawing.getLineThickness());
                eraseLine(drawing.getStartX(), drawing.getStartY(),
                        drawing.getEndX(), drawing.getEndY(), size);
                break;
            case "CLEAR":
                drawingGc.clearRect(0, 0, drawingCanvas.getWidth(), drawingCanvas.getHeight());
                break;
        }

        drawingGc.setLineDashes(null);
    }

    private void updateUserList(List<User> userList) {
        userListView.getItems().clear();

        // Sort users
        userList.sort((u1, u2) -> {
            int rank1 = getRoleRank(u1.getRole());
            int rank2 = getRoleRank(u2.getRole());
            if (rank1 != rank2) {
                return Integer.compare(rank1, rank2);
            }
            return u1.getUsername().compareToIgnoreCase(u2.getUsername());
        });

        for (User user : userList) {
            String display = getFormattedUserDisplay(
                    user.getUsername(),
                    user.getRole(),
                    user.isOnline()
            );
            userListView.getItems().add(display);
        }

        //  special style for different roles
        userListView.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);

                    // Color code by role
                    if (item.contains("Commander")) {
                        setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
                    } else if (item.contains("Operations Manager")) {
                        setStyle("-fx-text-fill: #2980b9; -fx-font-weight: bold;");
                    } else if (item.contains("Medic")) {
                        setStyle("-fx-text-fill: #27ae60;");
                    } else if (item.contains("Recon")) {
                        setStyle("-fx-text-fill: #8e44ad;");
                    } else {
                        setStyle("-fx-text-fill: #2c3e50;");
                    }

                    // Highlight current user
                    if (item.startsWith(username + " ")) {
                        setStyle(getStyle() + ";-fx-background-color: #fff3cd;");
                    }
                }
            }
        });
    }

    private int getRoleRank(String role) {
        switch (role) {
            case "Commander": return 1;
            case "Operations Manager": return 2;
            case "Medic": return 3;
            case "Recon": return 4;
            case "Team Member": return 5;
            default: return 6;
        }
    }

    private String getFormattedUserDisplay(String username, String role, boolean isOnline) {
        String statusIcon = isOnline ? "🟢" : "⚪";
        String roleIcon = getRoleIcon(role);

        // Special icon for Commander
        if (role.equals("Commander")) {
            roleIcon = "👑";
        }

        return String.format("%s %s %s - %s", statusIcon, roleIcon, username, role);
    }

    private String getRoleIcon(String role) {
        switch (role) {
            case "Commander": return "👑";
            case "Operations Manager": return "⚙️";
            case "Team Member": return "🔹";
            case "Recon": return "🔭";
            case "Medic": return "⚕️";
            default: return "👤";
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}