package com.image.imageprocessing;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.*;
import com.image.imageprocessing.job.*;
import java.util.UUID;
import javafx.scene.control.ScrollPane;
import javax.imageio.ImageIO;
import com.image.imageprocessing.filter.BlurFilter;
import com.image.imageprocessing.filter.SharpnessFilter;
import com.image.imageprocessing.filter.EdgeFilter;
import com.image.imageprocessing.detection.ObjectDetector;
import com.image.imageprocessing.detection.Detection;
import com.image.imageprocessing.filter.WatermarkFilter;
import com.image.imageprocessing.report.ReportExporter;
import com.image.imageprocessing.filter.CartoonFilter;
import com.image.imageprocessing.detection.RealTimeFaceBlur;
import com.image.imageprocessing.filter.ELAAnalyzer;
import com.image.imageprocessing.filter.SteganographyUtil;
import com.image.imageprocessing.filter.ImageEncryptor;
import javax.crypto.BadPaddingException;
import org.opencv.core.Mat;

import javafx.animation.AnimationTimer;
import javafx.scene.layout.StackPane;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import java.awt.image.BufferedImage;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

public class HelloApplication extends Application {

    static {
        nu.pattern.OpenCV.loadLocally();
    }

    private Job lastFailedJob;
    private BufferedImage currentImage;
    private String currentImageType = "Unknown";
    private String currentFileName = "Unknown";
    private BufferedImage originalImage;
    private double zoomFactor = 1.0;
    private final List<BufferedImage> batchImages = new ArrayList<>();
    private final List<BufferedImage> originalBatch = new ArrayList<>();
    private final List<Long> imageTimes = new ArrayList<>();
    private int currentIndex = 0;

    private int totalJobs = 0;
    private int completedJobs = 0;
    private long batchStartTime = 0;

    private boolean isBatchMode = false;

    private final Canvas canvas = new Canvas();
    private final Label imageLabel = new Label("No image loaded");
    private final Label statusLabel = new Label("Idle");
    private final Label queueLabel = new Label("Queue: 0");
    private final ProgressBar progressBar = new ProgressBar(0);

