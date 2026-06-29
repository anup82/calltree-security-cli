package com.calltree.deps;

public record DependencyCoordinate(
        String groupId,
        String artifactId,
        String version
) {
    public String mavenName() {
        return groupId + ":" + artifactId;
    }

    public String displayName() {
        return groupId + ":" + artifactId + ":" + version;
    }
}
