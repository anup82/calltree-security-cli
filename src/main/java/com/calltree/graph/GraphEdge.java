package com.calltree.graph;

import java.util.Objects;

public final class GraphEdge {
    private final String fromNodeId;
    private final String toNodeId;
    private final String fromMethod;
    private final String toMethod;
    private final int sourceLine;

    public GraphEdge(String fromNodeId, String toNodeId, String fromMethod, String toMethod, int sourceLine) {
        this.fromNodeId = Objects.requireNonNull(fromNodeId);
        this.toNodeId = Objects.requireNonNull(toNodeId);
        this.fromMethod = fromMethod;
        this.toMethod = toMethod;
        this.sourceLine = sourceLine;
    }

    public String getFromNodeId() {
        return fromNodeId;
    }

    public String getToNodeId() {
        return toNodeId;
    }

    public String getFromMethod() {
        return fromMethod;
    }

    public String getToMethod() {
        return toMethod;
    }

    public String getLabel() {
        return fromMethod + " -> " + toMethod;
    }

    public int getSourceLine() {
        return sourceLine;
    }
}
