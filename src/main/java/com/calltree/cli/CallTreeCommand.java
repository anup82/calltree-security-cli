package com.calltree.cli;

import com.calltree.deps.DependencyCoordinate;
import com.calltree.deps.MavenDependencyReader;
import com.calltree.graph.CallGraph;
import com.calltree.graph.GraphEdge;
import com.calltree.graph.GraphNode;
import com.calltree.parser.JavaSourceParser;
import com.calltree.parser.SourceFileInfo;
import com.calltree.report.HtmlReportGenerator;
import com.calltree.vuln.OsvClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

@Command(
        name = "calltree",
        mixinStandardHelpOptions = true,
        version = "calltree-security-cli 1.0.0",
        description = "Parse Java source, build method call tree, check OSV vulnerabilities, emit HTML report."
)
public class CallTreeCommand implements Callable<Integer> {

    @Option(names = {"-s", "--source"}, required = true, description = "Java source root directory")
    Path sourceRoot;

    @Option(names = {"-p", "--pom"}, description = "Maven pom.xml for dependency resolution")
    Path pomFile;

    @Option(names = {"-o", "--output"}, defaultValue = "call-tree-report.html", description = "Output HTML file")
    Path output;

    @Option(names = {"--entry"}, description = "Entry method FQN, e.g. com.app.Main.main")
    String entryPoint;

    @Option(names = {"--max-depth"}, defaultValue = "10", description = "Max BFS depth from entry point")
    int maxDepth;

    @Option(names = {"--skip-vuln-check"}, description = "Skip OSV vulnerability lookups")
    boolean skipVulnCheck;

    @Override
    public Integer call() throws Exception {
        if (!Files.isDirectory(sourceRoot)) {
            System.err.println("Source directory not found: " + sourceRoot);
            return 1;
        }

        System.out.println("Parsing Java sources in " + sourceRoot + " ...");
        JavaSourceParser parser = new JavaSourceParser();
        List<SourceFileInfo> files = parser.parseDirectory(sourceRoot);
        System.out.println("Parsed " + files.size() + " file(s).");

        List<DependencyCoordinate> dependencies = List.of();
        if (pomFile != null) {
            if (!Files.isRegularFile(pomFile)) {
                System.err.println("POM file not found: " + pomFile);
                return 1;
            }
            dependencies = new MavenDependencyReader().readDependencies(pomFile);
            System.out.println("Loaded " + dependencies.size() + " Maven dependency(ies).");
        }

        OsvClient osvClient = new OsvClient();
        CallGraph graph = CallGraph.build(files, dependencies, osvClient, skipVulnCheck);

        if (entryPoint != null && !entryPoint.isBlank()) {
            graph = graph.subgraphFromEntry(entryPoint, maxDepth);
            System.out.println("Filtered graph from entry: " + entryPoint);
        }

        Map<String, GraphNode> nodes = graph.getNodes();
        List<GraphEdge> edges = graph.getEdges();
        new HtmlReportGenerator().write(output, nodes, edges);

        long vulnNodes = nodes.values().stream().filter(GraphNode::hasVulnerabilities).count();
        System.out.println("Report written to " + output.toAbsolutePath());
        System.out.println("Nodes: " + nodes.size() + ", Edges: " + edges.size()
                + ", Libraries with CVEs: " + vulnNodes);
        return 0;
    }
}
