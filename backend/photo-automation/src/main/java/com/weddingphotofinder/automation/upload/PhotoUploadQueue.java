
package com.weddingphotofinder.automation.upload;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class PhotoUploadQueue {

    private static final int MAX_RETRIES = 3;
    private static final int SHUTDOWN_WAIT_SECONDS = 60;

    private final BlockingQueue<Path> uploadQueue =
            new LinkedBlockingQueue<>();

    private final ExecutorService uploadExecutor =
            Executors.newSingleThreadExecutor();

    private final PhotoUploadClient uploadClient;

    private final UUID eventId;
    private final String accessToken;

    private volatile boolean running = false;
    private boolean started = false;

    public PhotoUploadQueue(
            UUID eventId,
            String accessToken,
            PhotoUploadClient uploadClient
    ) {
        this.eventId = eventId;
        this.accessToken = accessToken;
        this.uploadClient = uploadClient;
    }

    public synchronized void start() {

        if (started) {
            return;
        }

        started = true;
        running = true;

        uploadExecutor.submit(this::processQueue);

        System.out.println("Photo upload queue started.");
    }

    public synchronized void addPhoto(Path photoPath) {

        if (!running) {
            System.err.println(
                    "Upload queue is stopping. Photo rejected: " + photoPath
            );
            return;
        }

        boolean added = uploadQueue.offer(photoPath);

        if (added) {
            System.out.println(
                    "Photo added to upload queue: "
                            + photoPath.getFileName()
            );
        }
    }

    private void processQueue() {

        while (running || !uploadQueue.isEmpty()) {

            try {

                Path photoPath = uploadQueue.poll(
                        1,
                        TimeUnit.SECONDS
                );

                if (photoPath == null) {
                    continue;
                }

                if (!Files.isRegularFile(photoPath)) {

                    System.err.println(
                            "Photo no longer exists: " + photoPath
                    );

                    continue;
                }

                uploadWithRetry(photoPath);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();
                break;
            }
        }

    }

    private void uploadWithRetry(Path photoPath) {

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {

            try {

                uploadClient.uploadPhoto(
                        photoPath,
                        eventId,
                        accessToken
                );

                return;

            } catch (IOException exception) {

                System.err.println(
                        "Upload failed: " + exception.getMessage()
                );

                if (attempt < MAX_RETRIES) {

                    try {
                        Thread.sleep(2000L * attempt);

                    } catch (InterruptedException interruptedException) {

                        Thread.currentThread().interrupt();
                        return;
                    }
                }

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();
                return;
            }
        }

        System.err.println(
                "Upload permanently failed after "
                        + MAX_RETRIES + " attempts: "
                        + photoPath.getFileName()
        );
    }

    public synchronized void stop() {

        if (!started || uploadExecutor.isShutdown()) {
            return;
        }

        // Prevent new photos from entering the queue.
        running = false;

        // Allow the worker to finish existing uploads.
        uploadExecutor.shutdown();

        try {

            boolean completed = uploadExecutor.awaitTermination(
                    SHUTDOWN_WAIT_SECONDS,
                    TimeUnit.SECONDS
            );

            if (!completed) {

                System.err.println(
                        "Upload shutdown timeout reached. "
                                + "Forcing worker shutdown."
                );

                int pendingUploads = uploadQueue.size();

                uploadExecutor.shutdownNow();

                System.err.println(
                        "Uploads still pending: " + pendingUploads
                );

            } else {

                System.out.println(
                        "All queued upload tasks have finished."
                );
            }

        } catch (InterruptedException exception) {

            uploadExecutor.shutdownNow();

            Thread.currentThread().interrupt();

            System.err.println(
                    "Interrupted while stopping upload queue."
            );
        }
    }

    public int getPendingUploadCount() {
        return uploadQueue.size();
    }

    public boolean isRunning() {
        return running;
    }
}
