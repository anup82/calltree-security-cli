package com.calltree.graph;

import com.calltree.deps.DependencyCoordinate;
import com.calltree.vuln.Vulnerability;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class GraphNode {
    private final String id;
    private final NodeKind kind;
    private final String displayName;
    private final String groupId;
    private final String artifactId;
    private final String version;
    private final List<Vulnerability> vulnerabilities = new ArrayList<>();

    public GraphNode(String id, NodeKind kind, String displayName,
                     String groupId, String artifactId, String version) {
        this.id = Objects.requireNonNull(id);
        this.kind = kind;
        this.displayName = displayName != null ? displayName : id;
        this.groupId = groupId;
        this.artifactId = artifactId;
        this.version = version;
    }

    public static GraphNode projectClass(String classFqn) {
        return new GraphNode(classFqn, NodeKind.PROJECT_CLASS, classFqn, null, null, null);
    }

    public static GraphNode externalLibrary(DependencyCoordinate dep) {
        String id = dep.groupId() + ":" + dep.artifactId();
        return new GraphNode(id, NodeKind.EXTERNAL_LIBRARY, dep.displayName(),
                dep.groupId(), dep.artifactId(), dep.version());
    }

    public String getId() {
        return id;
    }

    public NodeKind getKind() {
        return kind;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getArtifactId() {
        return artifactId;
    }

    public String getVersion() {
        return version;
    }

    public List<Vulnerability> getVulnerabilities() {
        return List.copyOf(vulnerabilities);
    }

    public void setVulnerabilities(List<Vulnerability> vulns) {
        vulnerabilities.clear();
        vulnerabilities.addAll(vulns);
    }

    public boolean hasVulnerabilities() {
        return !vulnerabilities.isEmpty();
    }
}
