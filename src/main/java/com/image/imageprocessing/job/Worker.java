package com.image.imageprocessing.job;

import java.awt.image.BufferedImage;
import javafx.application.Platform;
import com.image.imageprocessing.HelloApplication;

public class Worker implements Runnable {

    private int totalJobs = 0;
    private int completedJobs = 0;

    private HelloApplication app;

    public Worker(HelloApplication app) {
        this.app = app;
    }

    @Override
    public void run() {
        while (true) {
            try {
                // Take next job
                Job job = JobQueue.queue.take();

                // Calculate total jobs dynamically
                totalJobs = completedJobs + JobQueue.queue.size() + 1;

                long start = System.currentTimeMillis();

                // Mark processing
                job.status = "PROCESSING";

                Platform.runLater(() -> {
                    app.updateStatus("Applying " + job.type + " filter...");
                    app.updateQueueSize(JobQueue.queue.size());
                });

                BufferedImage result;

                try {
                    // Process image
                    result = app.process(job.image, job.type);

                    // Update batch image if batch mode
                    app.updateBatchImage(job.image, result);

                    // Mark completed
                    job.status = "COMPLETED";

                    completedJobs++;

                    // Update progress bar
                    double progress = (double) completedJobs / totalJobs;
                    app.updateProgress(progress);

                    long end = System.currentTimeMillis();
                    long time = end - start;

                    // Store processing time
                    app.updateImageTime(job.index, time);

                    BufferedImage finalResult = result;

                    Platform.runLater(() -> {
                        app.setCurrentImage(finalResult);
                        app.draw(finalResult);

                        if (app.isBatchMode()) {
                            app.updateStatus("Processed this image in " + time + " ms");
                        } else {
                            app.updateStatus("Done in " + time + " ms");
                        }

                        app.updateQueueSize(JobQueue.queue.size());
                        app.recordJobCompletion();

                        // Reset progress after batch complete
                        if (JobQueue.queue.isEmpty()) {
                            totalJobs = 0;
                            completedJobs = 0;
                            app.updateProgress(0);
                        }
                    });

                } catch (Exception ex) {
                    // Mark failed
                    job.status = "FAILED";

                    Platform.runLater(() -> {
                        app.setLastFailedJob(job);
                        app.updateStatus("Failed - Click Retry");
                        app.updateQueueSize(JobQueue.queue.size());
                    });

                    ex.printStackTrace();
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}