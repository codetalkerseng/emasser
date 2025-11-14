package org.mitre.emasser.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Windows Credential Manager integration for secure credential storage
 * Uses cmdkey.exe to interact with Windows Credential Manager
 */
public class WindowsCredentialStore {

    private static final String TARGET_PREFIX = "emasser:";

    /**
     * Store a credential in Windows Credential Manager
     */
    public static void storeCredential(String key, String value) throws IOException {
        String target = TARGET_PREFIX + key;

        ProcessBuilder pb = new ProcessBuilder(
            "cmdkey",
            "/generic:" + target,
            "/user:" + key,
            "/pass:" + value
        );

        Process process = pb.start();
        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("Failed to store credential: " + key);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while storing credential", e);
        }
    }

    /**
     * Retrieve a credential from Windows Credential Manager
     */
    public static String retrieveCredential(String key) throws IOException {
        String target = TARGET_PREFIX + key;

        // Use PowerShell to retrieve the credential
        String psCommand = String.format(
            "(cmdkey /list:\"%s\" | Select-String -Pattern \"User: (.+)\").Matches.Groups[1].Value",
            target
        );

        ProcessBuilder pb = new ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-Command",
            psCommand
        );

        Process process = pb.start();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String result = reader.readLine();
            int exitCode = process.waitFor();

            if (exitCode == 0 && result != null && !result.trim().isEmpty()) {
                return result.trim();
            }
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while retrieving credential", e);
        }
    }

    /**
     * Delete a credential from Windows Credential Manager
     */
    public static void deleteCredential(String key) throws IOException {
        String target = TARGET_PREFIX + key;

        ProcessBuilder pb = new ProcessBuilder(
            "cmdkey",
            "/delete:" + target
        );

        Process process = pb.start();
        try {
            process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while deleting credential", e);
        }
    }

    /**
     * Check if running on Windows
     */
    public static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    /**
     * Check if a credential exists
     */
    public static boolean hasCredential(String key) {
        try {
            return retrieveCredential(key) != null;
        } catch (IOException e) {
            return false;
        }
    }
}
