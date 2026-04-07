package com.example.demo2;

import javafx.animation.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.*;
import java.util.Stack;

public class GomokuGameFX extends Application {

    private static final int c1 = 30; // Cell size (also distance between intersections)
    private static final int b1 = 20; // Board size
    private static final int TIME_LIMIT_SECONDS = 30; // Time limit per turn
    private Game g1; // Game logic instance
    private GraphicsContext g2; // Canvas graphics context
    private int h1 = -1, h2 = -1; // Hovered intersection coordinates
    private int i1 = -1, i2 = -1; // Invalid move coordinates for animation
    private Timeline i3; // Animation for invalid move indication
    private Label l1, l2, l3, l4; // UI labels for game info
    private Label lTime1, lTime2; // UI labels for player timers
    private Stage p1; // Primary stage (window)
    private Timeline cpt; // Timer for the current player's turn
    private double p1t; // Time remaining for player 1 (Black) in seconds
    private double p2t; // Time remaining for player 2 (White) in seconds

    @Override
    public void start(Stage primarystage) {
        this.p1 = primarystage;
        g1 = new Game(b1); // Initialize game logic
        BorderPane root = new BorderPane();
        Canvas canvas = new Canvas(c1 * b1, c1 * b1);
        g2 = canvas.getGraphicsContext2D();
        //Menu
        MenuBar menubar = new MenuBar();
        Menu gamemenu = new Menu("Game");
        MenuItem newgameitem = new MenuItem("New Game");
        MenuItem savegameitem = new MenuItem("Save Game");
        MenuItem loadgameitem = new MenuItem("Load Game");
        MenuItem exititem = new MenuItem("Exit");
        gamemenu.getItems().addAll(newgameitem, savegameitem, loadgameitem, new SeparatorMenuItem(), exititem);
        Menu editmenu = new Menu("Edit");
        MenuItem undoitem = new MenuItem("Undo");
        MenuItem redoitem = new MenuItem("Redo");
        editmenu.getItems().addAll(undoitem, redoitem);
        menubar.getMenus().addAll(gamemenu, editmenu);
        root.setTop(menubar);
        //nfo Panel
        VBox infopanel = new VBox(10);
        infopanel.setPadding(new Insets(10)); // Increased padding
        //Game Stats
        HBox statsbox = new HBox(20); // Increased spacing
        l1 = new Label("Current Player: Black");
        l2 = new Label("Moves: 0");
        l3 = new Label("Black Max: 0");
        l4 = new Label("White Max: 0");
        statsbox.getChildren().addAll(l1, l2, l3, l4);
        //Timers
        HBox timerbox = new HBox(20); // Increased spacing
        lTime1 = new Label("Black Time: " + TIME_LIMIT_SECONDS + "s");
        lTime2 = new Label("White Time: " + TIME_LIMIT_SECONDS + "s");
        timerbox.getChildren().addAll(lTime1, lTime2);
        infopanel.getChildren().addAll(statsbox, timerbox);
        root.setBottom(infopanel);
        StackPane centerpane = new StackPane(canvas);
        root.setCenter(centerpane);
        //Handlers
        canvas.setOnMouseMoved(e -> handleMouseMoved(e.getX(), e.getY()));
        canvas.setOnMouseClicked(e -> handleMouseClicked(e.getX(), e.getY()));
        canvas.setOnMouseExited(e -> handleMouseExited()); // Clear hover when mouse leaves canvas
        newgameitem.setOnAction(e -> resetgame());
        exititem.setOnAction(e -> {
            stopTimer(); // Stop timer before closing
            p1.close();
        });
        savegameitem.setOnAction(e -> savegame());
        loadgameitem.setOnAction(e -> loadgame());
        undoitem.setOnAction(e -> handleUndo());
        redoitem.setOnAction(e -> handleRedo());
        //Setup
        resetgame(); // Initialize game state, timers, and draw board
        Scene scene = new Scene(root, c1 * b1, c1 * b1 + 100); // Adjusted height for info panel
        p1.setTitle("Gomoku Game 五目並べ 五子棋");
        p1.setScene(scene);
        p1.setOnCloseRequest(e -> stopTimer()); // Ensure timer stops if window is closed
        p1.show();
    }
    private void handleMouseMoved(double x, double y) {
        int newx = Math.round((float) (x - c1 / 2.0) / c1);
        int newy = Math.round((float) (y - c1 / 2.0) / c1);

        if (newx >= 0 && newx < b1 && newy >= 0 && newy < b1) {
            if (newx != h1 || newy != h2) {
                h1 = newx;
                h2 = newy;
                drawboard();
            }
        } else {
            handleMouseExited(); // Treat moving outside grid same as exiting
        }
    }

