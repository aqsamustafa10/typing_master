package com.typingmaster.ui;

import javafx.animation.FillTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;

/**
 * Interactive Virtual Keyboard:
 * Replicates the classic Typing Master keyboard training guide.
 * Dynamically highlights the next expected key, flashes green on correct keypress,
 * and flashes red on typos.
 */
public class VirtualKeyboardView extends VBox {

    private static class KeyCap extends StackPane {
        final String labelText;
        final Rectangle bg;
        final Label label;
        final double width;

        KeyCap(String text, double width) {
            this.labelText = text;
            this.width = width;
            this.bg = new Rectangle(width, 42);
            this.bg.setArcWidth(8);
            this.bg.setArcHeight(8);
            this.bg.getStyleClass().add("keycap-bg");

            this.label = new Label(text);
            this.label.getStyleClass().add("keycap-label");

            getChildren().addAll(bg, label);
            setAlignment(Pos.CENTER);
        }

        void setHighlighted(boolean highlighted) {
            if (highlighted) {
                bg.setStyle("-fx-fill: #00d2d3; -fx-stroke: #ffffff; -fx-stroke-width: 2;");
                label.setStyle("-fx-text-fill: #10192d; -fx-font-weight: bold;");
            } else {
                bg.setStyle("");
                label.setStyle("");
            }
        }

        void flash(boolean correct) {
            Color targetColor = correct ? Color.web("#10b981") : Color.web("#ef4444");
            Color baseColor = Color.web("#242f48");

            FillTransition ft = new FillTransition(Duration.millis(250), bg, targetColor, baseColor);
            ft.play();
        }
    }

    private final Map<String, KeyCap> keyMap = new HashMap<>();
    private KeyCap currentlyHighlighted = null;

    public VirtualKeyboardView() {
        setSpacing(6);
        setAlignment(Pos.CENTER);
        setPadding(new Insets(12, 16, 12, 16));
        getStyleClass().add("virtual-keyboard-pane");

        buildKeyboard();
    }

    private void buildKeyboard() {
        // Row 1: Numbers
        String[][] row1 = {
            {"`", "`"}, {"1", "1"}, {"2", "2"}, {"3", "3"}, {"4", "4"},
            {"5", "5"}, {"6", "6"}, {"7", "7"}, {"8", "8"}, {"9", "9"},
            {"0", "0"}, {"-", "-"}, {"=", "="}, {"Backspace", "Backspace"}
        };
        addRow(row1, new double[]{40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 75});

        // Row 2: QWERTY
        String[][] row2 = {
            {"Tab", "Tab"}, {"Q", "Q"}, {"W", "W"}, {"E", "E"}, {"R", "R"},
            {"T", "T"}, {"Y", "Y"}, {"U", "U"}, {"I", "I"}, {"O", "O"},
            {"P", "P"}, {"[", "["}, {"]", "]"}, {"\\", "\\"}
        };
        addRow(row2, new double[]{65, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 50});

        // Row 3: Home Row ASDF
        String[][] row3 = {
            {"Caps", "Caps"}, {"A", "A"}, {"S", "S"}, {"D", "D"}, {"F", "F"},
            {"G", "G"}, {"H", "H"}, {"J", "J"}, {"K", "K"}, {"L", "L"},
            {";", ";"}, {"'", "'"}, {"Enter", "Enter"}
        };
        addRow(row3, new double[]{75, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 70});

        // Row 4: ZXCV
        String[][] row4 = {
            {"Shift", "Shift"}, {"Z", "Z"}, {"X", "X"}, {"C", "C"}, {"V", "V"},
            {"B", "B"}, {"N", "N"}, {"M", "M"}, {",", ","}, {".", "."},
            {"/", "/"}, {"Shift", "Shift_R"}
        };
        addRow(row4, new double[]{95, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 90});

        // Row 5: Spacebar Row
        HBox r5 = new HBox(6);
        r5.setAlignment(Pos.CENTER);
        KeyCap ctrlL = new KeyCap("Ctrl", 65);
        KeyCap altL = new KeyCap("Alt", 55);
        KeyCap space = new KeyCap("Space", 290);
        KeyCap altR = new KeyCap("Alt", 55);
        KeyCap ctrlR = new KeyCap("Ctrl", 65);

        keyMap.put(" ", space);
        keyMap.put("SPACE", space);

        r5.getChildren().addAll(ctrlL, altL, space, altR, ctrlR);
        getChildren().add(r5);
    }

    private void addRow(String[][] keys, double[] widths) {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER);

        for (int i = 0; i < keys.length; i++) {
            String label = keys[i][0];
            String id = keys[i][1];
            double w = (i < widths.length) ? widths[i] : 40;

            KeyCap cap = new KeyCap(label, w);
            row.getChildren().add(cap);

            keyMap.put(id.toUpperCase(), cap);
            if (label.length() == 1) {
                keyMap.put(label.toUpperCase(), cap);
                keyMap.put(label.toLowerCase(), cap);
            }
        }
        getChildren().add(row);
    }

    /**
     * Highlights the target character on the virtual keyboard.
     */
    public void highlightNextKey(char expectedChar) {
        if (currentlyHighlighted != null) {
            currentlyHighlighted.setHighlighted(false);
            currentlyHighlighted = null;
        }

        String key = String.valueOf(expectedChar);
        if (expectedChar == ' ') key = "SPACE";
        else if (expectedChar == '\n') key = "ENTER";
        else if (expectedChar == '\t') key = "TAB";

        KeyCap cap = keyMap.get(key.toUpperCase());
        if (cap != null) {
            cap.setHighlighted(true);
            currentlyHighlighted = cap;
        }
    }

    /**
     * Flashes the typed key green or red.
     */
    public void flashKey(char typedChar, boolean correct) {
        String key = String.valueOf(typedChar);
        if (typedChar == ' ') key = "SPACE";
        else if (typedChar == '\n') key = "ENTER";
        else if (typedChar == '\t') key = "TAB";

        KeyCap cap = keyMap.get(key.toUpperCase());
        if (cap != null) {
            cap.flash(correct);
        }
    }
}

