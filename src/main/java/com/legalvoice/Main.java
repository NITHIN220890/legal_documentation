package com.legalvoice;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.io.*;

public class Main extends Application {

    private final File recordedFile = new File("recording.wav");
    private final AudioRecorder recorder = new AudioRecorder();

    private boolean recording = false;
    private Button micButton;

    @Override
    public void start(Stage stage) {

        // ===== SMALL DARK BUTTON STYLE =====
        String smallDarkStyle =
                "-fx-font-size:14px;" +
                        "-fx-pref-width:28px;" +
                        "-fx-pref-height:28px;" +
                        "-fx-background-radius:8;" +
                        "-fx-background-color:#2e2e33;" +
                        "-fx-text-fill:#d0d0d0;" +
                        "-fx-cursor:hand;";

        // ===== NEW BUTTON =====
        Button newBtn = new Button("+");
        newBtn.setStyle(smallDarkStyle);

        newBtn.setOnMouseEntered(e ->
                newBtn.setStyle(smallDarkStyle + "-fx-background-color:#3a3a40;"));
        newBtn.setOnMouseExited(e ->
                newBtn.setStyle(smallDarkStyle));

        newBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Create New Document");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Word Document", "*.docx")
            );
            File file = chooser.showSaveDialog(stage);
            if (file != null) {
                try {
                    file.createNewFile();
                    Desktop.getDesktop().open(file);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        // ===== OPEN BUTTON =====
        Button openBtn = new Button("📂");
        openBtn.setStyle(smallDarkStyle);

        openBtn.setOnMouseEntered(e ->
                openBtn.setStyle(smallDarkStyle + "-fx-background-color:#3a3a40;"));
        openBtn.setOnMouseExited(e ->
                openBtn.setStyle(smallDarkStyle));

        openBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Word Documents", "*.docx")
            );
            File file = chooser.showOpenDialog(stage);
            if (file != null) {
                try {
                    Desktop.getDesktop().open(file);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        // ===== MIC BUTTON (DARK PREMIUM STYLE) =====
        micButton = new Button("🎤");
        micButton.setPrefSize(46, 46);
        micButton.setStyle(getReadyStyle());

        micButton.setOnAction(e -> toggleRecording());

        // ===== TOOLBAR =====
        HBox toolbar = new HBox(10, newBtn, openBtn, micButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setStyle(
                "-fx-padding:8;" +
                        "-fx-background-color: rgba(25,25,28,0.95);" +
                        "-fx-background-radius:12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.6), 20, 0.5, 0, 4);"
        );

        StackPane root = new StackPane(toolbar);
        Scene scene = new Scene(root);

        stage.setScene(scene);
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        stage.show();

        // Position top-left
        stage.setX(10);
        stage.setY(10);

        // Drag support
        root.setOnMousePressed(event ->
                root.setUserData(new double[]{event.getSceneX(), event.getSceneY()})
        );

        root.setOnMouseDragged(event -> {
            double[] offset = (double[]) root.getUserData();
            stage.setX(event.getScreenX() - offset[0]);
            stage.setY(event.getScreenY() - offset[1]);
        });

        System.out.println("Dark mode toolbar ready.");
    }

    // =========================
    // RECORDING TOGGLE
    // =========================

    private void toggleRecording() {
        if (!recording) {
            startRecording();
        } else {
            stopRecording();
        }
    }

    private void startRecording() {

        recording = true;

        micButton.setText("●");
        micButton.setStyle(getRecordingStyle());

        try {
            recorder.startRecording(recordedFile);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopRecording() {

        recording = false;
        recorder.stopRecording();

        micButton.setText("⏳");
        micButton.setStyle(getProcessingStyle());

        new Thread(() -> {
            try {
                String text = transcribeWithWhisper(recordedFile);
                if (!text.isEmpty()) {
                    insertIntoWord(text);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            Platform.runLater(() -> {
                micButton.setText("🎤");
                micButton.setStyle(getReadyStyle());
            });

        }).start();
    }

    // =========================
    // WHISPER TRANSCRIPTION
    // =========================

    private String transcribeWithWhisper(File audioFile) throws IOException {

        ProcessBuilder builder = new ProcessBuilder(
                "C:\\whisper\\whisper-cli.exe",
                "-m", "C:\\whisper\\models\\ggml-base-q5_1.bin",
                "-f", audioFile.getAbsolutePath(),
                "-l", "auto",
                "-nt",
                "-bs", "1",
                "-bo", "1",
                "-t", "8"
        );

        builder.directory(new File("C:\\whisper"));
        builder.redirectErrorStream(true);

        Process process = builder.start();

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
        );

        StringBuilder result = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            if (!line.startsWith("whisper_")
                    && !line.startsWith("main:")
                    && !line.startsWith("system_info")
                    && !line.trim().isEmpty()) {
                result.append(line.trim()).append(" ");
            }
        }

        return result.toString().trim();
    }

    // =========================
    // INSERT INTO WORD
    // =========================

    private void insertIntoWord(String text) {
        try {
            String safeText = text.replace("'", "''");

            String command = "powershell.exe -Command " +
                    "\"$word = [Runtime.InteropServices.Marshal]::GetActiveObject('Word.Application'); " +
                    "$word.Selection.TypeText('" + safeText + "');\"";

            new ProcessBuilder("cmd", "/c", command).start();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // STYLE METHODS
    // =========================

    private String getReadyStyle() {
        return "-fx-font-size:18px;" +
                "-fx-background-radius:50em;" +
                "-fx-background-color: linear-gradient(to bottom, #3a3a40, #1f1f23);" +
                "-fx-text-fill:#ffffff;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.7), 12, 0.4, 0, 3);";
    }

    private String getRecordingStyle() {
        return "-fx-font-size:20px;" +
                "-fx-text-fill:white;" +
                "-fx-background-radius:50em;" +
                "-fx-background-color: linear-gradient(to bottom, #ff3b3b, #8b0000);" +
                "-fx-effect: dropshadow(gaussian, rgba(255,0,0,0.8), 20, 0.7, 0, 0);";
    }

    private String getProcessingStyle() {
        return "-fx-font-size:18px;" +
                "-fx-background-radius:50em;" +
                "-fx-background-color: linear-gradient(to bottom, #ffb347, #cc7000);" +
                "-fx-text-fill:white;" +
                "-fx-effect: dropshadow(gaussian, rgba(255,165,0,0.7), 15, 0.6, 0, 0);";
    }

    public static void main(String[] args) {
        launch();
    }
}