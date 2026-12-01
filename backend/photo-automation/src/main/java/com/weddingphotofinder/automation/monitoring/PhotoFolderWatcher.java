
package com.weddingphotofinder.automation.monitoring;

import com.weddingphotofinder.automation.processing.PhotoFileReadyChecker;
import com.weddingphotofinder.automation.upload.PhotoUploadQueue;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

import static java.nio.file.StandardWatchEventKinds.*;

public class PhotoFolderWatcher {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of(".jpg", ".jpeg", ".png");

    private final Path folderPath;
    private final PhotoFileReadyChecker fileReadyChecker;
    private final PhotoUploadQueue uploadQueue;

    private final Set<Path> detectedFiles =
            ConcurrentHashMap.newKeySet();

    private final ExecutorService processingExecutor =
            Executors.newFixedThreadPool(4);

    private volatile WatchService watchService;
    private volatile boolean running = false;

    public PhotoFolderWatcher(
            Path folderPath,
            PhotoFileReadyChecker fileReadyChecker,
            PhotoUploadQueue uploadQueue
    ) {
        this.folderPath = folderPath.toAbsolutePath().normalize();
        this.fileReadyChecker = fileReadyChecker;
        this.uploadQueue = uploadQueue;
    }

    public void startWatching() throws IOException {

        if (!Files.isDirectory(folderPath)) {
            throw new IllegalArgumentException(
                    "Folder does not exist: " + folderPath
            );
        }

        if (running) {
            System.out.println("Folder watcher is already running: " + folderPath);
            return;
        }

        WatchService service =
                FileSystems.getDefault().newWatchService();

        try {

            folderPath.register(
                    service,
                    ENTRY_CREATE,
                    ENTRY_MODIFY
            );

            watchService = service;
            running = true;

            System.out.println(
                    "Watching photo folder: " + folderPath
            );

            while (running &&
                    !Thread.currentThread().isInterrupted()) {

                WatchKey watchKey;

                try {
                    watchKey = service.take();

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();
                    break;

                } catch (ClosedWatchServiceException exception) {

                    break;
                }

                for (WatchEvent<?> event : watchKey.pollEvents()) {

                    if (event.kind() == OVERFLOW) {
                        continue;
                    }

                    Path fileName = (Path) event.context();

                    Path filePath = folderPath.resolve(fileName)
                            .toAbsolutePath()
                            .normalize();

                    String name = fileName.toString().toLowerCase();

                    boolean supported = ALLOWED_EXTENSIONS.stream()
                            .anyMatch(name::endsWith);

                    if (!supported ||
                            !Files.isRegularFile(filePath)) {
                        continue;
                    }

                    if (detectedFiles.add(filePath)) {

                        try {

                            processingExecutor.submit(() -> {

                                try {

                                    boolean ready =
                                            fileReadyChecker.waitUntilReady(filePath);

                                    if (ready) {

                                        uploadQueue.addPhoto(filePath);

                                    } else {

                                        detectedFiles.remove(filePath);

                                        System.err.println(
                                                "Photo transfer timed out: "
                                                        + fileName
                                        );
                                    }

                                } catch (InterruptedException exception) {

                                    detectedFiles.remove(filePath);

                                    Thread.currentThread().interrupt();

                                } catch (RuntimeException exception) {

                                    detectedFiles.remove(filePath);

                                    System.err.println(
                                            "Photo processing failed: "
                                                    + exception.getMessage()
                                    );
                                }
                            });

                        } catch (RejectedExecutionException exception) {

                            detectedFiles.remove(filePath);

                            System.err.println(
                                    "Photo processing rejected because watcher is stopping."
                            );
                        }
                    }
                }

                if (!watchKey.reset()) {
                    break;
                }
            }

        } finally {

            running = false;
            watchService = null;

            try {
                service.close();
            } catch (IOException exception) {
                System.err.println(
                        "Error closing photo WatchService: "
                                + exception.getMessage()
                );
            }

            processingExecutor.shutdownNow();

            System.out.println(
                    "Photo folder watcher stopped: " + folderPath
            );
        }
    }

    public void stop() {

        running = false;

        WatchService service = watchService;

        if (service != null) {

            try {
                service.close();

            } catch (IOException exception) {

                System.err.println(
                        "Error closing WatchService: "
                                + exception.getMessage()
                );
            }
        }

        processingExecutor.shutdownNow();

        System.out.println(
                "Stopping photo folder watcher: " + folderPath
        );
    }

    public boolean isRunning() {
        return running;
    }
}
