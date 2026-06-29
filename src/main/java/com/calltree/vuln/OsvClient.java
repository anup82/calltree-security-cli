package com.calltree.vuln;

import com.calltree.deps.DependencyCoordinate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class OsvClient {

    private static final URI OSV_QUERY = URI.create("https://api.osv.dev/v1/query");

    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, List<Vulnerability>> cache = new HashMap<>();

    public OsvClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public List<Vulnerability> queryMaven(DependencyCoordinate dep) throws Exception {
        String key = dep.displayName();
        if (cache.containsKey(key)) {
            return cache.get(key);
        }

        Map<String, Object> body = Map.of(
                "package", Map.of(
                        "name", dep.mavenName(),
                        "ecosystem", "Maven"
                ),
                "version", dep.version()
        );

        HttpRequest request = HttpRequest.newBuilder(OSV_QUERY)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("OSV API returned HTTP " + response.statusCode());
        }

        List<Vulnerability> vulns = parseResponse(response.body());
        cache.put(key, vulns);
        return vulns;
    }

    private List<Vulnerability> parseResponse(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode vulnsNode = root.get("vulns");
        if (vulnsNode == null || !vulnsNode.isArray()) {
            return List.of();
        }

        List<Vulnerability> result = new ArrayList<>();
        for (JsonNode vuln : vulnsNode) {
            String id = text(vuln, "id");
            String summary = text(vuln, "summary");
            if (summary == null || summary.isBlank()) {
                summary = text(vuln, "details");
            }
            String severity = extractSeverity(vuln);
            result.add(new Vulnerability(id, summary != null ? summary : "", severity));
        }
        return result;
    }

    private static String extractSeverity(JsonNode vuln) {
        JsonNode severity = vuln.get("severity");
        if (severity != null && severity.isArray() && !severity.isEmpty()) {
            JsonNode first = severity.get(0);
            String score = text(first, "score");
            if (score != null) {
                return score;
            }
        }
        JsonNode databaseSpecific = vuln.get("database_specific");
        if (databaseSpecific != null) {
            String s = text(databaseSpecific, "severity");
            if (s != null) {
                return s;
            }
        }
        return "UNKNOWN";
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : null;
    }
}