    @Override
    public void start(Stage stage) {
        stage.setTitle("Async Image Processor");
      //  new Thread(new Worker(this)).start();
        Thread workerThread = new Thread(new Worker(this));
        workerThread.setDaemon(true);
        workerThread.start();
        MenuBar menuBar = new MenuBar();

        // ===== File Menu =====
        Menu fileMenu = new Menu("File");
        MenuItem openSingle = new MenuItem("Open Single Image");
        MenuItem openMultiple = new MenuItem("Open Multiple Images");
        MenuItem openFolder = new MenuItem("Open Folder");
        MenuItem save = new MenuItem("Save Image As...");
        MenuItem reset = new MenuItem("Reset to Original");
        fileMenu.getItems().addAll(openSingle, openMultiple, openFolder,
                new SeparatorMenuItem(), save, reset);

        // ===== Filter Menu =====
        Menu filterMenu = new Menu("Filters");
        filterMenu.getItems().addAll(
                createItem("Grayscale", () -> applyFilter("gray")),
                createItem("Invert", () -> applyFilter("invert")),
                createItem("Brightness +50", () -> applyFilter("bright+")),
                createItem("Brightness -50", () -> applyFilter("bright-")),
                createItem("Sepia", () -> applyFilter("sepia")),
                createItem("Contrast +", () -> applyFilter("contrast+")),
                createItem("Contrast -", () -> applyFilter("contrast-")),
                createItem("Blur", () -> applyFilter("blur")),
                createItem("Sharpness", () -> applyFilter("sharp")),
                createItem("Edge Detection", () -> applyFilter("edge")),
                createItem("Add Watermark", () -> applyFilter("watermark")),
                createItem("Blur", () -> applyFilter("blur")),
                createItem("Cartoon", () -> applyFilter("cartoon"))
        );

        // ===== Transform Menu =====
        Menu transformMenu = new Menu("Transform");
        transformMenu.getItems().addAll(
                createItem("Rotate 90°", () -> applyFilter("rotate")),
                createItem("Flip Horizontal", () -> applyFilter("flipH")),
                createItem("Flip Vertical", () -> applyFilter("flipV"))
        );

        // ===== Detect Menu =====
        Menu detectMenu = new Menu("Detect");
        MenuItem detectObjects = new MenuItem("Detect Objects");




        detectObjects.setOnAction(e -> {
            if (currentImage == null) return;

            new Thread(() -> {
                // Create YOLOv3 detector
                ObjectDetector detector = new ObjectDetector(
                        "src/main/resources/models/yolov3.cfg.txt",
                        "src/main/resources/models/yolov3.weights"
                );

                if (!detector.isModelLoaded()) return;

                // Single image detection
                if (currentImage != null) {
                    List<Detection> detections = detector.detect(currentImage);
                    currentImage = drawDetections(currentImage, detections);
                    Platform.runLater(() -> draw(currentImage));
                }

                // Batch detection
                if (isBatchMode) {
                    for (int i = 0; i < batchImages.size(); i++) {
                        BufferedImage img = batchImages.get(i);
                        List<Detection> detections = detector.detect(img);
                        batchImages.set(i, drawDetections(img, detections));
                    }
                    currentImage = batchImages.get(currentIndex);
                    Platform.runLater(() -> draw(currentImage));
                }

            }).start();
        });
        MenuItem realTimeFaceBlur = new MenuItem("Real-Time Face Blur");

        realTimeFaceBlur.setOnAction(e -> {

            Stage camStage = new Stage();
            camStage.setTitle("Real Time Face Blur");

            // Use ImageView instead of Canvas
            // My new RealTimeFaceBlur writes directly to this ImageView
            javafx.scene.image.ImageView camView = new javafx.scene.image.ImageView();
            camView.setPreserveRatio(true);
            camView.setFitWidth(640);
            camView.setFitHeight(480);

            BorderPane pane = new BorderPane();
            pane.setCenter(camView);

            Scene camScene = new Scene(pane, 640, 480);
            camStage.setScene(camScene);

            // My new start() takes ImageView directly
            // No separate AnimationTimer needed here — it's inside RealTimeFaceBlur now
            RealTimeFaceBlur faceBlur = new RealTimeFaceBlur();
            faceBlur.start(camView);

            camStage.setOnCloseRequest(event -> {
                faceBlur.stop();
            });

            camStage.show();
        });

        detectMenu.getItems().addAll(detectObjects, realTimeFaceBlur);

        Menu qualityMenu = new Menu("Quality");

        qualityMenu.getItems().addAll(
                createItem("High", () -> setQuality(1.0)),
                createItem("Medium", () -> setQuality(0.35)),
                createItem("Low", () -> setQuality(0.15))
        );

        Menu resolutionMenu = new Menu("Resolution");

        resolutionMenu.getItems().addAll(
                createItem("Upscale 40%", () -> upscaleToResolution(3840, 2160)),
                createItem("Upscale 80%", () -> upscaleToResolution(7680, 4320))
        );

        Menu metadataMenu = new Menu("Metadata");
        MenuItem showMetadata = new MenuItem("Show Metadata");
        MenuItem exportReport = new MenuItem("Export Report");
        metadataMenu.getItems().addAll(showMetadata, exportReport);

        Menu stegoMenu = new Menu("Steganography");
        MenuItem hideMsg = new MenuItem("Hide Secret Message");
        MenuItem extractMsg = new MenuItem("Extract Hidden Message");
        stegoMenu.getItems().addAll(hideMsg, extractMsg);

        Menu autoMenu = new Menu("Auto Enhance");
        MenuItem enhanceItem = new MenuItem("Enhance Image");
        enhanceItem.setOnAction(e -> applyFilter("autoEnhance"));
        autoMenu.getItems().add(enhanceItem);

        Menu analysisMenu = new Menu("Analysis");

        analysisMenu.getItems().addAll(
                createItem("Show Brightness Histogram", this::showHistogram)
        );


        // In your analysisMenu section replace elaItem with:
        MenuItem elaItem = new MenuItem("Detect Image Forgery (ELA)");
        elaItem.setOnAction(e -> runELA());
        analysisMenu.getItems().add(elaItem);

        Menu encryptMenu = new Menu("🔐 Encryption");
        MenuItem encryptItem = new MenuItem("Encrypt Image");
        MenuItem decryptItem = new MenuItem("Decrypt Image");
        encryptMenu.getItems().addAll(encryptItem, decryptItem);


        menuBar.getMenus().addAll(fileMenu, filterMenu, transformMenu, detectMenu, qualityMenu, analysisMenu, autoMenu,metadataMenu, stegoMenu,encryptMenu, resolutionMenu);

        // ===== Navigation Buttons =====
        Button prevBtn = new Button("◀ Previous");
        Button nextBtn = new Button("Next ▶");
        Button retryBtn = new Button("Retry (if Failed)");
        Button zoomInBtn = new Button("Zoom +");
        Button zoomOutBtn = new Button("Zoom -");

        zoomInBtn.setOnAction(e -> {
            if (currentImage == null) return;
            zoomFactor *= 1.2;
            draw(currentImage);
        });

        zoomOutBtn.setOnAction(e -> {
            if (currentImage == null) return;
            zoomFactor /= 1.2;
            draw(currentImage);
        });

        retryBtn.setOnAction(e -> retryLastJob());
        prevBtn.setDisable(true);
        nextBtn.setDisable(true);
        prevBtn.setOnAction(e -> showPrevious());
        nextBtn.setOnAction(e -> showNext());
        Button cancelBtn = new Button("Cancel All");
        cancelBtn.setOnAction(e -> cancelAllJobs());

        HBox bottomBar = new HBox(15, prevBtn, nextBtn, cancelBtn,zoomOutBtn ,zoomInBtn, retryBtn,imageLabel, statusLabel,queueLabel, progressBar);
        bottomBar.setAlignment(Pos.CENTER);

        BorderPane root = new BorderPane();
        root.setTop(menuBar);
      //  root.setCenter(canvas);

        ScrollPane scrollPane = new ScrollPane(canvas);
        scrollPane.setPannable(true);  // enables drag

// optional (recommended)
        // scrollPane.setFitToWidth(true);
         // scrollPane.setFitToHeight(true);

        root.setCenter(scrollPane);

        root.setBottom(bottomBar);

        stage.setScene(new Scene(root, 1000, 650));
        stage.setOnCloseRequest(e -> {
            Platform.exit();
            System.exit(0);
        });
        stage.show();

        // ===== File actions =====
        openSingle.setOnAction(e -> openSingle(stage, prevBtn, nextBtn));
        openMultiple.setOnAction(e -> openMultiple(stage, prevBtn, nextBtn));
        openFolder.setOnAction(e -> openFolder(stage, prevBtn, nextBtn));
        save.setOnAction(e -> saveImage(stage));
        reset.setOnAction(e -> resetImage());
        showMetadata.setOnAction(e -> showMetadataPopup());
        exportReport.setOnAction(e -> exportProcessingReport(stage));
        hideMsg.setOnAction(e -> hideSecretMessage(stage));
        extractMsg.setOnAction(e -> extractSecretMessage(stage));
        encryptItem.setOnAction(e -> encryptImage(stage));
        decryptItem.setOnAction(e -> decryptImage(stage));
    }