    private void handleMouseExited() {
        if (h1 != -1 || h2 != -1) { // Only redraw if hover state changes
            h1 = h2 = -1;
            drawboard();
        }
    }

    private void handleMouseClicked(double x, double y) {
        if (g1.isgameover()) return;

        int cellx = Math.round((float) (x - c1 / 2.0) / c1);
        int celly = Math.round((float) (y - c1 / 2.0) / c1);

        if (!g1.isvalidposition(cellx, celly) || g1.getpieceat(cellx, celly) != 0) {
            showinvalidmove(cellx, celly);
            return;
        }
        // Valid move attempt
        stopTimer(); // Stop the timer for the current player
        makemove(cellx, celly);
    }

    private void handleUndo() {
        stopTimer(); // Stop timer before undo
        if (g1.undo()) {
            drawboardwithanimations();
            updateinfo();
            resetAndStartTimer(); // Reset and start timer for the now-current player
        }
    }

    private void handleRedo() {
        stopTimer(); // Stop timer before redo
        if (g1.redo()) {
            drawboardwithanimations();
            updateinfo();
            if (g1.isgameover()) {
                showgameoveralert(g1.getwinner());
                // Timer remains stopped
            } else {
                resetAndStartTimer(); // Reset and start timer for the now-current player
            }
        }
    }

    private void makemove(int x, int y) {
        int currentPlayerBeforeMove = g1.getcurrentplayer();
        if (g1.move(x, y)) {
            animatestoneplace(x, y, currentPlayerBeforeMove);
            updateinfo(); // Update player labels, move count etc.
            // DO NOT update timer labels here, startPlayerTimer will do it

            if (g1.isgameover()) {
                // Timer already stopped before g1.move()
                showgameoveralert(g1.getwinner());
            } else {
                // Game continues, start timer for the *next* player
                resetAndStartTimer();
            }
        } else {
            // Invalid move (should not happen often due to checks in handleMouseClicked)
            showinvalidmove(x, y);
            // If the move was invalid, the turn didn't change, restart the timer
            resetAndStartTimer();
        }
    }

    private void stopTimer() {
        if (cpt != null) {
            cpt.stop();
            cpt = null; // Release the timeline object
        }
    }

    private void resetAndStartTimer() {
        stopTimer(); // Ensure any previous timer is stopped
        if (g1.isgameover()) return; // Don't start timer if game is over

        int currentPlayer = g1.getcurrentplayer();
        if (currentPlayer == 1) {
            p1t = TIME_LIMIT_SECONDS;
        } else {
            p2t = TIME_LIMIT_SECONDS;
        }
        updateTimerLabels(); // Update display immediately
        startPlayerTimer(); // Start the countdown
    }

