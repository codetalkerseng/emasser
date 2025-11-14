package org.mitre.emasser.cli;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import okhttp3.Request;
import okhttp3.Response;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.concurrent.Callable;

/**
 * DELETE command implementation for removing eMASS resources
 */
@Command(
    name = "delete",
    description = "Delete resources from eMASS API",
    subcommands = {
        picocli.CommandLine.HelpCommand.class
    }
)
public class DeleteCommand extends BaseCommand implements Callable<Integer> {

    @Parameters(
        index = "0",
        description = "Resource to delete (e.g., poams, milestones, artifacts)",
        arity = "0..1"
    )
    private String resource;

    @Option(names = {"--system-id"}, description = "System ID", required = true)
    private Integer systemId;

    @Option(names = {"--poam-id"}, description = "POA&M ID")
    private Integer poamId;

    @Option(names = {"--milestone-id"}, description = "Milestone ID")
    private Integer milestoneId;

    @Option(names = {"--artifact-id"}, description = "Artifact ID")
    private Integer artifactId;

    @Option(names = {"--confirm"}, description = "Confirm deletion", defaultValue = "false")
    private boolean confirm;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @Override
    public Integer call() throws Exception {
        if (resource == null) {
            displayError("No resource specified. Use 'emasser delete --help' for usage information.");
            return 1;
        }

        if (!confirm) {
            displayWarning("Deletion requires confirmation. Use --confirm flag to proceed.");
            return 1;
        }

        try {
            initialize();

            String endpoint = buildEndpoint();
            String result = executeDeleteRequest(endpoint);

            displayResult(result);
            return 0;

        } catch (Exception e) {
            displayError("Failed to execute DELETE request: " + e.getMessage());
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
            case "poams":
                if (poamId == null) {
                    throw new IllegalArgumentException("--poam-id is required to delete a POA&M");
                }
                endpoint.append("/systems/").append(systemId).append("/poams/").append(poamId);
                break;

            case "milestones":
                if (poamId == null || milestoneId == null) {
                    throw new IllegalArgumentException("--poam-id and --milestone-id are required to delete a milestone");
                }
                endpoint.append("/systems/").append(systemId)
                    .append("/poams/").append(poamId)
                    .append("/milestones/").append(milestoneId);
                break;

            case "artifacts":
                if (artifactId == null) {
                    throw new IllegalArgumentException("--artifact-id is required to delete an artifact");
                }
                endpoint.append("/systems/").append(systemId).append("/artifacts/").append(artifactId);
                break;

            default:
                throw new IllegalArgumentException("Unknown or unsupported resource for deletion: " + resource);
        }

        return endpoint.toString();
    }

    /**
     * Execute HTTP DELETE request
     */
    private String executeDeleteRequest(String endpoint) throws Exception {
        Request request = new Request.Builder()
            .url(endpoint)
            .addHeader("api-key", config.getApiKey())
            .addHeader("user-uid", config.getUserUid())
            .addHeader("Accept", "application/json")
            .delete()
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
            try {
                String prettyJson = gson.toJson(com.google.gson.JsonParser.parseString(jsonResult));
                System.out.println(prettyJson);
            } catch (Exception e) {
                System.out.println(jsonResult);
            }
        }
        displaySuccess("Resource deleted successfully");
    }
}
