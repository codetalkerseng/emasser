package org.mitre.emasser.cli;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import okhttp3.Request;
import okhttp3.Response;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.concurrent.Callable;

/**
 * GET command implementation for retrieving eMASS resources
 */
@Command(
    name = "get",
    description = "Retrieve resources from eMASS API",
    subcommands = {
        picocli.CommandLine.HelpCommand.class
    }
)
public class GetCommand extends BaseCommand implements Callable<Integer> {

    @Parameters(
        index = "0",
        description = "Resource to retrieve (e.g., systems, controls, poams, milestones, artifacts, cac, pac, cmmc, workflow_definitions, workflow_instances, test_results, dashboards)",
        arity = "0..1"
    )
    private String resource;

    @Option(names = {"--system-id"}, description = "System ID")
    private Integer systemId;

    @Option(names = {"--control-acronyms"}, description = "Control acronyms (comma-separated)")
    private String controlAcronyms;

    @Option(names = {"--poam-id"}, description = "POA&M ID")
    private Integer poamId;

    @Option(names = {"--milestone-id"}, description = "Milestone ID")
    private Integer milestoneId;

    @Option(names = {"--artifact-id"}, description = "Artifact ID")
    private Integer artifactId;

    @Option(names = {"--workflow-instance-id"}, description = "Workflow instance ID")
    private Integer workflowInstanceId;

    @Option(names = {"--include-package"}, description = "Include package information")
    private boolean includePackage;

    @Option(names = {"--export"}, description = "Export to file")
    private boolean export;

    @Option(names = {"-o", "--output"}, description = "Output format (json, yaml, table)", defaultValue = "json")
    private String outputFormat;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @Override
    public Integer call() throws Exception {
        if (resource == null) {
            displayError("No resource specified. Use 'emasser get --help' for usage information.");
            return 1;
        }

        try {
            initialize();

            String endpoint = buildEndpoint();
            String result = executeGetRequest(endpoint);

            displayResult(result);
            return 0;

        } catch (Exception e) {
            displayError("Failed to execute GET request: " + e.getMessage());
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
            case "systems":
                endpoint.append("/systems");
                if (systemId != null) {
                    endpoint.append("/").append(systemId);
                }
                if (includePackage) {
                    endpoint.append("?includePackage=true");
                }
                break;

            case "controls":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for controls");
                }
                endpoint.append("/systems/").append(systemId).append("/controls");
                if (controlAcronyms != null) {
                    endpoint.append("?acronyms=").append(controlAcronyms);
                }
                break;

            case "poams":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for POA&Ms");
                }
                endpoint.append("/systems/").append(systemId).append("/poams");
                if (poamId != null) {
                    endpoint.append("/").append(poamId);
                }
                break;

            case "milestones":
                if (systemId == null || poamId == null) {
                    throw new IllegalArgumentException("--system-id and --poam-id are required for milestones");
                }
                endpoint.append("/systems/").append(systemId).append("/poams/").append(poamId).append("/milestones");
                if (milestoneId != null) {
                    endpoint.append("/").append(milestoneId);
                }
                break;

            case "artifacts":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for artifacts");
                }
                endpoint.append("/systems/").append(systemId).append("/artifacts");
                if (artifactId != null) {
                    endpoint.append("/").append(artifactId);
                }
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

            case "cmmc":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for CMMC");
                }
                endpoint.append("/systems/").append(systemId).append("/cmmc");
                break;

            case "workflow_definitions":
            case "workflow-definitions":
                endpoint.append("/workflow-definitions");
                break;

            case "workflow_instances":
            case "workflow-instances":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for workflow instances");
                }
                endpoint.append("/systems/").append(systemId).append("/workflow-instances");
                if (workflowInstanceId != null) {
                    endpoint.append("/").append(workflowInstanceId);
                }
                break;

            case "test_results":
            case "test-results":
                if (systemId == null) {
                    throw new IllegalArgumentException("--system-id is required for test results");
                }
                endpoint.append("/systems/").append(systemId).append("/test-results");
                break;

            case "dashboards":
                endpoint.append("/dashboards/system-status-details");
                break;

            default:
                throw new IllegalArgumentException("Unknown resource: " + resource);
        }

        return endpoint.toString();
    }

    /**
     * Execute HTTP GET request
     */
    private String executeGetRequest(String endpoint) throws Exception {
        Request request = new Request.Builder()
            .url(endpoint)
            .addHeader("api-key", config.getApiKey())
            .addHeader("user-uid", config.getUserUid())
            .addHeader("Accept", "application/json")
            .get()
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
     * Display the result in the requested format
     */
    private void displayResult(String jsonResult) {
        switch (outputFormat.toLowerCase()) {
            case "json":
                // Pretty print JSON
                String prettyJson = gson.toJson(JsonParser.parseString(jsonResult));
                System.out.println(prettyJson);
                break;

            case "yaml":
                displayWarning("YAML output format not yet implemented, showing JSON:");
                System.out.println(jsonResult);
                break;

            case "table":
                displayWarning("Table output format not yet implemented, showing JSON:");
                System.out.println(jsonResult);
                break;

            default:
                System.out.println(jsonResult);
        }

        if (export) {
            exportToFile(jsonResult);
        }
    }

    /**
     * Export result to file
     */
    private void exportToFile(String content) {
        try {
            String filename = String.format("%s/%s_%d.json",
                config.getDownloadDir(),
                resource,
                System.currentTimeMillis());

            java.nio.file.Files.writeString(
                java.nio.file.Paths.get(filename),
                content
            );
            displaySuccess("Exported to: " + filename);
        } catch (Exception e) {
            displayError("Failed to export file: " + e.getMessage());
        }
    }
}