    private void startPlayerTimer() {
        stopTimer(); // Ensure no other timer is running
        if (g1.isgameover()) return; // Safety check

        int currentPlayer = g1.getcurrentplayer();
        final double[] timeRef = (currentPlayer == 1) ? new double[]{p1t} : new double[]{p2t};
        final Label timeLabel = (currentPlayer == 1) ? lTime1 : lTime2;
        final String labelPrefix = (currentPlayer == 1) ? "Black Time: " : "White Time: ";

        cpt = new Timeline();
        cpt.setCycleCount(Timeline.INDEFINITE); // Run indefinitely, handle stop condition manually

        KeyFrame frame = new KeyFrame(Duration.seconds(1), e -> {
            timeRef[0]--; // Decrement time
            // Update label on JavaFX Application Thread
            Platform.runLater(() -> {
                timeLabel.setText(String.format("%s%.0fs", labelPrefix, Math.max(0, timeRef[0])));
            });
            // Store back the decremented time
            if (currentPlayer == 1) {
                p1t = timeRef[0];
            } else {
                p2t = timeRef[0];
            }

            if (timeRef[0] <= 0) {
                // Time's up!
                stopTimer(); // Stop this timer
                handleTimeout(); // Handle the timeout action
            }
        });

        cpt.getKeyFrames().add(frame);
        cpt.playFromStart();
    }

    private void handleTimeout() {
        // This check prevents issues if called rapidly or incorrectly
        if (g1.isgameover()) {
            stopTimer();
            return;
        }
        int timedOutPlayer = g1.getcurrentplayer();
        System.out.println("Player " + (timedOutPlayer == 1 ? "Black" : "White") + " ran out of time!");
        Alert timeoutAlert = new Alert(Alert.AlertType.WARNING);
        timeoutAlert.setTitle("Time Out");
        timeoutAlert.setHeaderText("Player " + (timedOutPlayer == 1 ? "Black" : "White") + " ran out of time!");
        timeoutAlert.setContentText("Turn passes to the other player.");
        // Show and don't wait, so the game can continue quickly
        timeoutAlert.show();
        // Auto-close the alert after a short period
        Timeline alertTimer = new Timeline(new KeyFrame(Duration.seconds(2.5), ae -> timeoutAlert.close()));
        alertTimer.setCycleCount(1);
        alertTimer.play();
        // Switch turn in the game logic
        g1.switchPlayerTurn(); // Use the new method in gomokugame
        // Update UI
        updateinfo(); // Update current player label, etc.
        // updateTimerLabels(); // No need to update labels here, resetAndStartTimer will do it
        // Reset and start timer for the *new* current player
        resetAndStartTimer();
    }

    private void updateTimerLabels() {
        // Ensure updates happen on the JavaFX Application Thread
        Platform.runLater(() -> {
            lTime1.setText(String.format("Black Time: %.0fs", Math.max(0, p1t)));
            lTime2.setText(String.format("White Time: %.0fs", Math.max(0, p2t)));
        });
    }
    //UI
    private void drawboard() {
        g2.clearRect(0, 0, c1 * b1, c1 * b1);
        // Draw board background
        g2.setFill(Color.rgb(240, 217, 181)); // Light wood color
        g2.fillRect(0, 0, c1 * b1, c1 * b1);
        // Draw grid lines
        g2.setStroke(Color.BLACK);
        g2.setLineWidth(1);
        double offset = c1 / 2.0;
        double maxCoord = c1 * (b1 - 1) + offset;
        for (int i = 0; i < b1; i++) {
            double pos = i * c1 + offset;
            g2.strokeLine(pos, offset, pos, maxCoord); // Vertical
            g2.strokeLine(offset, pos, maxCoord, pos); // Horizontal
        }
        // Draw star points
        g2.setFill(Color.BLACK);
        // Draw hover indicator
        if (!g1.isgameover() && h1 != -1 && h2 != -1 && g1.getpieceat(h1, h2) == 0) {
            Color hovercolor = (g1.getcurrentplayer() == 1) ? Color.rgb(0, 0, 0, 0.3) : Color.rgb(255, 255, 255, 0.5);
            g2.setFill(hovercolor);
            double radius = c1 * 0.4;
            double hoverX = h1 * c1 + offset;
            double hoverY = h2 * c1 + offset;
            g2.fillOval(hoverX - radius, hoverY - radius, radius * 2, radius * 2);
            if (g1.getcurrentplayer() == 2) {
                g2.setStroke(Color.rgb(0, 0, 0, 0.5));
                g2.strokeOval(hoverX - radius, hoverY - radius, radius * 2, radius * 2);
            }
        }
        // Draw placed stones
        int[][] board = g1.getboard();
        for (int i = 0; i < b1; i++) {
            for (int j = 0; j < b1; j++) {
                if (board[i][j] != 0) {
                    drawstone(i, j, board[i][j], 1.0);
                }
            }
        }
        // Draw invalid move indicator
        if (i1 != -1 && i2 != -1) {
            g2.setStroke(Color.RED);
            g2.setLineWidth(2);
            double radius = c1 * 0.4;
            double invalidX = i1 * c1 + offset;
            double invalidY = i2 * c1 + offset;
            g2.strokeLine(invalidX - radius, invalidY - radius, invalidX + radius, invalidY + radius);
            g2.strokeLine(invalidX - radius, invalidY + radius, invalidX + radius, invalidY - radius);
        }
    }

