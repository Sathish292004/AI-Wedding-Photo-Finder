
package com.weddingphotofinder.automation.device;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class AndroidDeviceDetector {

    public List<String> detectDevices()
            throws IOException, InterruptedException {

        String command =
                "$devices = Get-PnpDevice -PresentOnly -ErrorAction SilentlyContinue | " +
                        "Where-Object { $_.Class -eq 'WPD' }; " +
                        "foreach ($device in $devices) { " +
                        "$ids = (Get-PnpDeviceProperty " +
                        "-InstanceId $device.InstanceId " +
                        "-KeyName 'DEVPKEY_Device_CompatibleIds' " +
                        "-ErrorAction SilentlyContinue).Data; " +
                        "if (($ids -contains 'USB\\MS_COMP_MTP') " +
                        "-or ($ids -match 'Class_06')) { " +
                        "$device.FriendlyName } }";


        Process process = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-NonInteractive",
                "-Command",
                command
        ).redirectErrorStream(true).start();

        boolean completed = process.waitFor(
                15, TimeUnit.SECONDS
        );

        if (!completed) {
            process.destroyForcibly();
            throw new IOException("MTP detection timed out.");
        }

        byte[] outputBytes;

        try (var input = process.getInputStream()) {
            outputBytes = input.readAllBytes();
        }

        String output = new String(
                outputBytes,
                StandardCharsets.UTF_8
        );

        if (process.exitValue() != 0) {
            throw new IOException(
                    "MTP detection failed: " + output
            );
        }

        List<String> devices = new ArrayList<>();

        for (String line : output.split("\\R")) {

            String name = line.trim();

            if (!name.isEmpty() && !devices.contains(name)) {
                devices.add(name);
            }
        }

        return devices;
    }

    public static void main(String[] args)
            throws IOException, InterruptedException {

        AndroidDeviceDetector detector =
                new AndroidDeviceDetector();

        List<String> devices = detector.detectDevices();

        System.out.println("CONNECTED MTP DEVICES:");

        if (devices.isEmpty()) {
            System.out.println("No compatible MTP devices found.");
        } else {
            devices.forEach(device ->
                    System.out.println("Device: " + device)
            );
        }
    }
}
