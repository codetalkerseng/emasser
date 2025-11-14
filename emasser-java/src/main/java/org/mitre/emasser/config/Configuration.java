package org.mitre.emasser.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.fusesource.jansi.Ansi;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.fusesource.jansi.Ansi.ansi;

/**
 * Configuration manager for eMASSer CLI
 * Handles loading and validation of environment variables from .env file
 */
public class Configuration {

    private final Dotenv dotenv;

    // Required configuration
    private final String apiKey;
    private final String hostUrl;
    private final String keyFilePath;
    private final String certFilePath;
    private final String keyFilePassword;

    // Optional configuration
    private final String userUid;
    private final boolean clientSideValidation;
    private final boolean verifySsl;
    private final boolean verifySslHost;
    private final boolean debugging;
    private final boolean displayNull;
    private final boolean epochToDatetime;
    private final String downloadDir;

    public Configuration() throws ConfigurationException {
        // Check if using Windows Credential Manager (secure storage)
        Path secureMarker = Paths.get(System.getProperty("user.dir"), ".emasser-secure");
        boolean useSecureStorage = Files.exists(secureMarker) && WindowsCredentialStore.isWindows();

        // Load .env file from current directory (if not using secure storage)
        if (!useSecureStorage) {
            Path envPath = Paths.get(System.getProperty("user.dir"), ".env");

            if (Files.exists(envPath)) {
                this.dotenv = Dotenv.configure()
                    .directory(System.getProperty("user.dir"))
                    .filename(".env")
                    .ignoreIfMissing()
                    .load();
            } else {
                this.dotenv = Dotenv.configure()
                    .ignoreIfMissing()
                    .systemProperties()
                    .load();
            }
        } else {
            // Using secure storage, dotenv will be null
            this.dotenv = null;
        }

        // Load required variables (from secure storage or .env)
        this.apiKey = getRequiredEnv("EMASSER_API_KEY", useSecureStorage);
        this.hostUrl = getRequiredEnv("EMASSER_HOST_URL", useSecureStorage);
        this.keyFilePath = getRequiredEnv("EMASSER_KEY_FILE_PATH", useSecureStorage);
        this.certFilePath = getRequiredEnv("EMASSER_CERT_FILE_PATH", useSecureStorage);
        this.keyFilePassword = getRequiredEnv("EMASSER_KEY_FILE_PASSWORD", useSecureStorage);

        // Load optional variables
        this.userUid = getOptionalEnv("EMASSER_USER_UID", "", useSecureStorage);
        this.clientSideValidation = getBooleanEnv("EMASSER_CLIENT_SIDE_VALIDATION", true, useSecureStorage);
        this.verifySsl = getBooleanEnv("EMASSER_VERIFY_SSL", true, useSecureStorage);
        this.verifySslHost = getBooleanEnv("EMASSER_VERIFY_SSL_HOST", true, useSecureStorage);
        this.debugging = getBooleanEnv("EMASSER_DEBUGGING", false, useSecureStorage);
        this.displayNull = getBooleanEnv("EMASSER_CLI_DISPLAY_NULL", true, useSecureStorage);
        this.epochToDatetime = getBooleanEnv("EMASSER_EPOCH_TO_DATETIME", true, useSecureStorage);
        this.downloadDir = getOptionalEnv("EMASSER_DOWNLOAD_DIR", "eMASSerDownloads", useSecureStorage);

        // Validate certificate files exist
        validateFileExists(keyFilePath, "Key file");
        validateFileExists(certFilePath, "Certificate file");

        // Create download directory if it doesn't exist
        createDownloadDirectory();
    }

    private String getRequiredEnv(String key, boolean useSecureStorage) throws ConfigurationException {
        String value = null;

        if (useSecureStorage) {
            try {
                value = WindowsCredentialStore.retrieveCredential(key);
            } catch (Exception e) {
                throw new ConfigurationException("Failed to retrieve credential from secure storage: " + key, e);
            }
        } else {
            value = dotenv != null ? dotenv.get(key) : System.getenv(key);
        }

        if (value == null || value.trim().isEmpty()) {
            throw new ConfigurationException("Required environment variable not set: " + key);
        }
        return value.trim();
    }

    private String getOptionalEnv(String key, String defaultValue, boolean useSecureStorage) {
        String value = null;

        if (useSecureStorage) {
            try {
                value = WindowsCredentialStore.retrieveCredential(key);
            } catch (Exception e) {
                // Ignore, use default value
            }
        } else {
            value = dotenv != null ? dotenv.get(key) : System.getenv(key);
        }

        return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
    }

