
package com.weddingphotofinder.automation;

import com.weddingphotofinder.automation.auth.AuthClient;
import com.weddingphotofinder.automation.auth.LoginResponse;
import com.weddingphotofinder.automation.device.AndroidDeviceDetector;
import com.weddingphotofinder.automation.device.MtpPhotoImportService;
import com.weddingphotofinder.automation.event.EventClient;
import com.weddingphotofinder.automation.event.EventResponse;
import com.weddingphotofinder.automation.monitoring.PhotoFolderWatcher;
import com.weddingphotofinder.automation.processing.PhotoFileReadyChecker;
import com.weddingphotofinder.automation.ui.EventSelectionFrame;
import com.weddingphotofinder.automation.ui.LoginFrame;
import com.weddingphotofinder.automation.upload.PhotoUploadClient;
import com.weddingphotofinder.automation.upload.PhotoUploadQueue;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class PhotoAutomationApplication {

    private static final Path PHOTO_FOLDER = Path.of(
            "C:\\Users\\skleg\\OneDrive\\Desktop\\WeddingPhotoTest"
    );

    private static final Path ANDROID_IMPORT_FOLDER =
            PHOTO_FOLDER.resolve("AndroidImport");

    private static final MtpPhotoImportService mtpImportService =
            new MtpPhotoImportService();

    private static final AndroidDeviceDetector deviceDetector =
            new AndroidDeviceDetector();

    // Application lifecycle references.
    private static final List<PhotoFolderWatcher> photoWatchers =
            new CopyOnWriteArrayList<>();

    private static final List<Thread> watcherThreads =
            new CopyOnWriteArrayList<>();

    private static final AtomicBoolean shutdownStarted =
            new AtomicBoolean(false);

    private static volatile PhotoUploadQueue activeUploadQueue;

    private static volatile Thread androidDeviceMonitorThread;

    private static volatile boolean androidImporterStarted = false;
    private static volatile boolean deviceMonitorStarted = false;

    public static void main(String[] args) {

        registerShutdownHook();

        SwingUtilities.invokeLater(() -> {

            AuthClient authClient = new AuthClient();

            LoginFrame loginFrame = new LoginFrame(
                    authClient,
                    PhotoAutomationApplication::loadPhotographerEvents
            );

            loginFrame.setVisible(true);
        });
    }

    private static void registerShutdownHook() {

        Runtime.getRuntime().addShutdownHook(
                new Thread(
                        PhotoAutomationApplication::shutdownApplication,
                        "photo-automation-shutdown"
                )
        );
    }

    private static void loadPhotographerEvents(
            LoginResponse loginResponse
    ) {

        System.out.println("Photographer: " + loginResponse.fullName());

        EventClient eventClient = new EventClient();

        JFrame loadingFrame = new JFrame("Loading Events");

        JLabel loadingLabel = new JLabel(
                "Loading your wedding events...",
                SwingConstants.CENTER
        );

        loadingFrame.add(loadingLabel);
        loadingFrame.setSize(350, 100);
        loadingFrame.setLocationRelativeTo(null);
        loadingFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loadingFrame.setVisible(true);

        SwingWorker<List<EventResponse>, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected List<EventResponse> doInBackground()
                            throws Exception {

                        return eventClient.getPhotographerEvents(
                                loginResponse.accessToken()
                        );
                    }

                    @Override
                    protected void done() {

                        loadingFrame.dispose();

                        try {

                            List<EventResponse> events = get();

                            System.out.println(
                                    "Events retrieved: " + events.size()
                            );

                            EventSelectionFrame eventFrame =
                                    new EventSelectionFrame(
                                            events,
                                            selectedEvent ->
                                                    startPhotoWatcher(
                                                            selectedEvent,
                                                            loginResponse
                                                    )
                                    );

                            eventFrame.setVisible(true);

                        } catch (Exception exception) {

                            showError(
                                    "Unable to load wedding events:\n"
                                            + exception.getMessage()
                            );
                        }
                    }
                };

        worker.execute();
    }

    private static void startPhotoWatcher(
            EventResponse selectedEvent,
            LoginResponse loginResponse
    ) {

        if (shutdownStarted.get()) {
            return;
        }

        System.out.println("==================================");
        System.out.println("      PHOTO AUTOMATION AGENT");
        System.out.println("==================================");

        System.out.println("Photographer: " + loginResponse.fullName());
        System.out.println("Selected Event: " + selectedEvent.eventName());
        System.out.println("Event ID: " + selectedEvent.id());

        try {

            Files.createDirectories(PHOTO_FOLDER);
            Files.createDirectories(ANDROID_IMPORT_FOLDER);

            PhotoUploadClient uploadClient = new PhotoUploadClient();

            PhotoUploadQueue uploadQueue = new PhotoUploadQueue(
                    selectedEvent.id(),
                    loginResponse.accessToken(),
                    uploadClient
            );

            activeUploadQueue = uploadQueue;

            uploadQueue.start();

            PhotoFileReadyChecker fileReadyChecker =
                    new PhotoFileReadyChecker();

            // Monitor desktop photo folder.
            startFolderWatcher(
                    PHOTO_FOLDER,
                    fileReadyChecker,
                    uploadQueue,
                    "photo-folder-watcher"
            );

            // Monitor Android imported photos.
            startFolderWatcher(
                    ANDROID_IMPORT_FOLDER,
                    fileReadyChecker,
                    uploadQueue,
                    "android-photo-folder-watcher"
            );



            System.out.println("Desktop photo monitoring started.");
            System.out.println("Android photo import folder ready.");

            // Continuously detect Android USB devices.
            startAndroidDeviceMonitor();

        } catch (Exception exception) {

            System.err.println(
                    "Unable to start photo automation: "
                            + exception.getMessage()
            );

            exception.printStackTrace();

            shutdownApplication();
        }
    }

    private static synchronized void startAndroidDeviceMonitor() {

        if (deviceMonitorStarted || shutdownStarted.get()) {
            return;
        }

        deviceMonitorStarted = true;

        Thread monitorThread = new Thread(() -> {

            boolean noDeviceMessageShown = false;

            System.out.println(
                    "Android device monitor started."
            );

            while (!androidImporterStarted &&
                    !shutdownStarted.get() &&
                    !Thread.currentThread().isInterrupted()) {

                try {

                    List<String> devices =
                            deviceDetector.detectDevices();

                    if (devices.isEmpty()) {

                        if (!noDeviceMessageShown) {

                            System.out.println(
                                    "No Android MTP devices connected."
                            );

                            System.out.println(
                                    "Waiting for Android USB connection..."
                            );

                            noDeviceMessageShown = true;
                        }

                    } else {

                        System.out.println(
                                "Android MTP device detected."
                        );

                        String selectedDevice =
                                selectAndroidDevice(devices);

                        if (shutdownStarted.get()) {
                            return;
                        }

                        if (selectedDevice == null) {

                            System.out.println(
                                    "Device selection cancelled. "
                                            + "Waiting for another detection cycle."
                            );

                        } else {

                            System.out.println(
                                    "Selected Android device: "
                                            + selectedDevice
                            );

                            mtpImportService.start(
                                    selectedDevice,
                                    ANDROID_IMPORT_FOLDER
                            );

                            if (shutdownStarted.get()) {
                                mtpImportService.stop();
                                return;
                            }

                            androidImporterStarted = true;

                            System.out.println(
                                    "Android USB photo import started."
                            );

                            return;
                        }
                    }

                    Thread.sleep(5000);

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                } catch (Exception exception) {

                    System.err.println(
                            "Android device detection failed: "
                                    + exception.getMessage()
                    );

                    try {
                        Thread.sleep(5000);

                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                    }
                }
            }

        });

        monitorThread.setName("android-device-monitor");
        monitorThread.setDaemon(true);

        androidDeviceMonitorThread = monitorThread;

        monitorThread.start();
    }

    private static String selectAndroidDevice(List<String> devices)
            throws Exception {

        if (devices.size() == 1) {
            return devices.get(0);
        }

        AtomicReference<String> selectedDevice =
                new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {

            selectedDevice.set((String)
                    JOptionPane.showInputDialog(
                            null,
                            "Select an Android device:",
                            "Android Device Selection",
                            JOptionPane.QUESTION_MESSAGE,
                            null,
                            devices.toArray(),
                            devices.get(0)
                    )
            );
        });

        return selectedDevice.get();
    }

    private static void startFolderWatcher(
            Path folder,
            PhotoFileReadyChecker checker,
            PhotoUploadQueue queue,
            String threadName
    ) throws Exception {

        PhotoFolderWatcher watcher = new PhotoFolderWatcher(
                folder,
                checker,
                queue
        );

        photoWatchers.add(watcher);

        Thread thread = new Thread(() -> {

            try {

                watcher.startWatching();

            } catch (Exception exception) {

                if (!shutdownStarted.get()) {

                    System.err.println(
                            threadName + " failed: "
                                    + exception.getMessage()
                    );
                }
            }
        });

        thread.setName(threadName);
        thread.setDaemon(false);

        watcherThreads.add(thread);

        thread.start();
    }

    private static void shutdownApplication() {

        if (!shutdownStarted.compareAndSet(false, true)) {
            return;
        }

        System.out.println();
        System.out.println("==================================");
        System.out.println("  PHOTO AUTOMATION SHUTDOWN");
        System.out.println("==================================");

        // 1. Stop Android device monitoring.
        System.out.println("Stopping Android device monitor...");

        Thread monitorThread = androidDeviceMonitorThread;

        if (monitorThread != null) {

            monitorThread.interrupt();

            try {
                monitorThread.join(
                        TimeUnit.SECONDS.toMillis(5)
                );

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        // 2. Stop desktop and Android folder watchers.
        System.out.println("Stopping photo folder watchers...");

        for (PhotoFolderWatcher watcher : photoWatchers) {
            watcher.stop();
        }

        for (Thread thread : watcherThreads) {

            thread.interrupt();

            try {
                thread.join(
                        TimeUnit.SECONDS.toMillis(5)
                );

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        // 3. Stop Android USB importer.
        System.out.println("Stopping Android MTP importer...");

        mtpImportService.stop();


        // 5. Finish pending uploads.
        System.out.println("Stopping photo upload queue...");

        PhotoUploadQueue queue = activeUploadQueue;

        if (queue != null) {
            queue.stop();
        }

        System.out.println(
                "Photo automation shutdown completed."
        );
    }

    private static void showError(String message) {

        JOptionPane.showMessageDialog(
                null,
                message,
                "Photo Automation Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
