package com.image.imageprocessing.detection;

import org.opencv.core.*;
import org.opencv.dnn.Dnn;
import org.opencv.dnn.Net;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ObjectDetector {

    private final Net net;
    private final List<String> classNames;
    private final boolean isLoaded;

    public ObjectDetector(String cfgPath, String weightsPath) {
        boolean loaded = false;
        Net tempNet = null;
        classNames = loadClassNames();

        try {
            File cfg = new File(cfgPath);
            File weights = new File(weightsPath);
            if (!cfg.exists() || !weights.exists()) {
                System.err.println("YOLOv3 model files not found!");
            } else {
                tempNet = Dnn.readNetFromDarknet(cfgPath, weightsPath);
                loaded = true;
                System.out.println("YOLOv3 model loaded successfully.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        net = tempNet;
        isLoaded = loaded;
    }

    public boolean isModelLoaded() {
        return isLoaded;
    }

    public List<Detection> detect(BufferedImage image) {
        if (!isLoaded) return new ArrayList<>();

        // Convert to Mat and resize to YOLOv3 standard size 416x416
        Mat mat = bufferedImageToMat(image);
        Mat resized = new Mat();
        Size inputSize = new Size(416, 416);
        org.opencv.imgproc.Imgproc.resize(mat, resized, inputSize);

        // Create blob
        Mat blob = Dnn.blobFromImage(resized, 1 / 255.0, inputSize, new Scalar(0, 0, 0), true, false);
        net.setInput(blob);

        // Forward pass
        List<Mat> outputs = new ArrayList<>();
        net.forward(outputs, net.getUnconnectedOutLayersNames());

        List<Rect> boxes = new ArrayList<>();
        List<Float> confidences = new ArrayList<>();
        List<Integer> classIds = new ArrayList<>();

        for (Mat output : outputs) {
            for (int i = 0; i < output.rows(); i++) {
                Mat row = output.row(i);
                Mat scores = row.colRange(5, output.cols());
                Core.MinMaxLocResult mm = Core.minMaxLoc(scores);
                float confidence = (float) mm.maxVal;

                if (confidence > 0.5) {
                    int classId = (int) mm.maxLoc.x;

                    double centerX = row.get(0, 0)[0] * image.getWidth();
                    double centerY = row.get(0, 1)[0] * image.getHeight();
                    double width = row.get(0, 2)[0] * image.getWidth();
                    double height = row.get(0, 3)[0] * image.getHeight();

                    int x = (int) (centerX - width / 2);
                    int y = (int) (centerY - height / 2);

                    boxes.add(new Rect(x, y, (int) width, (int) height));
                    confidences.add(confidence);
                    classIds.add(classId);
                }
            }
        }

        List<Detection> detections = new ArrayList<>();
        if (!boxes.isEmpty()) {
            MatOfRect2d boxesMat = new MatOfRect2d();
            List<Rect2d> rect2dList = new ArrayList<>();
            for (Rect r : boxes) rect2dList.add(new Rect2d(r.x, r.y, r.width, r.height));
            boxesMat.fromList(rect2dList);

            MatOfFloat confidencesMat = new MatOfFloat();
            confidencesMat.fromList(confidences);

            MatOfInt indices = new MatOfInt();
            Dnn.NMSBoxes(boxesMat, confidencesMat, 0.5f, 0.45f, indices);

            for (int idx : indices.toArray()) {
                Rect r = boxes.get(idx);
                detections.add(new Detection(
                        classNames.get(classIds.get(idx)),
                        confidences.get(idx),
                        new Rectangle(r.x, r.y, r.width, r.height)
                ));
            }
        }

        return detections;
    }

    private Mat bufferedImageToMat(BufferedImage bi) {
        Mat mat = new Mat(bi.getHeight(), bi.getWidth(), CvType.CV_8UC3);
        int[] data = new int[bi.getWidth() * bi.getHeight()];
        bi.getRGB(0, 0, bi.getWidth(), bi.getHeight(), data, 0, bi.getWidth());

        byte[] bytes = new byte[data.length * 3];
        for (int i = 0; i < data.length; i++) {
            bytes[i * 3] = (byte) (data[i]);
            bytes[i * 3 + 1] = (byte) (data[i] >> 8);
            bytes[i * 3 + 2] = (byte) (data[i] >> 16);
        }
        mat.put(0, 0, bytes);
        return mat;
    }

    private List<String> loadClassNames() {
        try (var is = ObjectDetector.class.getResourceAsStream("/models/coco.names")) {
            if (is == null) return List.of();
            return new java.io.BufferedReader(new java.io.InputStreamReader(is))
                    .lines()
                    .toList();
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }
}