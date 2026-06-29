package com.calltree.graph;

import com.calltree.deps.DependencyCoordinate;
import com.calltree.deps.MavenDependencyReader;
import com.calltree.parser.ParsedMethodCall;
import com.calltree.parser.SourceFileInfo;
import com.calltree.vuln.OsvClient;
import com.calltree.vuln.Vulnerability;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class CallGraph {

    private final Map<String, GraphNode> nodes = new LinkedHashMap<>();
    private final List<GraphEdge> edges = new ArrayList<>();
    private final Map<String, String> methodToNode = new HashMap<>();

    public Map<String, GraphNode> getNodes() {
        return Map.copyOf(nodes);
    }

    public List<GraphEdge> getEdges() {
        return List.copyOf(edges);
    }

    public static CallGraph build(List<SourceFileInfo> files,
                                  List<DependencyCoordinate> dependencies,
                                  OsvClient osvClient,
                                  boolean skipVulnLookup) throws Exception {
        CallGraph graph = new CallGraph();
        MavenDependencyReader reader = new MavenDependencyReader();
        Map<String, DependencyCoordinate> prefixMap = reader.packagePrefixMap(dependencies);

        Map<String, SourceFileInfo> fileByClass = new HashMap<>();
        for (SourceFileInfo file : files) {
            graph.indexProjectClasses(file, fileByClass);
        }

        Set<String> edgeKeys = new HashSet<>();
        for (SourceFileInfo file : files) {
            for (ParsedMethodCall call : file.getMethodCalls()) {
                graph.addCall(call, file, dependencies, prefixMap, reader, edgeKeys);
            }
        }

        if (!skipVulnLookup) {
            graph.enrichVulnerabilities(osvClient);
        }
        return graph;
    }

    public CallGraph subgraphFromEntry(String entryMethodFqn, int maxDepth) {
        CallGraph sub = new CallGraph();
        if (!methodToNode.containsKey(entryMethodFqn)) {
            return sub;
        }

        Deque<String> queue = new ArrayDeque<>();
        Map<String, Integer> depth = new HashMap<>();
        queue.add(entryMethodFqn);
        depth.put(entryMethodFqn, 0);

        Set<String> includedMethods = new HashSet<>();
        while (!queue.isEmpty()) {
            String method = queue.removeFirst();
            if (!includedMethods.add(method)) {
                continue;
            }
            int d = depth.getOrDefault(method, 0);
            if (d >= maxDepth) {
                continue;
            }
            for (GraphEdge edge : edges) {
                if (edge.getFromMethod().equals(method)) {
                    String calleeMethod = edge.getToMethod();
                    if (!depth.containsKey(calleeMethod)) {
                        depth.put(calleeMethod, d + 1);
                        queue.addLast(calleeMethod);
                    }
                }
            }
        }

        Set<String> includedNodeIds = new HashSet<>();
        for (GraphEdge edge : edges) {
            if (includedMethods.contains(edge.getFromMethod()) || includedMethods.contains(edge.getToMethod())) {
                includedNodeIds.add(edge.getFromNodeId());
                includedNodeIds.add(edge.getToNodeId());
                sub.edges.add(edge);
            }
        }
        for (String nodeId : includedNodeIds) {
            GraphNode node = nodes.get(nodeId);
            if (node != null) {
                sub.nodes.put(nodeId, node);
            }
        }
        sub.methodToNode.putAll(methodToNode);
        return sub;
    }

    private void indexProjectClasses(SourceFileInfo file, Map<String, SourceFileInfo> fileByClass) {
        String path = file.getPath().toString().replace('\\', '/');
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        if (fileName.endsWith(".java")) {
            String simpleName = fileName.substring(0, fileName.length() - 5);
            String fqn = file.classFqn(simpleName);
            fileByClass.put(fqn, file);
            nodes.putIfAbsent(fqn, GraphNode.projectClass(fqn));
            methodToNode.put(fqn + "." + simpleName, fqn);
        }
    }

    private void addCall(ParsedMethodCall call,
                         SourceFileInfo file,
                         List<DependencyCoordinate> dependencies,
                         Map<String, DependencyCoordinate> prefixMap,
                         MavenDependencyReader reader,
                         Set<String> edgeKeys) {
        String fromNodeId = call.callerClassFqn();
        nodes.putIfAbsent(fromNodeId, GraphNode.projectClass(fromNodeId));
        methodToNode.put(call.callerMethodFqn(), fromNodeId);

        String calleeClass = resolveCalleeClass(call, file);
        GraphNode toNode = resolveNode(calleeClass, dependencies, prefixMap, reader);
        nodes.putIfAbsent(toNode.getId(), toNode);
        methodToNode.put(call.calleeMethodFqn(), toNode.getId());

        String edgeKey = fromNodeId + "->" + toNode.getId() + ":" + call.callerMethodFqn() + "->" + call.calleeMethodFqn();
        if (edgeKeys.add(edgeKey)) {
            edges.add(new GraphEdge(
                    fromNodeId,
                    toNode.getId(),
                    call.callerMethodFqn(),
                    call.calleeMethodFqn(),
                    call.line()
            ));
        }
    }

    private GraphNode resolveNode(String calleeClass,
                                  List<DependencyCoordinate> dependencies,
                                  Map<String, DependencyCoordinate> prefixMap,
                                  MavenDependencyReader reader) {
        Optional<DependencyCoordinate> dep = reader.resolveClass(calleeClass, prefixMap, dependencies);
        if (dep.isPresent() && !calleeClass.startsWith("java.") && !calleeClass.startsWith("javax.")) {
            return GraphNode.externalLibrary(dep.get());
        }
        return GraphNode.projectClass(calleeClass);
    }

    private String resolveCalleeClass(ParsedMethodCall call, SourceFileInfo file) {
        String receiver = call.calleeExpression();
        if (receiver == null || receiver.isBlank()) {
            return call.callerClassFqn();
        }
        if (receiver.contains(".")) {
            int lastDot = receiver.lastIndexOf('.');
            return receiver.substring(0, lastDot);
        }
        if ("this".equals(receiver) || "super".equals(receiver)) {
            return call.callerClassFqn();
        }

        for (String imp : file.getImports()) {
            if (imp.endsWith(".*")) {
                String pkg = imp.substring(0, imp.length() - 2);
                return pkg + "." + receiver;
            }
            if (imp.endsWith("." + receiver)) {
                return imp;
            }
        }
        return file.getPackageName().isBlank()
                ? receiver
                : file.getPackageName() + "." + receiver;
    }

    private void enrichVulnerabilities(OsvClient osvClient) throws Exception {
        Set<String> checked = new HashSet<>();
        for (GraphNode node : nodes.values()) {
            if (node.getKind() != com.calltree.graph.NodeKind.EXTERNAL_LIBRARY) {
                continue;
            }
            String key = node.getDisplayName();
            if (!checked.add(key)) {
                continue;
            }
            DependencyCoordinate dep = new DependencyCoordinate(
                    node.getGroupId(), node.getArtifactId(), node.getVersion());
            if ("unknown".equalsIgnoreCase(dep.version())) {
                continue;
            }
            List<Vulnerability> vulns = osvClient.queryMaven(dep);
            node.setVulnerabilities(vulns);
        }
    }
}
