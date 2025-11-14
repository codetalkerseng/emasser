package org.mitre.emasser.cli;

import org.mitre.emasser.config.WindowsCredentialStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.Console;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;
import java.util.concurrent.Callable;

import static org.fusesource.jansi.Ansi.ansi;

/**
 * Interactive configuration wizard for eMASSer
 * Supports both .env file and Windows Credential Manager
 */
@Command(
    name = "configure",
    description = "Interactive configuration wizard for eMASSer credentials"
)
public class ConfigureCommand extends BaseCommand implements Callable<Integer> {

    @Option(names = {"--secure"}, description = "Use Windows Credential Manager (recommended)")
    private boolean useSecureStorage;

    @Option(names = {"--env-file"}, description = "Use .env file (less secure)")
    private boolean useEnvFile;

    @Option(names = {"--interactive"}, description = "Interactive mode with prompts", defaultValue = "true")
    private boolean interactive;

    @Override
    public Integer call() throws Exception {
        displayInfo("eMASSer Configuration Wizard");
        System.out.println();

        // Determine storage method
        if (!useSecureStorage && !useEnvFile) {
            if (interactive) {
                useSecureStorage = promptForStorageMethod();
            } else {
                // Default to .env file for non-interactive
                useEnvFile = true;
            }
        }

        if (useSecureStorage && !WindowsCredentialStore.isWindows()) {
            displayWarning("Windows Credential Manager is only available on Windows.");
            displayInfo("Falling back to .env file configuration.");
            useEnvFile = true;
            useSecureStorage = false;
        }

        if (interactive) {
            return configureInteractive();
        } else {
            return configureNonInteractive();
        }
    }

    /**
     * Prompt user to choose storage method
     */
    private boolean promptForStorageMethod() {
        if (WindowsCredentialStore.isWindows()) {
            System.out.println(ansi().fgYellow()
                .a("Choose credential storage method:")
                .reset());
            System.out.println("  1. Windows Credential Manager (recommended - encrypted)");
            System.out.println("  2. .env file (less secure - plain text)");
            System.out.println();

            Scanner scanner = new Scanner(System.in);
            System.out.print("Enter choice [1]: ");
            String choice = scanner.nextLine().trim();

            return choice.isEmpty() || choice.equals("1");
        } else {
            displayInfo("Using .env file (Windows Credential Manager not available on this OS)");
            return false;
        }
    }

