package com.typingmaster;

import com.typingmaster.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Typing Master Challenge:
 * Complete JavaFX desktop typing tutor and speed challenge game
 * implementing 8 foundational Data Structures & Algorithms.
 */
public class TypingMasterApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        MainWindow mainWindow = new MainWindow(primaryStage);
        Scene scene = new Scene(mainWindow, 1180, 780);

        // Load custom Typing Master CSS
        String css = getClass().getResource("/styles/typingmaster.css").toExternalForm();
        scene.getStylesheets().add(css);

        primaryStage.setTitle("Typing Master Challenge - DSA Edition");
        primaryStage.setMinWidth(1080);
        primaryStage.setMinHeight(700);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