    // ================= OPEN METHODS =================
    private void openSingle(Stage stage, Button prev, Button next) {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        try {
            currentImage = ImageIO.read(file);
            currentFileName = file.getName();

            String name = file.getName().toLowerCase();
            if (name.endsWith(".png")) currentImageType = "PNG";
            else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) currentImageType = "JPG";
            else currentImageType = "Unknown";

            zoomFactor = 1.0;
            originalImage = deepCopy(currentImage);
            isBatchMode = false;
            batchImages.clear();
            originalBatch.clear();
            prev.setDisable(true);
            next.setDisable(true);
            draw(currentImage);
            updateLabel();
        } catch (IOException ignored) {}
    }

    private void openMultiple(Stage stage, Button prev, Button next) {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        List<File> files = fc.showOpenMultipleDialog(stage);
        if (files == null || files.isEmpty()) return;
        loadBatch(files, prev, next);
    }

    private void openFolder(Stage stage, Button prev, Button next) {
        DirectoryChooser dc = new DirectoryChooser();
        File dir = dc.showDialog(stage);
        if (dir == null) return;
      //  File[] files = dir.listFiles(f -> f.getName().toLowerCase().matches(".*\\.(png|jpg|jpeg)"));

        File[] files = dir.listFiles(f -> {
            String name = f.getName().toLowerCase();
            return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
        });

        if (files == null || files.length == 0) return;
        loadBatch(List.of(files), prev, next);
    }

    private void loadBatch(List<File> files, Button prev, Button next) {
        batchImages.clear();
        originalBatch.clear();
        imageTimes.clear();
        for (File f : files) {
            try {
                BufferedImage img = ImageIO.read(f);
                if (img != null) {
                    batchImages.add(img);
                    originalBatch.add(deepCopy(img));
                    imageTimes.add(0L);
                }
            } catch (IOException ignored) {}
        }
        if (batchImages.isEmpty()) return;
        isBatchMode = true;
        currentFileName = "Multiple Files";
        currentImageType = "Mixed";
        currentIndex = 0;
        currentImage = batchImages.get(0);
        zoomFactor = 1.0;
        originalImage = deepCopy(currentImage);
        prev.setDisable(false);
        next.setDisable(false);
        draw(currentImage);
        updateLabel();
        statusLabel.setText("Processed in " + imageTimes.get(currentIndex) + " ms");
    }

    // ================= NAVIGATION =================
    private void showPrevious() {
        if (!isBatchMode || currentIndex == 0) return;
        currentIndex--;
        currentImage = batchImages.get(currentIndex);
        draw(currentImage);
        //updateLabel();
        //statusLabel.setText("Processed in " + imageTimes.get(currentIndex) + " ms");
        updateLabel();
        updateStatus("Processed this image in " + imageTimes.get(currentIndex) + " ms");
    }

    private void showNext() {
        if (!isBatchMode || currentIndex >= batchImages.size() - 1) return;
        currentIndex++;
        currentImage = batchImages.get(currentIndex);
        draw(currentImage);
        //updateLabel();
        //statusLabel.setText("Processed in " + imageTimes.get(currentIndex) + " ms");

        updateLabel();
        updateStatus("Processed this image in " + imageTimes.get(currentIndex) + " ms");
    }


   /*  private void applyFilter(String type) {
        if (currentImage == null) return;

        if (isBatchMode) {
            for (BufferedImage img : batchImages) {
                JobQueue.queue.add(new Job(UUID.randomUUID().toString(), img, type));
            }
        } else {
            JobQueue.queue.add(new Job(UUID.randomUUID().toString(), currentImage, type));
        }
    } */

    private void applyFilter(String type) {
        if (currentImage == null) return;

        completedJobs = 0;
        batchStartTime = System.currentTimeMillis();

        if (isBatchMode) {
            totalJobs = batchImages.size();

            for (int i = 0; i < batchImages.size(); i++) {
                BufferedImage img = batchImages.get(i);
                JobQueue.queue.add(new Job(UUID.randomUUID().toString(), img, type, i));
            }
        } else {
            totalJobs = 1;
            JobQueue.queue.add(new Job(UUID.randomUUID().toString(), currentImage, type, -1));
        }

        updateQueueSize(JobQueue.queue.size());
    }

    public BufferedImage process(BufferedImage src, String type) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, src.getType());

        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int a = (rgb >> 24) & 255;
                int r = (rgb >> 16) & 255;
                int g = (rgb >> 8) & 255;
                int b = rgb & 255;

                switch (type) {
                    case "gray" -> r = g = b = (r + g + b) / 3;
                    case "invert" -> { r = 255 - r; g = 255 - g; b = 255 - b; }
                    case "bright+" -> { r = clamp(r + 50); g = clamp(g + 50); b = clamp(b + 50); }
                    case "bright-" -> { r = clamp(r - 50); g = clamp(g - 50); b = clamp(b - 50); }
                    case "sepia" -> {
                        int tr = clamp((int)(0.393*r + 0.769*g + 0.189*b));
                        int tg = clamp((int)(0.349*r + 0.686*g + 0.168*b));
                        int tb = clamp((int)(0.272*r + 0.534*g + 0.131*b));
                        r = tr; g = tg; b = tb;
                    }

                    case "contrast+" -> { r = applyContrast(r,50); g = applyContrast(g,50); b = applyContrast(b,50); }
                    case "contrast-" -> { r = applyContrast(r,-50); g = applyContrast(g,-50); b = applyContrast(b,-50); }

                    case "autoEnhance" -> {
                        r = clamp(r + 20);
                        g = clamp(g + 20);
                        b = clamp(b + 20);

                        r = applyContrast(r, 30);
                        g = applyContrast(g, 30);
                        b = applyContrast(b, 30);
                    }
                }
                out.setRGB(x, y, (a<<24) | (r<<16) | (g<<8) | b);
            }

        return switch (type) {
            case "rotate" -> rotate90(out);
            case "flipH" -> flip(out,true);
            case "flipV" -> flip(out,false);
            case "blur" -> BlurFilter.apply(src);
            case "sharp" -> SharpnessFilter.apply(src);
            case "edge" -> EdgeFilter.apply(src);
            case "watermark" -> WatermarkFilter.apply(src);
            case "cartoon" -> CartoonFilter.apply(src);
            default -> out;
        };
    }
    public void setCurrentImage(BufferedImage img) {
        this.currentImage = img;
    }
    private int applyContrast(int v,int c) {
        double f = (259.0*(c+255))/(255*(259-c));
        return clamp((int)(f*(v-128)+128));
    }

    private int clamp(int v) { return Math.max(0,Math.min(255,v)); }

    private BufferedImage rotate90(BufferedImage img) {
        BufferedImage out = new BufferedImage(img.getHeight(), img.getWidth(), img.getType());
        for (int y=0;y<img.getHeight();y++)
            for (int x=0;x<img.getWidth();x++)
                out.setRGB(y,img.getWidth()-1-x,img.getRGB(x,y));
        return out;
    }

    private BufferedImage flip(BufferedImage img, boolean horizontal) {
        int w = img.getWidth(), hgt = img.getHeight();
        BufferedImage out = new BufferedImage(w, hgt, img.getType());
        for (int y=0;y<hgt;y++)
            for (int x=0;x<w;x++)
                out.setRGB(horizontal ? w-1-x : x, horizontal ? y : hgt-1-y, img.getRGB(x,y));
        return out;
    }

    // ================= DRAW =================
   /* public  void draw(BufferedImage img) {
        canvas.setWidth(img.getWidth());
        canvas.setHeight(img.getHeight());
        WritableImage fx = SwingFXUtils.toFXImage(img,null);
        canvas.getGraphicsContext2D().drawImage(fx,0,0);
    } */
    public void draw(BufferedImage img) {
        double width = img.getWidth() * zoomFactor;
        double height = img.getHeight() * zoomFactor;

        canvas.setWidth(width);
        canvas.setHeight(height);

        WritableImage fx = SwingFXUtils.toFXImage(img, null);
        canvas.getGraphicsContext2D().clearRect(0, 0, width, height);
        canvas.getGraphicsContext2D().drawImage(fx, 0, 0, width, height);
    }

    private BufferedImage drawDetections(BufferedImage src,List<Detection> detections) {
        BufferedImage out = deepCopy(src);
        var g = out.createGraphics();
        g.setColor(java.awt.Color.RED);
        g.setStroke(new java.awt.BasicStroke(2));

        for(Detection d:detections){
            Rectangle r = d.box;
            g.drawRect(r.x,r.y,r.width,r.height);
            g.drawString(d.label+" "+String.format("%.2f",d.confidence),r.x,Math.max(15,r.y-5));
        }
        g.dispose();
        return out;
    }

    private void updateLabel() {
        imageLabel.setText(isBatchMode ? "Image "+(currentIndex+1)+" / "+batchImages.size() : "Single Image");
    }

    private void resetImage() {
        if(isBatchMode){
            batchImages.clear();
            for(BufferedImage img:originalBatch) batchImages.add(deepCopy(img));
            currentIndex=0;
            currentImage=batchImages.get(0);
        } else if(originalImage != null) currentImage=deepCopy(originalImage);
        zoomFactor = 1.0;
        draw(currentImage);
        updateLabel();
    }

    private void saveImage(Stage stage){
        if(currentImage==null) return;
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG","*.png"));
        File file = fc.showSaveDialog(stage);
        if(file==null) return;
        try{ ImageIO.write(currentImage,"png",file); } catch(IOException ignored){}
    }

    private BufferedImage deepCopy(BufferedImage bi){
        BufferedImage c = new BufferedImage(bi.getWidth(),bi.getHeight(),bi.getType());
        for(int y=0;y<bi.getHeight();y++)
            for(int x=0;x<bi.getWidth();x++)
                c.setRGB(x,y,bi.getRGB(x,y));
        return c;
    }

    private MenuItem createItem(String text,Runnable r){
        MenuItem m = new MenuItem(text);
        m.setOnAction(e -> r.run());
        return m;
    }
    public void updateStatus(String text) {
        statusLabel.setText(text);
    }
    public void updateQueueSize(int size) {
        queueLabel.setText("Queue: " + size);
    }

    public void updateProgress(double progress) {
        Platform.runLater(() -> progressBar.setProgress(progress));
    }
    public void cancelAllJobs() {
        JobQueue.queue.clear();
        updateQueueSize(0);
        updateStatus("All jobs cancelled");
    }
    public void setLastFailedJob(Job job) {
        this.lastFailedJob = job;
    }
    public void retryLastJob() {
        if (lastFailedJob != null) {
            lastFailedJob.status = "PENDING";
            JobQueue.queue.add(lastFailedJob);
            updateStatus("Retrying failed job...");
        } else {
            updateStatus("No failed job to retry");
        }
    }
    public void updateBatchImage(BufferedImage oldImg, BufferedImage newImg) {
        if (isBatchMode) {
            int index = batchImages.indexOf(oldImg);
            if (index != -1) {
                batchImages.set(index, newImg);
            }
        }
    }


    private void setQuality(double scale) {
        if (currentImage == null || originalImage == null) return;

        currentImage = resizeImage(originalImage, scale);

        draw(currentImage);

        if (scale == 1.0)
            updateStatus("Quality: High");
        else if (scale == 0.75)
            updateStatus("Quality: Medium");
        else
            updateStatus("Quality: Low");
    }





    private BufferedImage resizeImage(BufferedImage img, double scale) {
        int originalW = img.getWidth();
        int originalH = img.getHeight();

        int tempW = (int)(originalW * scale);
        int tempH = (int)(originalH * scale);

        // Step 1: shrink image
        BufferedImage temp = new BufferedImage(tempW, tempH, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g1 = temp.createGraphics();

        g1.setRenderingHint(
                java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );

        g1.drawImage(img, 0, 0, tempW, tempH, null);
        g1.dispose();

        // Step 2: enlarge back to original size
        BufferedImage resized = new BufferedImage(originalW, originalH, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = resized.createGraphics();

        g2.setRenderingHint(
                java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );

        g2.drawImage(temp, 0, 0, originalW, originalH, null);
        g2.dispose();

        return resized;
    }


    private void showHistogram() {
        if (currentImage == null) return;

        int[] histogram = new int[256];

        // Calculate brightness histogram
        for (int y = 0; y < currentImage.getHeight(); y++) {
            for (int x = 0; x < currentImage.getWidth(); x++) {
                int rgb = currentImage.getRGB(x, y);

                int r = (rgb >> 16) & 255;
                int g = (rgb >> 8) & 255;
                int b = rgb & 255;

                int brightness = (r + g + b) / 3;
                histogram[brightness]++;
            }
        }

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();

        xAxis.setLabel("Brightness");
        yAxis.setLabel("Pixel Count");

        BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
        barChart.setTitle("Brightness Histogram");

        XYChart.Series<String, Number> series = new XYChart.Series<>();

        for (int i = 0; i < 256; i++) {
            series.getData().add(new XYChart.Data<>(String.valueOf(i), histogram[i]));
        }

        barChart.getData().add(series);

        Stage histogramStage = new Stage();
        histogramStage.setTitle("Histogram");
        histogramStage.setScene(new Scene(barChart, 800, 600));
        histogramStage.show();
    }

    public void recordJobCompletion() {
        completedJobs++;

        if (completedJobs == totalJobs) {
            long totalTime = System.currentTimeMillis() - batchStartTime;

            double avgTime = (double) totalTime / totalJobs;
            double throughput = (double) totalJobs / (totalTime / 1000.0);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Batch Processing Summary");
            alert.setHeaderText("Processing Completed");

            alert.setContentText(
                    "Processed: " + totalJobs + " images\n" +
                            "Total Time: " + totalTime + " ms\n" +
                            "Avg Time/Image: " + String.format("%.2f", avgTime) + " ms\n" +
                            "Throughput: " + String.format("%.2f", throughput) + " img/sec"
            );

            alert.show();
        }
    }

    public boolean isBatchMode() {
        return isBatchMode;
    }

    public void updateImageTime(int index, long time) {
        if (index >= 0 && index < imageTimes.size()) {
            imageTimes.set(index, time);
        }
    }

    private void showMetadataPopup() {
        if (currentImage == null) {
            updateStatus("No image loaded");
            return;
        }

        StringBuilder info = new StringBuilder();

        if (!isBatchMode) {
            long sizeBytes = currentImage.getWidth() * currentImage.getHeight() * 3L;
            double sizeKB = sizeBytes / 1024.0;

            info.append("Mode: Single Image\n");
            info.append("File Name: ").append(currentFileName).append("\n");
           // info.append("Type: Buffered Image\n");
            info.append("Type: ").append(currentImageType).append("\n");
            info.append("Resolution: ")
                    .append(currentImage.getWidth())
                    .append(" x ")
                    .append(currentImage.getHeight())
                    .append("\n");
            info.append("Estimated Size: ")
                    .append(String.format("%.2f KB", sizeKB));
        } else {
            long totalBytes = 0;
            int totalWidth = 0;
            int totalHeight = 0;

            for (BufferedImage img : batchImages) {
                totalBytes += img.getWidth() * img.getHeight() * 3L;
                totalWidth += img.getWidth();
                totalHeight += img.getHeight();
            }

            double totalMB = totalBytes / (1024.0 * 1024.0);

            info.append("Mode: Batch Processing\n");
            info.append("Total Images: ").append(batchImages.size()).append("\n");
            info.append("Average Resolution: ")
                    .append(totalWidth / batchImages.size())
                    .append(" x ")
                    .append(totalHeight / batchImages.size())
                    .append("\n");
            info.append("Estimated Batch Size: ")
                    .append(String.format("%.2f MB", totalMB));
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Image Metadata");
        alert.setHeaderText("Metadata Information");
        alert.setContentText(info.toString());
        alert.showAndWait();
    }

    private void exportProcessingReport(Stage stage) {
        if (currentImage == null) {
            updateStatus("No image loaded");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Processing Report");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
        );
        fileChooser.setInitialFileName("processing_report.txt");

        File file = fileChooser.showSaveDialog(stage);
        if (file == null) return;

        try {
            ReportExporter.exportReport(
                    file,
                    currentImage,
                    isBatchMode,
                    currentFileName,
                    currentImageType,
                    statusLabel.getText(),
                    JobQueue.queue.size()
            );

            updateStatus("Report exported successfully");

        } catch (Exception e) {
            updateStatus("Report export failed");
            e.printStackTrace();
        }
    }

    private void upscaleToResolution(int width, int height) {
        if (currentImage == null) return;

        currentImage = upscaleImage(currentImage, width, height);
        currentImage = SharpnessFilter.apply(currentImage);
        currentImage = process(currentImage, "contrast+");
        zoomFactor = calculateFitZoom(currentImage);

        draw(currentImage);

        updateStatus("Upscaled to " + width + " x " + height);
    }

    private BufferedImage upscaleImage(BufferedImage img, int targetW, int targetH) {
        BufferedImage upscaled = new BufferedImage(targetW, targetH, img.getType());

        java.awt.Graphics2D g2 = upscaled.createGraphics();

        g2.setRenderingHint(
                java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC
        );

        g2.drawImage(img, 0, 0, targetW, targetH, null);
        g2.dispose();

        return upscaled;
    }
    private double calculateFitZoom(BufferedImage img) {
        double maxWidth = 900;
        double maxHeight = 500;

        double scaleX = maxWidth / img.getWidth();
        double scaleY = maxHeight / img.getHeight();

        return Math.min(scaleX, scaleY);
    }



    private BufferedImage matToBufferedImage(Mat mat) {
        int width = mat.width();
        int height = mat.height();
        int channels = mat.channels();

        byte[] source = new byte[width * height * channels];
        mat.get(0, 0, source);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);
        image.getRaster().setDataElements(0, 0, width, height, source);

        return image;
    }
    private WritableImage matToWritableImage(Mat mat) {
        int width = mat.width();
        int height = mat.height();
        int channels = mat.channels();

        byte[] source = new byte[width * height * channels];
        mat.get(0, 0, source);

        java.awt.image.BufferedImage image =
                new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_3BYTE_BGR);

        image.getRaster().setDataElements(0, 0, width, height, source);

        return javafx.embed.swing.SwingFXUtils.toFXImage(image, null);
    }


   private void runELA() {
       if (currentImage == null) {
           showAlert("No Image", "Please open an image first.");
           return;
       }

       // Run on background thread — don't freeze UI
       new Thread(() -> {
           try {
               updateStatus("Running ELA analysis...");

               BufferedImage elaResult = ELAAnalyzer.analyze(currentImage);
               int score = ELAAnalyzer.getTamperScore(elaResult);
               String verdict = ELAAnalyzer.getVerdict(score);

               Platform.runLater(() -> {
                   // Show ELA result in new window
                   Stage elaStage = new Stage();
                   elaStage.setTitle("ELA Forgery Analysis");

                   // Original image view
                   javafx.scene.image.ImageView originalView =
                           new javafx.scene.image.ImageView(
                                   SwingFXUtils.toFXImage(currentImage, null)
                           );
                   originalView.setFitWidth(400);
                   originalView.setPreserveRatio(true);

                   // ELA result view
                   javafx.scene.image.ImageView elaView =
                           new javafx.scene.image.ImageView(
                                   SwingFXUtils.toFXImage(elaResult, null)
                           );
                   elaView.setFitWidth(400);
                   elaView.setPreserveRatio(true);

                   // Labels
                   Label originalLabel = new Label("Original Image");
                   Label elaLabel = new Label("ELA Analysis");
                   Label scoreLabel = new Label("Tamper Score: " + score + "/100");
                   Label verdictLabel = new Label(verdict);

                   scoreLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
                   verdictLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");

                   // Layout
                   javafx.scene.layout.VBox leftBox =
                           new javafx.scene.layout.VBox(5, originalLabel, originalView);
                   javafx.scene.layout.VBox rightBox =
                           new javafx.scene.layout.VBox(5, elaLabel, elaView);

                   javafx.scene.layout.HBox imageBox =
                           new javafx.scene.layout.HBox(20, leftBox, rightBox);
                   imageBox.setAlignment(Pos.CENTER);

                   javafx.scene.layout.VBox root =
                           new javafx.scene.layout.VBox(15,
                                   imageBox, scoreLabel, verdictLabel);
                   root.setAlignment(Pos.CENTER);
                   root.setPadding(new javafx.geometry.Insets(20));

                   elaStage.setScene(new Scene(root));
                   elaStage.show();

                   updateStatus(verdict);
               });

           } catch (IOException ex) {
               Platform.runLater(() ->
                       showAlert("ELA Error", "Could not analyze image: "
                               + ex.getMessage())
               );
           }
       }).start();
   }

    // Add this helper if you don't have it already
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Add this helper if you don't have it already



    private void hideSecretMessage(Stage stage) {
        if (currentImage == null) {
            showAlert("No Image", "Please open an image first.");
            return;
        }

        // Ask user for secret message
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Hide Secret Message");
        dialog.setHeaderText("Steganography — LSB Encoding");
        dialog.setContentText("Enter your secret message:");

        dialog.showAndWait().ifPresent(message -> {
            if (message.trim().isEmpty()) {
                showAlert("Empty Message", "Please enter a message to hide.");
                return;
            }

            new Thread(() -> {
                try {
                    updateStatus("Hiding message in image...");

                    BufferedImage result =
                            SteganographyUtil.hideMessage(currentImage, message);

                    Platform.runLater(() -> {
                        // Ask where to save
                        FileChooser fc = new FileChooser();
                        fc.setTitle("Save Image With Hidden Message");
                        fc.getExtensionFilters().add(
                                new FileChooser.ExtensionFilter("PNG Image", "*.png")
                        );
                        fc.setInitialFileName("secret_image.png");
                        File saveFile = fc.showSaveDialog(stage);

                        if (saveFile != null) {
                            try {
                                javax.imageio.ImageIO.write(
                                        result, "PNG", saveFile
                                );
                                updateStatus("✅ Message hidden successfully! " +
                                        "Image saved as PNG.");
                                showAlert("Success",
                                        "Secret message hidden successfully!\n" +
                                                "Image saved to: " + saveFile.getName() + "\n\n" +
                                                "IMPORTANT: Always save as PNG.\n" +
                                                "JPEG compression destroys hidden data."
                                );
                            } catch (IOException ex) {
                                showAlert("Save Error",
                                        "Could not save image: " + ex.getMessage());
                            }
                        }
                    });

                } catch (Exception ex) {
                    Platform.runLater(() ->
                            showAlert("Error", ex.getMessage())
                    );
                }
            }).start();
        });
    }

    private void extractSecretMessage(Stage stage) {
        // Let user open a stego image
        FileChooser fc = new FileChooser();
        fc.setTitle("Open Image With Hidden Message");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PNG Image", "*.png")
        );
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        new Thread(() -> {
            try {
                updateStatus("Extracting hidden message...");

                BufferedImage stegoImage = javax.imageio.ImageIO.read(file);
                String message = SteganographyUtil.extractMessage(stegoImage);

                Platform.runLater(() -> {
                    // Show extracted message in a nice popup
                    Stage resultStage = new Stage();
                    resultStage.setTitle("Hidden Message Found!");

                    Label titleLabel = new Label("🔓 Secret Message Extracted:");
                    titleLabel.setStyle(
                            "-fx-font-size: 14px; -fx-font-weight: bold;"
                    );

                    TextArea messageArea = new TextArea(message);
                    messageArea.setWrapText(true);
                    messageArea.setEditable(false);
                    messageArea.setPrefRowCount(6);
                    messageArea.setStyle("-fx-font-size: 13px;");

                    Label charCount = new Label(
                            "Message length: " + message.length() + " characters"
                    );

                    Button copyBtn = new Button("Copy Message");
                    copyBtn.setOnAction(ev -> {
                        javafx.scene.input.Clipboard clipboard =
                                javafx.scene.input.Clipboard.getSystemClipboard();
                        javafx.scene.input.ClipboardContent content =
                                new javafx.scene.input.ClipboardContent();
                        content.putString(message);
                        clipboard.setContent(content);
                        copyBtn.setText("Copied!");
                    });

                    javafx.scene.layout.VBox root = new javafx.scene.layout.VBox(
                            15, titleLabel, messageArea, charCount, copyBtn
                    );
                    root.setAlignment(Pos.CENTER);
                    root.setPadding(new javafx.geometry.Insets(20));

                    resultStage.setScene(new Scene(root, 450, 300));
                    resultStage.show();

                    updateStatus("✅ Hidden message extracted successfully!");
                });

            } catch (Exception ex) {
                Platform.runLater(() ->
                        showAlert("Extraction Failed", ex.getMessage())
                );
            }
        }).start();
    }
    private void encryptImage(Stage stage) {
        if (currentImage == null) {
            showAlert("No Image", "Please open an image first.");
            return;
        }

        // Ask for password
        PasswordDialog passDialog = new PasswordDialog(
                "Encrypt Image",
                "Enter encryption password:",
                "🔐 AES-256 Encryption"
        );

        passDialog.showAndWait().ifPresent(password -> {
            if (password.trim().isEmpty()) {
                showAlert("Empty Password", "Password cannot be empty.");
                return;
            }

            if (password.length() < 6) {
                showAlert("Weak Password",
                        "Password must be at least 6 characters.");
                return;
            }

            // Ask where to save encrypted file
            FileChooser fc = new FileChooser();
            fc.setTitle("Save Encrypted Image");
            fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "Encrypted Image", "*.enc")
            );
            fc.setInitialFileName("encrypted_image.enc");
            File saveFile = fc.showSaveDialog(stage);
            if (saveFile == null) return;

            new Thread(() -> {
                try {
                    updateStatus("Encrypting image with AES-256...");

                    // Save current image to temp file first
                    File tempFile = File.createTempFile("temp_img", ".png");
                    javax.imageio.ImageIO.write(currentImage, "PNG", tempFile);

                    // Encrypt
                    ImageEncryptor.encrypt(tempFile, saveFile, password);
                    tempFile.delete();

                    Platform.runLater(() -> {
                        updateStatus("✅ Image encrypted successfully!");
                        showAlert("Encryption Successful",
                                "Image encrypted with AES-256!\n\n" +
                                        "Saved as: " + saveFile.getName() + "\n\n" +
                                        "⚠️ Remember your password.\n" +
                                        "Without it, image CANNOT be recovered."
                        );
                    });

                } catch (Exception ex) {
                    Platform.runLater(() ->
                            showAlert("Encryption Failed", ex.getMessage())
                    );
                }
            }).start();
        });
    }

    private void decryptImage(Stage stage) {

        // Ask for encrypted file
        FileChooser fc = new FileChooser();
        fc.setTitle("Open Encrypted Image");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Encrypted Image", "*.enc")
        );
        File encFile = fc.showOpenDialog(stage);
        if (encFile == null) return;

        // Ask for password
        PasswordDialog passDialog = new PasswordDialog(
                "Decrypt Image",
                "Enter decryption password:",
                "🔓 AES-256 Decryption"
        );

        passDialog.showAndWait().ifPresent(password -> {
            new Thread(() -> {
                try {
                    updateStatus("Decrypting image...");

                    // Decrypt bytes
                    byte[] decryptedBytes =
                            ImageEncryptor.decrypt(encFile, password);

                    // Convert bytes back to BufferedImage
                    BufferedImage decryptedImage = javax.imageio.ImageIO.read(
                            new java.io.ByteArrayInputStream(decryptedBytes)
                    );

                    if (decryptedImage == null) {
                        throw new Exception(
                                "Wrong password or corrupted file."
                        );
                    }

                    Platform.runLater(() -> {
                        currentImage = decryptedImage;
                        originalImage = deepCopy(decryptedImage);
                        isBatchMode = false;
                        zoomFactor = 1.0;
                        draw(currentImage);
                        updateStatus("✅ Image decrypted successfully!");
                        showAlert("Decryption Successful",
                                "Image decrypted and loaded successfully!"
                        );
                    });

                } catch (BadPaddingException ex) {
                    // Wrong password throws this automatically
                    Platform.runLater(() ->
                            showAlert("Wrong Password",
                                    "❌ Incorrect password!\n" +
                                            "The image could not be decrypted."
                            )
                    );
                } catch (Exception ex) {
                    Platform.runLater(() ->
                            showAlert("Decryption Failed", ex.getMessage())
                    );
                }
            }).start();
        });
    }

    public static void main(String[] args){ launch(args); }
}