    private boolean getBooleanEnv(String key, boolean defaultValue, boolean useSecureStorage) {
        String value = null;

        if (useSecureStorage) {
            try {
                value = WindowsCredentialStore.retrieveCredential(key);
            } catch (Exception e) {
                // Ignore, use default value
            }
        } else {
            value = dotenv != null ? dotenv.get(key) : System.getenv(key);
        }

        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value.trim());
    }

    private void validateFileExists(String filePath, String fileType) throws ConfigurationException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new ConfigurationException(fileType + " not found: " + filePath);
        }
        if (!file.canRead()) {
            throw new ConfigurationException(fileType + " is not readable: " + filePath);
        }
    }

    private void createDownloadDirectory() {
        try {
            Path downloadPath = Paths.get(downloadDir);
            if (!Files.exists(downloadPath)) {
                Files.createDirectories(downloadPath);
            }
        } catch (Exception e) {
            System.err.println(ansi().fgRed()
                .a("Warning: Could not create download directory: " + downloadDir)
                .reset());
        }
    }

    // Getters
    public String getApiKey() { return apiKey; }
    public String getHostUrl() { return hostUrl; }
    public String getKeyFilePath() { return keyFilePath; }
    public String getCertFilePath() { return certFilePath; }
    public String getKeyFilePassword() { return keyFilePassword; }
    public String getUserUid() { return userUid; }
    public boolean isClientSideValidation() { return clientSideValidation; }
    public boolean isVerifySsl() { return verifySsl; }
    public boolean isVerifySslHost() { return verifySslHost; }
    public boolean isDebugging() { return debugging; }
    public boolean isDisplayNull() { return displayNull; }
    public boolean isEpochToDatetime() { return epochToDatetime; }
    public String getDownloadDir() { return downloadDir; }

    /**
     * Display help message for environment variables
     */
    public static void displayEnvHelp() {
        System.out.println(ansi().fgYellow()
            .a("Create (or update) the configuration (.env) file and place it in the root directory where the emasser command is executed")
            .reset());
        System.out.println(ansi().fgYellow().a("Required environment variables:").reset());
        System.out.println(ansi().fgGreen().a("  export EMASSER_API_KEY=<API key>").reset());
        System.out.println(ansi().fgGreen().a("  export EMASSER_HOST_URL=<FQDN of the eMASS server>").reset());
        System.out.println(ansi().fgGreen().a("  export EMASSER_KEY_FILE_PATH=<Path to your eMASS key in PEM format>").reset());
        System.out.println(ansi().fgGreen().a("  export EMASSER_CERT_FILE_PATH=<Path to your eMASS certificate in PEM format>").reset());
        System.out.println(ansi().fgGreen().a("  export EMASSER_KEY_FILE_PASSWORD=<password for the key given in EMASSER_KEY_FILE_PATH>").reset());
        System.out.println(ansi().fgYellow().a("Note: ").reset().toString() +
            ansi().fgCyan().a("EMASSER_API_KEY is acquired by invoking the \"emasser post register cert\" API command").reset());
        System.out.println();
        System.out.println(ansi().fgYellow()
            .a("Actionable (POST,PUT,DELETE) variable required by some eMASS instances:")
            .reset());
        System.out.println(ansi().fgGreen()
            .a("  export EMASSER_USER_UID=<unique identifier of the eMASS user EMASSER_API_KEY belongs to>")
            .reset());
    }

    /**
     * Display PKI certificate help
     */
    public static void displayPkiHelp() {
        System.out.println(ansi().fgYellow().a("eMASSer PKI Certificate Requirements:").reset());
        System.out.println(ansi().fgCyan()
            .a("eMASSer uses a client (signed certificate) and key (private key for the certificate) certificates for eMASS authentication.")
            .reset());
        System.out.println(ansi().fgCyan()
            .a("Both files are a .pem (Privacy-Enhanced Mail) text-based containers using base-64 encoding. The key file requires a passphrase.")
            .reset());
        System.out.println();
        System.out.println(ansi().fgYellow().a("The following variables must be provided on the .env (configuration) file:").reset());
        System.out.println(ansi().fgCyan().a("  EMASSER_HOST_URL          - The eMASS host URL").reset());
        System.out.println(ansi().fgCyan().a("  EMASSER_CERT_FILE_PATH    - The client certificate (.pem) file (full path is required)").reset());
        System.out.println(ansi().fgCyan().a("  EMASSER_KEY_FILE_PATH     - The private key for the certificate (.pem) file (full path is required)").reset());
        System.out.println(ansi().fgCyan().a("  EMASSER_KEY_FILE_PASSWORD - The key file passphrase value if the key file password has been set").reset());
        System.out.println(ansi().fgCyan().a("  EMASSER_USER_UID*         - The eMASS User Unique Identifier (user-uid)").reset());
        System.out.println(ansi().fgGreen()
            .a("* Certain eMASS integrations may require the EMASSER_USER_UID variable for actionable (POST,PUT,DELETE) endpoint calls.")
            .reset());
        System.out.println(ansi().fgRed()
            .a("IMPORTANT: If using a self signed certificate in the certificate chain the optional \"EMASSER_VERIFY_SSL\" variable must be set to false.")
            .reset());
    }
}
