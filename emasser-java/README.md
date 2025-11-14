# eMASSer Java CLI

A standalone Java implementation of the eMASSer CLI for Windows (and other platforms) that provides automated capability for invoking eMASS API endpoints without requiring Ruby installation.

## Features

- **Standalone Windows Executable**: No Ruby or external dependencies required
- **PKI Certificate Authentication**: Full support for client certificate authentication
- **All eMASS API Operations**: GET, POST, PUT, DELETE commands
- **Cross-Platform**: Runs on Windows, Linux, and macOS
- **Configuration Management**: Easy .env file configuration
- **Colored Console Output**: Enhanced readability with JANSI
- **JSON Output**: Pretty-printed JSON responses

## Requirements

### For Running the JAR
- Java 17 or higher
- eMASS client certificate (.pem) and private key (.pem)
- eMASS API credentials

### For Building from Source
- Java Development Kit (JDK) 17 or higher
- Maven 3.6 or higher

### For Creating Windows Executable
- Java 17 or higher (includes jpackage tool)

## Quick Start

### Option 1: Using Pre-built JAR

1. Download the JAR file from releases
2. Create a `.env` file in the same directory:
   ```bash
   java -jar emasser-1.0.0.jar --configure
   ```
3. Edit the `.env` file with your eMASS credentials
4. Run commands:
   ```bash
   java -jar emasser-1.0.0.jar get systems
   ```

### Option 2: Using Windows Executable

1. Download `emasser.exe` from releases
2. Create a `.env` file in the same directory:
   ```bash
   emasser.exe --configure
   ```
3. Edit the `.env` file with your eMASS credentials
4. Run commands:
   ```bash
   emasser.exe get systems
   ```

### Option 3: Building from Source

**On Windows:**
```batch
build.bat
```

**On Linux/Mac:**
```bash
chmod +x build.sh
./build.sh
```

## Configuration

### Quick Start (Interactive Wizard)

The easiest way to configure eMASSer is using the interactive wizard:

```bash
# Secure storage (Windows - recommended)
java -jar emasser-1.0.0.jar configure --secure

# Or plain .env file (cross-platform)
java -jar emasser-1.0.0.jar configure --env-file
```

The wizard will prompt you for all required credentials and store them securely.

### Manual Configuration

If you prefer to manually create a `.env` file:

```bash
java -jar emasser-1.0.0.jar configure
```

This generates a template that you can edit.

### Required Environment Variables

```properties
EMASSER_API_KEY=<Your eMASS API key>
EMASSER_HOST_URL=<eMASS server FQDN>
EMASSER_KEY_FILE_PATH=<Path to key.pem>
EMASSER_CERT_FILE_PATH=<Path to client.pem>
EMASSER_KEY_FILE_PASSWORD=<Private key password>
EMASSER_USER_UID=<Your eMASS user ID>
```

### Optional Environment Variables

```properties
EMASSER_CLIENT_SIDE_VALIDATION=true
EMASSER_VERIFY_SSL=true
EMASSER_VERIFY_SSL_HOST=true
EMASSER_DEBUGGING=false
EMASSER_CLI_DISPLAY_NULL=true
EMASSER_EPOCH_TO_DATETIME=true
EMASSER_DOWNLOAD_DIR=eMASSerDownloads
```

## Usage

### General Help
```bash
emasser --help
emasser get --help
emasser post --help
```

### Authentication Information
```bash
emasser --auth
```

### GET Commands

**Get all systems:**
```bash
emasser get systems
```

**Get specific system:**
```bash
emasser get systems --system-id 123
```

**Get system controls:**
```bash
emasser get controls --system-id 123
```

**Get POA&Ms:**
```bash
emasser get poams --system-id 123
```

**Get specific POA&M:**
```bash
emasser get poams --system-id 123 --poam-id 456
```

**Get milestones:**
```bash
emasser get milestones --system-id 123 --poam-id 456
```

**Get artifacts:**
```bash
emasser get artifacts --system-id 123
```

**Export results:**
```bash
emasser get systems --export
```

### POST Commands

**Register for API key:**
```bash
emasser post register -f register.json
```

**Create POA&M:**
```bash
emasser post poams --system-id 123 -f poam.json
```

**Add milestone:**
```bash
emasser post milestones --system-id 123 --poam-id 456 -f milestone.json
```

**Upload artifact:**
```bash
emasser post artifacts --system-id 123 -f artifact.json
```

**Using inline JSON data:**
```bash
emasser post poams --system-id 123 -d '{"status":"Ongoing","scheduledCompletionDate":"2024-12-31"}'
```

### PUT Commands

**Update controls:**
```bash
emasser put controls --system-id 123 -f controls.json
```

**Update POA&M:**
```bash
emasser put poams --system-id 123 -f poam-update.json
```

**Update milestone:**
```bash
emasser put milestones --system-id 123 --poam-id 456 -f milestone.json
```

### DELETE Commands

**Delete POA&M (requires confirmation):**
```bash
emasser delete poams --system-id 123 --poam-id 456 --confirm
```

