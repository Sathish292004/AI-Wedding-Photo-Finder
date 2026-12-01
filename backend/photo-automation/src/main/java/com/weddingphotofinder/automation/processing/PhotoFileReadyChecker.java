
package com.weddingphotofinder.automation.processing;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class PhotoFileReadyChecker {

    private static final int REQUIRED_STABLE_CHECKS = 3;

    private static final long CHECK_INTERVAL_MS = 1000;

    private static final long MAX_WAIT_TIME_MS = 120_000;

    public boolean waitUntilReady(Path filePath)
            throws InterruptedException {

        long previousSize = -1;
        int stableChecks = 0;

        long startTime = System.currentTimeMillis();

        System.out.println(
                "Checking photo transfer: " + filePath.getFileName()
        );

        while (System.currentTimeMillis() - startTime
                < MAX_WAIT_TIME_MS) {

            try {
                if (!Files.exists(filePath)
                        || !Files.isRegularFile(filePath)) {

                    stableChecks = 0;
                    previousSize = -1;

                } else {

                    long currentSize = Files.size(filePath);

                    if (currentSize <= 0) {

                        stableChecks = 0;
                        previousSize = currentSize;

                    } else if (currentSize == previousSize) {

                        stableChecks++;

                    } else {

                        stableChecks = 0;
                    }

                    previousSize = currentSize;

                    if (stableChecks >= REQUIRED_STABLE_CHECKS
                            && isReadable(filePath)) {

                        System.out.println(
                                "Photo transfer completed: "
                                        + filePath.getFileName()
                        );

                        return true;
                    }
                }

            } catch (IOException exception) {

                stableChecks = 0;
                previousSize = -1;
            }

            Thread.sleep(CHECK_INTERVAL_MS);
        }

        System.out.println(
                "Photo transfer timed out: " + filePath.getFileName()
        );

        return false;
    }

    private boolean isReadable(Path filePath) {

        try (InputStream inputStream =
                     Files.newInputStream(filePath)) {

            return inputStream.read() != -1;

        } catch (IOException exception) {

            return false;
        }
    }
}
