package com.image.imageprocessing.image;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;

import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;

public class DrawMultipleImagesOnCanvas {

    private static DrawMultipleImagesOnCanvas instance;
    private final Queue<ImageData> queue = new LinkedBlockingQueue<>();
    private GraphicsContext gc;
    private boolean isDrawing = false;

    private Scale scale;
    private StackPane root;
    private Canvas canvas;

    // --- New variables for dragging image ---
    private double dragStartX, dragStartY;
    private double offsetX = 0, offsetY = 0;

    // --- New variables for drawing ---
    private boolean drawingEnabled = false;
    private double lastX, lastY;

    private DrawMultipleImagesOnCanvas() {}

    public static DrawMultipleImagesOnCanvas getInstance(){
        if(instance == null){
            instance = new DrawMultipleImagesOnCanvas();
        }
        return instance;
    }

    public void addImageToQueue(ImageData image){
        queue.offer(image);
    }

    public void initialize(int width, int height){
        this.canvas = new Canvas(width, height);
        this.gc = canvas.getGraphicsContext2D();
        this.gc.setImageSmoothing(false);
        this.gc.clearRect(0, 0, width, height);

        // Zoom
        scale = new Scale(1, 1, 0, 0);
        canvas.getTransforms().add(scale);

        // Root container
        root = new StackPane(canvas);

        // --- Mouse controls for drag & drawing ---
        canvas.setOnMousePressed(e -> {
            if (drawingEnabled) {
                lastX = e.getX();
                lastY = e.getY();
            } else if (e.getButton() == MouseButton.PRIMARY) {
                dragStartX = e.getSceneX() - offsetX;
                dragStartY = e.getSceneY() - offsetY;
            }
        });

        canvas.setOnMouseDragged(e -> {
            if (drawingEnabled) {
                gc.setStroke(Color.RED);
                gc.setLineWidth(2);
                gc.strokeLine(lastX, lastY, e.getX(), e.getY());
                lastX = e.getX();
                lastY = e.getY();
            } else if (e.getButton() == MouseButton.PRIMARY) {
                offsetX = e.getSceneX() - dragStartX;
                offsetY = e.getSceneY() - dragStartY;
                root.setTranslateX(offsetX);
                root.setTranslateY(offsetY);
            }
        });

        // Animation loop
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!isDrawing && !queue.isEmpty()) {
                    isDrawing = true;
                    new Thread(() -> {
                        try {
                            drawNextImage();
                        } finally {
                            isDrawing = false;
                        }
                    }).start();
                }
            }
        }.start();
    }

    public Node getView() {
        return root;
    }

    public Canvas getCanvas() {
        return canvas;
    }

    public Scale getScale() {
        return scale;
    }

    public void enableDrawing(boolean enable) {
        this.drawingEnabled = enable;
    }

    private void drawNextImage(){
        ImageData imageData = queue.poll();
        Platform.runLater(() -> {
            if (imageData != null) {
                this.gc.drawImage(
                        SwingFXUtils.toFXImage(imageData.getImage(), null),
                        imageData.getI(),
                        imageData.getJ(),
                        imageData.getX(),
                        imageData.getY()
                );
            }
        });

    }
    /**
     * Clear the canvas and drop any pending queued images.
     * Safe to call from any thread.
     */
    public void clear() {
        // empty the queue (safe on LinkedBlockingQueue)
        queue.clear();

        // run the actual canvas clear on the FX thread
        Platform.runLater(() -> {
            if (canvas != null && gc != null) {
                gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
            }
        });
    }
}