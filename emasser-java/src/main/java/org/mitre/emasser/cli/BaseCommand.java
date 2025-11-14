package org.mitre.emasser.cli;

import org.mitre.emasser.config.Configuration;
import org.mitre.emasser.config.ConfigurationException;
import org.mitre.emasser.config.PKIAuthenticator;
import okhttp3.OkHttpClient;

import static org.fusesource.jansi.Ansi.ansi;

/**
 * Base class for all command implementations
 * Provides common functionality for configuration and API client setup
 */
public abstract class BaseCommand {

    protected Configuration config;
    protected PKIAuthenticator authenticator;
    protected OkHttpClient httpClient;

    /**
     * Initialize configuration and authentication
     */
    protected void initialize() throws Exception {
        try {
            this.config = new Configuration();
            this.authenticator = new PKIAuthenticator(config);
            this.httpClient = authenticator.createHttpClient();
        } catch (ConfigurationException e) {
            System.err.println(ansi().fgRed().a("\nConfiguration Error: " + e.getMessage()).reset());
            System.err.println();
            Configuration.displayEnvHelp();
            throw e;
        } catch (Exception e) {
            System.err.println(ansi().fgRed().a("\nInitialization Error: " + e.getMessage()).reset());
            throw e;
        }
    }

    /**
     * Get the base URL for API calls
     */
    protected String getBaseUrl() {
        return "https://" + config.getHostUrl() + "/api";
    }

    /**
     * Format and display success message
     */
    protected void displaySuccess(String message) {
        System.out.println(ansi().fgGreen().a(message).reset());
    }

    /**
     * Format and display error message
     */
    protected void displayError(String message) {
        System.err.println(ansi().fgRed().a(message).reset());
    }

    /**
     * Format and display warning message
     */
    protected void displayWarning(String message) {
        System.out.println(ansi().fgYellow().a(message).reset());
    }

    /**
     * Format and display info message
     */
    protected void displayInfo(String message) {
        System.out.println(ansi().fgCyan().a(message).reset());
    }
}
