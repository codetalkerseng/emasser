package org.mitre.emasser.cli;

import org.fusesource.jansi.AnsiConsole;
import org.mitre.emasser.config.Configuration;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import static org.fusesource.jansi.Ansi.ansi;

/**
 * Main entry point for eMASSer CLI
 */
@Command(
    name = "emasser",
    description = "Enterprise Mission Assurance Support Service (eMASS) CLI",
    mixinStandardHelpOptions = true,
    version = "1.0.0",
    subcommands = {
        GetCommand.class,
        PostCommand.class,
        PutCommand.class,
        DeleteCommand.class,
        ConfigureCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class EmasserCLI implements Runnable {

    @Option(names = {"-v", "--version"}, versionHelp = true, description = "Display version information")
    boolean versionRequested;

    @Option(names = {"--auth"}, description = "Display authentication/authorization information")
    boolean authRequested;

    @Option(names = {"--configure"}, description = "Generate .env configuration file")
    boolean configureRequested;

    @Option(names = {"--hello"}, description = "Greet the user", hidden = true)
    boolean helloRequested;

    public static void main(String[] args) {
        // Initialize JANSI for Windows console color support
        AnsiConsole.systemInstall();

        int exitCode;
        try {
            CommandLine cmd = new CommandLine(new EmasserCLI());
            exitCode = cmd.execute(args);
        } finally {
            AnsiConsole.systemUninstall();
        }

        System.exit(exitCode);
    }

    @Override
    public void run() {
        if (helloRequested) {
            displayHello();
        } else if (authRequested) {
            displayAuthHelp();
        } else if (configureRequested) {
            generateConfiguration();
        } else {
            // Display default help
            displayDefaultHelp();
        }
    }

    private void displayHello() {
        String[] users = {"rookie", "greenhorn", "novice", "expert", "oracle", "maestro"};
        String userName = System.getenv("USERNAME");
        if (userName == null || userName.isEmpty()) {
            userName = users[(int) (Math.random() * users.length)];
        }
        System.out.println(ansi().fgCyan()
            .a("Hello " + userName + " - enjoy using eMASSer version 1.0.0!")
            .reset());
    }

    private void displayAuthHelp() {
        System.out.println(ansi().fgYellow().a("eMASS Authentication/Authorization Requirements:").reset());
        System.out.println(ansi().fgCyan()
            .a("Every call to the eMASS API (via eMASSer) requires the use of a client certificate and an API key.")
            .reset());
        System.out.println(ansi().fgCyan()
            .a("A PKI-valid/trusted client certificate must be obtained from the owning eMASS instances that eMASSer is connecting to.")
            .reset());
        System.out.println(ansi().fgCyan()
            .a("An API key is also required. To obtain the API key, after configuring the PKI certificate, then")
            .reset());
        System.out.print(ansi().fgCyan()
            .a("invoke the following API command to retrieve the API key: ")
            .reset());
        System.out.println(ansi().fgGreen().a("emasser post register cert").reset());
        System.out.println();
        System.out.println(ansi().fgRed().a("eMASS Authentication Errors:").reset());
        System.out.println(ansi().fgCyan()
            .a("If the API receives an untrusted certificate, a 403 forbidden response code will be returned.")
            .reset());
        System.out.println(ansi().fgCyan()
            .a("If an invalid api-key or combination of client certificate and api-key (from the registered account)")
            .reset());
        System.out.println(ansi().fgCyan()
            .a("is received, a 401 unauthorized response code will be returned.")
            .reset());
        System.out.println();
        Configuration.displayPkiHelp();
    }

    private void generateConfiguration() {
        System.out.println(ansi().fgYellow().a("Generating .env configuration file...").reset());

        String envTemplate = """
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
            java.nio.file.Files.writeString(
                java.nio.file.Paths.get(".env"),
                envTemplate
            );
            System.out.println(ansi().fgGreen()
                .a("Configuration file '.env' created successfully!")
                .reset());
            System.out.println(ansi().fgYellow()
                .a("Please edit the .env file and fill in your eMASS credentials.")
                .reset());
        } catch (Exception e) {
            System.err.println(ansi().fgRed()
                .a("Failed to create .env file: " + e.getMessage())
                .reset());
        }
    }

    private void displayDefaultHelp() {
        System.out.println(ansi().fgYellow().a("eMASSer commands:").reset());
        System.out.println(ansi().fgYellow()
            .a("  emasser [get, put, post, delete] or [-h, --help, -v, --version] or [--auth, --configure]")
            .reset());
        System.out.println();
        System.out.println("Use 'emasser <command> --help' for more information about a command.");
    }
}