    private void drawstone(int x, int y, int player, double opacity) {
        double offset = c1 / 2.0;
        double centerx = x * c1 + offset;
        double centery = y * c1 + offset;
        double radius = c1 * 0.45;
        if (player == 1) { // Black
            g2.setFill(Color.rgb(0, 0, 0, opacity));
            g2.fillOval(centerx - radius, centery - radius, radius * 2, radius * 2);
        } else if (player == 2) { // White
            g2.setFill(Color.rgb(255, 255, 255, opacity));
            g2.fillOval(centerx - radius, centery - radius, radius * 2, radius * 2);
            g2.setStroke(Color.rgb(0, 0, 0, opacity));
            g2.setLineWidth(1);
            g2.strokeOval(centerx - radius, centery - radius, radius * 2, radius * 2);
        }
    }

    private void drawboardwithanimations() {
        drawboard(); // Simple redraw for now
    }

    private void animatestoneplace(int x, int y, int player) {
        // Simple fade-in animation
        Timeline fadein = new Timeline();
        int steps = 5;
        for (int i = 0; i < steps; i++) {
            final double opacity = (i + 1.0) / steps;
            KeyFrame kf = new KeyFrame(
                    Duration.millis(i * 30),
                    e -> {
                        // Temporarily draw board without hover/invalid indicators during animation frame
                        int tempH1 = h1, tempH2 = h2, tempI1 = i1, tempI2 = i2;
                        h1 = h2 = i1 = i2 = -1; // Disable indicators
                        drawboard(); // Redraw base board
                        h1 = tempH1; h2 = tempH2; i1 = tempI1; i2 = tempI2; // Restore indicators state
                        drawstone(x, y, player, opacity); // Draw animating stone
                    }
            );
            fadein.getKeyFrames().add(kf);
        }
        // Ensure final state is drawn correctly after animation
        fadein.getKeyFrames().add(new KeyFrame(Duration.millis(steps * 30), e -> drawboard()));
        fadein.play();
    }

    private void updateinfo() {
        // Ensure updates happen on the JavaFX Application Thread
        Platform.runLater(() -> {
            if (g1.isgameover()) {
                l1.setText("Game Over!");
            } else {
                l1.setText("Current Player: " + (g1.getcurrentplayer() == 1 ? "Black" : "White"));
            }
            l2.setText("Moves: " + g1.getmovecount());
            l3.setText("Black Max: " + g1.getmaxplayer1row());
            l4.setText("White Max: " + g1.getmaxplayer2row());
            // Timer labels are updated separately by updateTimerLabels() or startPlayerTimer()
        });
    }

