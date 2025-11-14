package org.mitre.emasser.cli;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import okhttp3.*;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

/**
 * POST command implementation for creating eMASS resources
 */
@Command(
    name = "post",
    description = "Create resources in eMASS API",
    subcommands = {
        picocli.CommandLine.HelpCommand.class
    }
)
public class PostCommand extends BaseCommand implements Callable<Integer> {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    @Parameters(
        index = "0",
        description = "Resource to create (e.g., register, poams, milestones, artifacts, cac, pac, test_results)",
        arity = "0..1"
    )
    private String resource;

    @Option(names = {"--system-id"}, description = "System ID")
    private Integer systemId;

    @Option(names = {"--poam-id"}, description = "POA&M ID")
    private Integer poamId;

    @Option(names = {"-f", "--file"}, description = "Input JSON file")
    private String inputFile;

    @Option(names = {"-d", "--data"}, description = "JSON data")
    private String jsonData;

    @Option(names = {"-o", "--output"}, description = "Output format (json, yaml)", defaultValue = "json")
    private String outputFormat;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @Override
    public Integer call() throws Exception {
        if (resource == null) {
            displayError("No resource specified. Use 'emasser post --help' for usage information.");
            return 1;
        }

        try {
            initialize();

            String endpoint = buildEndpoint();
            String requestBody = buildRequestBody();
            String result = executePostRequest(endpoint, requestBody);

            displayResult(result);
            return 0;

        } catch (Exception e) {
            displayError("Failed to execute POST request: " + e.getMessage());
            if (config != null && config.isDebugging()) {
                e.printStackTrace();
            }
            return 1;
        }
    }

    /**
     * Build API endpoint based on resource and parameters
     */
    private String buildEndpoint() {
        String baseUrl = getBaseUrl();
        StringBuilder endpoint = new StringBuilder(baseUrl);

        switch (resource.toLowerCase()) {
            case "register":
                endpoint.append("/system-roles/register");
                break;

            case "poams":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for POA&Ms");
                }
                endpoint.append("/systems/").append(systemId).append("/poams");
                break;

            case "milestones":
                if (systemId == null || poamId == null) {
                    throw new IllegalArgumentException("--system-id and --poam-id are required for milestones");
                }
                endpoint.append("/systems/").append(systemId).append("/poams/").append(poamId).append("/milestones");
                break;

            case "artifacts":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for artifacts");
                }
                endpoint.append("/systems/").append(systemId).append("/artifacts");
                break;

            case "cac":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for CAC");
                }
                endpoint.append("/systems/").append(systemId).append("/cac");
                break;

            case "pac":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for PAC");
                }
                endpoint.append("/systems/").append(systemId).append("/pac");
                break;

            case "test_results":
            case "test-results":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for test results");
                }
                endpoint.append("/systems/").append(systemId).append("/test-results");
                break;

            default:
                throw new IllegalArgumentException("Unknown resource: " + resource);
        }

        return endpoint.toString();
    }

    /**
     * Build request body from file or data parameter
     */
    private String buildRequestBody() throws Exception {
        if (inputFile != null) {
            return Files.readString(Paths.get(inputFile));
        } else if (jsonData != null) {
            return jsonData;
        } else {
            throw new IllegalArgumentException("Either --file or --data must be provided");
        }
    }

    /**
     * Execute HTTP POST request
     */
    private String executePostRequest(String endpoint, String requestBody) throws Exception {
        RequestBody body = RequestBody.create(requestBody, JSON);

        Request request = new Request.Builder()
            .url(endpoint)
            .addHeader("api-key", config.getApiKey())
            .addHeader("user-uid", config.getUserUid())
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(body)
            .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                throw new Exception("HTTP " + response.code() + ": " + responseBody);
            }

            return responseBody;
        }
    }

    /**
     * Display the result
     */
    private void displayResult(String jsonResult) {
        if (jsonResult != null && !jsonResult.isEmpty()) {
            String prettyJson = gson.toJson(com.google.gson.JsonParser.parseString(jsonResult));
            System.out.println(prettyJson);
        }
        displaySuccess("Resource created successfully");
    }
}
