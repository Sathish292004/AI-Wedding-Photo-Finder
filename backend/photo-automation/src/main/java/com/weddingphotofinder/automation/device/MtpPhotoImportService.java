
package com.weddingphotofinder.automation.device;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MtpPhotoImportService {

    private volatile Process importerProcess;

    private Thread outputThread;
    private Thread shutdownHook;

    public synchronized void start(
            String deviceName,
            Path importFolder
    ) throws IOException {

        // Prevent multiple importer processes.
        if (importerProcess != null && importerProcess.isAlive()) {
            System.out.println("Android MTP importer is already running.");
            return;
        }

        Path scriptPath = Path.of(
                "src",
                "main",
                "resources",
                "scripts",
                "mtp-photo-importer.ps1"
        ).toAbsolutePath().normalize();

        if (!Files.isRegularFile(scriptPath)) {
            throw new IOException(
                    "MTP importer script not found: " + scriptPath
            );
        }

        Files.createDirectories(importFolder);

        ProcessBuilder processBuilder = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy",
                "Bypass",
                "-File",
                scriptPath.toString(),
                "-DeviceName",
                deviceName,
                "-ImportFolder",
                importFolder.toAbsolutePath().normalize().toString()
        );

        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        importerProcess = process;

        // Register automatic cleanup when Java exits.
        registerShutdownHook();

        // Capture this specific process instead of using the mutable field.
        outputThread = new Thread(() -> {

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            process.getInputStream(),
                            StandardCharsets.UTF_8
                    ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    System.out.println("[ANDROID IMPORT] " + line);
                }

            } catch (IOException exception) {

                if (process.isAlive()) {
                    System.err.println(
                            "MTP importer output error: "
                                    + exception.getMessage()
                    );
                }
            }

        });

        outputThread.setName("mtp-import-output");
        outputThread.setDaemon(true);
        outputThread.start();

        System.out.println("Android MTP importer started.");
    }

    private synchronized void registerShutdownHook() {

        if (shutdownHook != null) {
            return;
        }

        shutdownHook = new Thread(
                this::stop,
                "mtp-import-shutdown"
        );

        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    public synchronized void stop() {

        Process process = importerProcess;

        if (process == null) {
            return;
        }

        if (!process.isAlive()) {
            importerProcess = null;
            return;
        }

        System.out.println("Stopping Android MTP importer...");

        // Capture child processes before terminating PowerShell.
        List<ProcessHandle> descendants =
                process.toHandle()
                        .descendants()
                        .toList();

        try {

            process.destroy();

            if (!process.waitFor(5, TimeUnit.SECONDS)) {

                System.out.println(
                        "MTP importer did not stop gracefully. Forcing shutdown."
                );

                for (ProcessHandle child : descendants) {
                    if (child.isAlive()) {
                        child.destroyForcibly();
                    }
                }

                process.destroyForcibly();

                process.waitFor(5, TimeUnit.SECONDS);
            }

            // Clean up any remaining child processes.
            for (ProcessHandle child : descendants) {
                if (child.isAlive()) {
                    child.destroyForcibly();
                }
            }

            System.out.println("Android MTP importer stopped.");

        } catch (InterruptedException exception) {

            process.destroyForcibly();

            for (ProcessHandle child : descendants) {
                if (child.isAlive()) {
                    child.destroyForcibly();
                }
            }

            Thread.currentThread().interrupt();

            System.err.println(
                    "Interrupted while stopping MTP importer."
            );

        } finally {

            importerProcess = null;
        }
    }

    public boolean isRunning() {

        Process process = importerProcess;

        return process != null && process.isAlive();
    }
}