    private void showinvalidmove(int x, int y) {
        if (x >= 0 && x < b1 && y >= 0 && y < b1) {
            i1 = x;
            i2 = y;
            if (i3 != null) i3.stop();
            i3 = new Timeline(
                    new KeyFrame(Duration.millis(1), e -> drawboard()), // Draw with indicator
                    new KeyFrame(Duration.millis(500), e -> { // Schedule removal
                        i1 = i2 = -1;
                        drawboard(); // Redraw without indicator
                    })
            );
            i3.setCycleCount(1);
            i3.play();
        } else {
            System.out.println("Clicked outside board intersections.");
        }
    }

    private void showgameoveralert(int winnerplayer) {
        stopTimer(); // Make sure timer is stopped when game ends
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Game Over");
        String winnertext = (winnerplayer == 0) ? "Draw" : ("Winner: " + (winnerplayer == 1 ? "Black" : "White"));
        alert.setHeaderText(winnertext);
        alert.setContentText(winnerplayer == 0 ? "The board is full!" : "Congratulations!");
        alert.showAndWait(); // Wait for user to close the alert
        updateinfo(); // Update UI to show "Game Over!"
        updateTimerLabels(); // Update timer display (will show last times)
    }

    private void resetgame() {
        stopTimer(); // Stop any running timer
        g1.reset();
        h1 = h2 = -1;
        i1 = i2 = -1;
        if (i3 != null) i3.stop();
        p1t = TIME_LIMIT_SECONDS; // Reset time
        p2t = TIME_LIMIT_SECONDS;
        drawboard();
        updateinfo();
        updateTimerLabels(); // Set initial timer display
        startPlayerTimer(); // Start timer for the first player (Black)
    }
    //SL
    private void savegame() {
        stopTimer(); // Stop timer while saving
        FileChooser filechooser = new FileChooser();
        filechooser.setTitle("Save Game");
        filechooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Gomoku Save Files (*.gomoku)", "*.gomoku")
        );
        File file = filechooser.showSaveDialog(p1);

        if (file != null) {
            String filepath = file.getAbsolutePath();
            if (!filepath.toLowerCase().endsWith(".gomoku")) {
                file = new File(filepath + ".gomoku");
            }
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
                GameState state = g1.getgamestate();
                // Note: Timer state is NOT saved. It will reset on load.
                out.writeObject(state);
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Game Saved");
                alert.setHeaderText("Game saved successfully to " + file.getName());
                alert.showAndWait();
            } catch (IOException e) {
                showerroralert("Error saving game: " + e.getMessage());
            }
        }
    }

    private void loadgame() {
        stopTimer(); // Stop timer while loading
        FileChooser filechooser = new FileChooser();
        filechooser.setTitle("Load Game");
        filechooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Gomoku Save Files (*.gomoku)", "*.gomoku")
        );
        File file = filechooser.showOpenDialog(p1);
        if (file != null) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
                GameState state = (GameState) in.readObject();
                if (state.b5 != b1) {
                    throw new IOException("Save file has incorrect board size (" + state.b5 + "). Expected " + b1 + ".");
                }
                g1 = new Game(b1); // Create a new game instance
                g1.loadgamestate(state); // Load the state
                // Reset timer state regardless of saved game
                p1t = TIME_LIMIT_SECONDS;
                p2t = TIME_LIMIT_SECONDS;
                drawboard();
                updateinfo();
                updateTimerLabels(); // Show reset timers
                if (g1.isgameover()) {
                    showgameoveralert(g1.getwinner()); // Show winner if loaded game was over
                } else {
                    // Loaded game is ongoing, start timer for the current player
                    startPlayerTimer();
                }
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Game Loaded");
                alert.setHeaderText("Game loaded successfully from " + file.getName());
                alert.showAndWait();
            } catch (IOException | ClassNotFoundException | ClassCastException e) {
                showerroralert("Error loading game: " + e.getMessage());
                resetgame(); // Reset to a clean state on error
            }
        } else {
            // If user cancelled load, restart timer if game was ongoing
            if (!g1.isgameover()) {
                startPlayerTimer();
            }
        }
    }

    private void showerroralert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("An error occurred");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

