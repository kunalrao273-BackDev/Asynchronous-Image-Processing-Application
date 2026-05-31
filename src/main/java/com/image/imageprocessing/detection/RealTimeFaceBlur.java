package com.image.imageprocessing.detection;

import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.opencv.videoio.VideoCapture;
import org.opencv.imgcodecs.Imgcodecs;

import javafx.animation.AnimationTimer;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.ByteArrayInputStream;

public class RealTimeFaceBlur {

    private VideoCapture camera;
    private CascadeClassifier faceDetector;
    private AnimationTimer timer;
    private volatile boolean running = false;
    private long lastUpdate = 0;

    // Remember last known face positions
    // So if detection fails for a frame, we reuse last position
    private Rect[] lastKnownFaces = new Rect[0];

    public RealTimeFaceBlur() {
        faceDetector = new CascadeClassifier(
                "src/main/resources/models/haarcascade_frontalface_default.xml"
        );
        if (faceDetector.empty()) {
            System.out.println("Failed to load cascade file");
        }
    }

    public void start(ImageView imageView) {
        camera = new VideoCapture(0);

        if (!camera.isOpened()) {
            System.out.println("Cannot open webcam");
            return;
        }

        running = true;

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!running) return;

                if (now - lastUpdate < 33_000_000) return;
                lastUpdate = now;

                Mat frame = new Mat();
                if (!camera.read(frame) || frame.empty()) {
                    frame.release();
                    return;
                }

                Mat processed = applyFaceBlur(frame);
                imageView.setImage(matToImage(processed));

                frame.release();
                processed.release();
            }
        };

        timer.start();
    }

    public void stop() {
        running = false;

        if (timer != null) {
            timer.stop();
            timer = null;
        }

        try { Thread.sleep(100); }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (camera != null && camera.isOpened()) {
            camera.release();
            camera = null;
        }

        lastKnownFaces = new Rect[0];
    }

    private Mat applyFaceBlur(Mat frame) {
        Mat gray = new Mat();
        Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);

        // Equalize histogram — makes detection work in different lighting
        Imgproc.equalizeHist(gray, gray);

        MatOfRect facesMat = new MatOfRect();
        faceDetector.detectMultiScale(
                gray,
                facesMat,
                1.05,  // was 1.1 — smaller = more sensitive, catches slight movement
                3,     // was 4 — lower = less strict, fewer misses
                0,
                new Size(60, 60),  // minimum face size
                new Size()
        );

        Rect[] detected = facesMat.toArray();

        // KEY FIX — if detection found faces, update last known
        // If detection failed this frame, reuse last known positions
        if (detected.length > 0) {
            lastKnownFaces = detected;
        }

        // Always blur using last known face positions
        // So even if detection misses a frame, blur stays visible
        for (Rect face : lastKnownFaces) {
            // Safety check — face rect must be within frame bounds
            int x = Math.max(0, face.x);
            int y = Math.max(0, face.y);
            int w = Math.min(face.width, frame.cols() - x);
            int h = Math.min(face.height, frame.rows() - y);

            if (w <= 0 || h <= 0) continue;

            Rect safeFace = new Rect(x, y, w, h);
            Mat faceRegion = new Mat(frame, safeFace);
            Imgproc.GaussianBlur(
                    faceRegion, faceRegion,
                    new Size(51, 51), 30
            );
            faceRegion.release();
        }

        gray.release();
        facesMat.release();
        return frame;
    }

    private Image matToImage(Mat mat) {
        MatOfByte buffer = new MatOfByte();
        Imgcodecs.imencode(".bmp", mat, buffer);
        return new Image(new ByteArrayInputStream(buffer.toArray()));
    }
}