    /**
     * Interactive configuration with prompts
     */
    private Integer configureInteractive() {
        Scanner scanner = new Scanner(System.in);
        Console console = System.console();

        try {
            displayInfo("Please provide your eMASS configuration:");
            System.out.println();

            // Required fields
            String hostUrl = promptRequired(scanner, "eMASS Host URL", "emass.example.mil");
            String certPath = promptRequired(scanner, "Certificate file path (.pem)", "C:\\certs\\client.pem");
            String keyPath = promptRequired(scanner, "Private key file path (.pem)", "C:\\certs\\key.pem");

            // Password (use Console for secure input if available)
            String keyPassword;
            if (console != null) {
                char[] passwordChars = console.readPassword("Private key password: ");
                keyPassword = new String(passwordChars);
            } else {
                keyPassword = promptRequired(scanner, "Private key password", null);
            }

            String apiKey;
            if (console != null) {
                char[] apiKeyChars = console.readPassword("API Key (leave blank if not registered yet): ");
                apiKey = new String(apiKeyChars);
            } else {
                System.out.print("API Key (leave blank if not registered yet): ");
                apiKey = scanner.nextLine().trim();
            }

            // Optional fields
            System.out.println();
            displayInfo("Optional configuration:");
            String userUid = promptOptional(scanner, "User UID", "");
            String downloadDir = promptOptional(scanner, "Download directory", "eMASSerDownloads");

            // Save configuration
            if (useSecureStorage) {
                return saveToCredentialManager(hostUrl, certPath, keyPath, keyPassword, apiKey, userUid, downloadDir);
            } else {
                return saveToEnvFile(hostUrl, certPath, keyPath, keyPassword, apiKey, userUid, downloadDir);
            }

        } catch (Exception e) {
            displayError("Configuration failed: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Non-interactive configuration (generate template)
     */
    private Integer configureNonInteractive() {
        if (useEnvFile) {
            return saveEnvTemplate();
        } else {
            displayError("Non-interactive mode requires --env-file flag");
            return 1;
        }
    }

    /**
     * Save to Windows Credential Manager
     */
    private Integer saveToCredentialManager(String hostUrl, String certPath, String keyPath,
                                            String keyPassword, String apiKey, String userUid,
                                            String downloadDir) {
        try {
            displayInfo("Saving to Windows Credential Manager...");

            WindowsCredentialStore.storeCredential("EMASSER_HOST_URL", hostUrl);
            WindowsCredentialStore.storeCredential("EMASSER_CERT_FILE_PATH", certPath);
            WindowsCredentialStore.storeCredential("EMASSER_KEY_FILE_PATH", keyPath);
            WindowsCredentialStore.storeCredential("EMASSER_KEY_FILE_PASSWORD", keyPassword);

            if (apiKey != null && !apiKey.isEmpty()) {
                WindowsCredentialStore.storeCredential("EMASSER_API_KEY", apiKey);
            }
            if (userUid != null && !userUid.isEmpty()) {
                WindowsCredentialStore.storeCredential("EMASSER_USER_UID", userUid);
            }
            if (downloadDir != null && !downloadDir.isEmpty()) {
                WindowsCredentialStore.storeCredential("EMASSER_DOWNLOAD_DIR", downloadDir);
            }

            // Create a marker file to indicate secure storage is being used
            Path markerFile = Paths.get(".emasser-secure");
            Files.writeString(markerFile, "Using Windows Credential Manager\n");

            displaySuccess("✓ Configuration saved securely to Windows Credential Manager!");
            System.out.println();
            displayInfo("Your credentials are encrypted and stored in Windows Credential Manager.");
            displayInfo("To view: Control Panel > Credential Manager > Windows Credentials");
            System.out.println();

            if (apiKey == null || apiKey.isEmpty()) {
                displayWarning("Note: You haven't set an API key yet.");
                displayInfo("Run this command to register and get your API key:");
                displayInfo("  emasser post register -f register.json");
            }

            return 0;

        } catch (IOException e) {
            displayError("Failed to save to Credential Manager: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Save to .env file
     */
    private Integer saveToEnvFile(String hostUrl, String certPath, String keyPath,
                                  String keyPassword, String apiKey, String userUid,
                                  String downloadDir) {
        try {
            StringBuilder envContent = new StringBuilder();
            envContent.append("# eMASSer Configuration File\n");
            envContent.append("# Generated: ").append(java.time.LocalDateTime.now()).append("\n");
            envContent.append("# WARNING: This file contains sensitive credentials in plain text!\n");
            envContent.append("# Keep it secure and never commit to version control.\n\n");

            envContent.append("# Required Configuration\n");
            envContent.append("EMASSER_HOST_URL=").append(hostUrl).append("\n");
            envContent.append("EMASSER_CERT_FILE_PATH=").append(certPath).append("\n");
            envContent.append("EMASSER_KEY_FILE_PATH=").append(keyPath).append("\n");
            envContent.append("EMASSER_KEY_FILE_PASSWORD=").append(keyPassword).append("\n");

            if (apiKey != null && !apiKey.isEmpty()) {
                envContent.append("EMASSER_API_KEY=").append(apiKey).append("\n");
            } else {
                envContent.append("# EMASSER_API_KEY=<Get this by running: emasser post register>\n");
            }

            envContent.append("\n# Optional Configuration\n");
            if (userUid != null && !userUid.isEmpty()) {
                envContent.append("EMASSER_USER_UID=").append(userUid).append("\n");
            }

            envContent.append("EMASSER_DOWNLOAD_DIR=").append(downloadDir).append("\n");
            envContent.append("EMASSER_CLIENT_SIDE_VALIDATION=true\n");
            envContent.append("EMASSER_VERIFY_SSL=true\n");
            envContent.append("EMASSER_VERIFY_SSL_HOST=true\n");
            envContent.append("EMASSER_DEBUGGING=false\n");

            Path envPath = Paths.get(".env");
            Files.writeString(envPath, envContent.toString());

            // Set file permissions to owner-only on Unix systems
            try {
                if (!System.getProperty("os.name").toLowerCase().contains("windows")) {
                    Files.setPosixFilePermissions(envPath,
                        java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                }
            } catch (Exception e) {
                // Ignore on Windows
            }

            displaySuccess("✓ Configuration saved to .env file!");
            System.out.println();
            displayWarning("⚠ SECURITY WARNING:");
            displayWarning("The .env file contains sensitive credentials in plain text.");
            displayWarning("For better security, consider using Windows Credential Manager:");
            displayWarning("  emasser configure --secure");
            System.out.println();

            if (apiKey == null || apiKey.isEmpty()) {
                displayInfo("Note: You haven't set an API key yet.");
                displayInfo("Run this command to register and get your API key:");
                displayInfo("  emasser post register -f register.json");
            }

            return 0;

        } catch (IOException e) {
            displayError("Failed to save .env file: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Save .env template only
     */
    private Integer saveEnvTemplate() {
        String template = """
            # -----------------------------------------------------------------------------
            # Required environment variables
            EMASSER_API_KEY=<The eMASS API key (api-key)>
            EMASSER_HOST_URL=<The Full Qualified Domain Name (FQDN) for the eMASS server>
            EMASSER_KEY_FILE_PATH=<The eMASS key.pem private key file in PEM format (.pem)>
            EMASSER_CERT_FILE_PATH=<The eMASS client.pem certificate file in PEM format (.pem)>
            EMASSER_KEY_FILE_PASSWORD=<Secret phrase used to protect the encryption key>
            # Required by most eMASS instances for actionable requests (post,put,delete)
            EMASSER_USER_UID=<The eMASS User Unique Identifier (user-uid)>
            # -----------------------------------------------------------------------------
            # Optional environment variables
            EMASSER_CLIENT_SIDE_VALIDATION=true
            EMASSER_VERIFY_SSL=true
            EMASSER_VERIFY_SSL_HOST=true
            EMASSER_DEBUGGING=false
            EMASSER_CLI_DISPLAY_NULL=true
            EMASSER_EPOCH_TO_DATETIME=true
            EMASSER_DOWNLOAD_DIR=eMASSerDownloads
            """;

        try {
            Files.writeString(Paths.get(".env"), template);
            displaySuccess("✓ Template .env file created!");
            displayInfo("Please edit the .env file and fill in your credentials.");
            return 0;
        } catch (IOException e) {
            displayError("Failed to create .env file: " + e.getMessage());
            return 1;
        }
    }

    // Helper methods for prompting
    private String promptRequired(Scanner scanner, String field, String example) {
        while (true) {
            if (example != null) {
                System.out.print(field + " (e.g., " + example + "): ");
            } else {
                System.out.print(field + ": ");
            }

            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            displayError("This field is required!");
        }
    }

    private String promptOptional(Scanner scanner, String field, String defaultValue) {
        System.out.print(field + " [" + defaultValue + "]: ");
        String value = scanner.nextLine().trim();
        return value.isEmpty() ? defaultValue : value;
    }
}