class Game {
    private int[][] b2; // Board
    private int c2; // Current player (1 or 2)
    private boolean g3; // Game over flag
    private int w1; // Winner
    private int b3; // Board size
    private int m1; // Move count
    private int m2, m3; // Max consecutive stones for players
    private Stack<int[]> u1 = new Stack<>(); // Undo stack
    private Stack<int[]> r1 = new Stack<>(); // Redo stack

    public Game(int size) {
        if (size < 5 || size > 25) throw new IllegalArgumentException("Board size must be between 5 and 25.");
        b3 = size;
        b2 = new int[b3][b3];
        reset();
    }

    public void reset() {
        for (int i = 0; i < b3; i++)
            for (int j = 0; j < b3; j++)
                b2[i][j] = 0;
        c2 = 1; // Black starts
        g3 = false;
        w1 = 0;
        m1 = 0;
        m2 = m3 = 0;
        u1.clear();
        r1.clear();
    }

    public boolean move(int x, int y) {
        if (g3 || !isvalidposition(x, y) || b2[x][y] != 0) return false;

        b2[x][y] = c2;
        u1.push(new int[]{x, y, c2});
        r1.clear();
        m1++;
        updatemaxrows(x, y);

        if (checkwin(x, y)) {
            g3 = true;
            w1 = c2;
        } else if (m1 == b3 * b3) {
            g3 = true;
            w1 = 0; // Draw
        }

        if (!g3) {
            // Switch player *only if* game is not over
            switchPlayerTurn(); // Use the dedicated method
        }
        return true;
    }

    public void switchPlayerTurn() {
        if (!g3) { // Only switch if game is not over
            c2 = 3 - c2;
        }
    }


    private void updatemaxrows(int x, int y) {
        int player = b2[x][y];
        if (player == 0) return;
        int max = calculatemaxrowat(x, y, player);
        if (player == 1) m2 = Math.max(m2, max);
        else m3 = Math.max(m3, max);
    }

    private int calculatemaxrowat(int x, int y, int player) {
        if (!isvalidposition(x,y) || b2[x][y] != player) return 0;
        int max = 0;
        int[][][] dirs = { {{0, 1}, {0, -1}}, {{1, 0}, {-1, 0}}, {{1, 1}, {-1, -1}}, {{1, -1}, {-1, 1}} };
        for (int[][] pair : dirs) {
            int count = 1;
            for (int[] d : pair) {
                for (int i = 1; i < 5; i++) {
                    int nx = x + d[0] * i, ny = y + d[1] * i;
                    if (!isvalidposition(nx, ny) || b2[nx][ny] != player) break;
                    count++;
                }
            }
            max = Math.max(max, count);
        }
        return max;
    }

    public boolean undo() {
        if (u1.isEmpty()) return false;
        int[] move = u1.pop();
        int x = move[0], y = move[1], playerWhoMoved = move[2];
        b2[x][y] = 0;
        r1.push(move);
        c2 = playerWhoMoved; // Restore player turn
        m1--;
        if (g3) { // If game was over, it might not be anymore
            g3 = false;
            w1 = 0;
        }
        recalculateallmaxrows();
        return true;
    }

    public boolean redo() {
        if (r1.isEmpty()) return false;
        int[] move = r1.pop();
        int x = move[0], y = move[1], playerWhoMoved = move[2];
        b2[x][y] = playerWhoMoved;
        u1.push(move);
        m1++;
        // Check win/draw state after redo
        if (checkwin(x, y)) {
            g3 = true;
            w1 = playerWhoMoved;
        } else if (m1 == b3 * b3) {
            g3 = true;
            w1 = 0;
        }
        // Switch player *if* game is not over after redo
        if (!g3) {
            switchPlayerTurn(); // Switch to the other player
        }
        recalculateallmaxrows();
        return true;
    }