**Delete milestone:**
```bash
emasser delete milestones --system-id 123 --poam-id 456 --milestone-id 789 --confirm
```

**Delete artifact:**
```bash
emasser delete artifacts --system-id 123 --artifact-id 999 --confirm
```

## Building Windows Executable

To create a standalone Windows executable that doesn't require Java installation:

### Method 1: jpackage (Bundled JRE)

```batch
build-exe.bat
```

This creates `target/dist/emasser-1.0.0.exe` (~50-80MB) with bundled JRE.

### Method 2: GraalVM Native Image (Smaller, No JRE)

1. Install GraalVM
2. Run:
   ```batch
   native-image --no-fallback -jar target/emasser-1.0.0.jar emasser.exe
   ```

This creates a smaller executable (~20-40MB) without JRE.

## Project Structure

```
emasser-java/
├── src/main/java/org/mitre/emasser/
│   ├── cli/
│   │   ├── EmasserCLI.java       # Main entry point
│   │   ├── BaseCommand.java      # Base command class
│   │   ├── GetCommand.java       # GET operations
│   │   ├── PostCommand.java      # POST operations
│   │   ├── PutCommand.java       # PUT operations
│   │   └── DeleteCommand.java    # DELETE operations
│   ├── config/
│   │   ├── Configuration.java    # Configuration manager
│   │   ├── ConfigurationException.java
│   │   └── PKIAuthenticator.java # SSL/TLS authentication
│   └── converters/               # Data converters (future)
├── pom.xml                       # Maven configuration
├── build.bat                     # Windows build script
├── build.sh                      # Linux/Mac build script
├── build-exe.bat                 # Windows executable builder
└── .env-example                  # Configuration template
```

## Dependencies

- **Picocli**: CLI framework
- **OkHttp**: HTTP client with SSL support
- **Gson**: JSON parsing
- **JANSI**: Console colors for Windows
- **dotenv-java**: Environment variable management

## 🔒 Security

eMASSer provides multiple options for storing credentials securely:

### Windows Credential Manager (Recommended for Windows)
```bash
emasser configure --secure
```
- Encrypts credentials using Windows DPAPI
- Same security as browser saved passwords
- Managed through Windows UI
- No plain text files

### Plain .env File (Cross-Platform)
```bash
emasser configure --env-file
```
- Simple and portable
- **WARNING:** Stores credentials in plain text
- Ensure `.env` is in `.gitignore`
- Set file permissions appropriately

### Best Practices
- **Windows users:** Use Windows Credential Manager (`--secure`)
- **Linux/Mac users:** Use `.env` with `chmod 600 .env`
- **CI/CD:** Use environment variables from secret store
- **Production:** Consider external secret management (Vault, Key Vault)

For detailed security guidance, see [SECURITY_GUIDE.md](SECURITY_GUIDE.md)

## Troubleshooting

### Certificate Issues

If you get SSL certificate errors:
1. Verify your `.pem` files are valid
2. Check the password for the private key
3. For self-signed certificates, set `EMASSER_VERIFY_SSL=false`

### Java Version

Check your Java version:
```bash
java -version
```

Ensure it's Java 17 or higher.

### Debug Mode

Enable debugging for detailed output:
```properties
EMASSER_DEBUGGING=true
```

### Common Errors

**"Configuration Error: Required environment variable not set"**
- Ensure your `.env` file exists in the current directory
- Verify all required variables are set

**"HTTP 401 Unauthorized"**
- Check your API key is correct
- Verify your user UID matches the API key

**"HTTP 403 Forbidden"**
- Your client certificate is not trusted
- Contact eMASS administrators to register your certificate

## Development

### Build
```bash
mvn clean package
```

### Run Tests
```bash
mvn test
```

### Run from Source
```bash
mvn exec:java -Dexec.mainClass="org.mitre.emasser.cli.EmasserCLI" -Dexec.args="get systems"
```

## License

Apache 2.0 License - See LICENSE file for details

## Contributing

Contributions are welcome! Please submit issues and pull requests to the main emasser repository.

## Support

For issues or questions:
- GitHub Issues: https://github.com/mitre/emasser/issues
- Email: saf@groups.mitre.org

## Comparison with Ruby Version

| Feature | Ruby Version | Java Version |
|---------|-------------|--------------|
| Installation | Requires Ruby 3.2+ | Standalone .exe |
| Size | ~5-10MB + Ruby | ~50-80MB (with JRE) |
| Startup Time | ~1-2s | ~0.5-1s (JAR) / <0.1s (native) |
| Platform Support | Cross-platform | Cross-platform |
| Dependencies | Multiple gems | Self-contained |
| Updates | gem update | Download new .exe |

## Roadmap

- [ ] OpenAPI-generated client integration
- [ ] YAML output format support
- [ ] Table output format
- [ ] Interactive configuration wizard
- [ ] Progress bars for long operations
- [ ] Batch operations support
- [ ] GraalVM native image support
- [ ] Auto-update mechanism