    private void recalculateallmaxrows() {
        m2 = 0; m3 = 0;
        for (int i = 0; i < b3; i++) {
            for (int j = 0; j < b3; j++) {
                if (b2[i][j] == 1) m2 = Math.max(m2, calculatemaxrowat(i, j, 1));
                else if (b2[i][j] == 2) m3 = Math.max(m3, calculatemaxrowat(i, j, 2));
            }
        }
    }

    public boolean checkwin(int x, int y) {
        int player = b2[x][y];
        if (player == 0) return false;
        int[][][] dirs = { {{0, 1}, {0, -1}}, {{1, 0}, {-1, 0}}, {{1, 1}, {-1, -1}}, {{1, -1}, {-1, 1}} };
        for (int[][] pair : dirs) {
            int count = 1;
            for (int[] d : pair) {
                for (int i = 1; i < 5; i++) {
                    int nx = x + d[0] * i, ny = y + d[1] * i;
                    if (!isvalidposition(nx, ny) || b2[nx][ny] != player) break;
                    count++;
                }
            }
            if (count >= 5) return true;
        }
        return false;
    }

    public boolean isvalidposition(int x, int y) {
        return x >= 0 && x < b3 && y >= 0 && y < b3;
    }

    public int getpieceat(int x, int y) {
        if (!isvalidposition(x, y)) return -1;
        return b2[x][y];
    }

    public GameState getgamestate() {
        Stack<int[]> clonedUndo = new Stack<>(); clonedUndo.addAll(u1);
        Stack<int[]> clonedRedo = new Stack<>(); clonedRedo.addAll(r1);
        int[][] clonedBoard = new int[b3][];
        for(int i = 0; i < b3; i++) clonedBoard[i] = b2[i].clone();
        return new GameState(clonedBoard, c2, g3, w1, b3, m1, m2, m3, clonedUndo, clonedRedo);
    }

    public void loadgamestate(GameState state) {
        this.b3 = state.b5;
        this.b2 = new int[b3][];
        for(int i = 0; i < b3; i++) {
            if (state.b4 != null && i < state.b4.length && state.b4[i] != null) {
                this.b2[i] = state.b4[i].clone();
            } else {
                this.b2[i] = new int[this.b3]; // Initialize empty row on error
                System.err.println("Warning: Incomplete board data loaded for row " + i);
            }
        }
        this.c2 = state.c3;
        this.g3 = state.g4;
        this.w1 = state.w2;
        this.m1 = state.m4;
        this.m2 = state.m5;
        this.m3 = state.m6;
        this.u1 = new Stack<>(); if (state.u2 != null) this.u1.addAll(state.u2);
        this.r1 = new Stack<>(); if (state.r2 != null) this.r1.addAll(state.r2);
        recalculateallmaxrows(); // Ensure max rows are correct after load
    }

    public int[][] getboard() { return b2; }
    public int getcurrentplayer() { return c2; }
    public boolean isgameover() { return g3; }
    public int getwinner() { return w1; }
    public int getmovecount() { return m1; }
    public int getmaxplayer1row() { return m2; }
    public int getmaxplayer2row() { return m3; }
}

class GameState implements Serializable {
    private static final long s1 = 1L; // serialVersionUID
    public int[][] b4; // board
    public int c3; // currentPlayer
    public boolean g4; // gameOver
    public int w2; // winner
    public int b5; // boardSize
    public int m4; // moveCount
    public int m5, m6; // maxPlayer1Row, maxPlayer2Row
    public Stack<int[]> u2; // undoStack
    public Stack<int[]> r2; // redoStack

    public GameState(int[][] board, int currentplayer, boolean gameover, int winner,
                     int boardsize, int movecount, int maxp1row, int maxp2row,
                     Stack<int[]> undostack, Stack<int[]> redostack) {
        this.b4 = board;
        this.c3 = currentplayer;
        this.g4 = gameover;
        this.w2 = winner;
        this.b5 = boardsize;
        this.m4 = movecount;
        this.m5 = maxp1row;
        this.m6 = maxp2row;
        this.u2 = undostack;
        this.r2 = redostack;
    }
}