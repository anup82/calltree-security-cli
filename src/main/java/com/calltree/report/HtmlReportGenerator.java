package com.calltree.report;

import com.calltree.graph.GraphEdge;
import com.calltree.graph.GraphNode;
import com.calltree.graph.NodeKind;
import com.calltree.vuln.Vulnerability;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class HtmlReportGenerator {

    private final ObjectMapper mapper = new ObjectMapper();

    public void write(Path output, Map<String, GraphNode> nodes, List<GraphEdge> edges) throws IOException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tree", buildTree(nodes, edges));
        payload.put("vulnerabilities", buildVulnTable(nodes));

        String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        String html = template().replace("{{DATA_JSON}}", json);
        Files.writeString(output, html, StandardCharsets.UTF_8);
    }

    private List<Map<String, Object>> buildTree(Map<String, GraphNode> nodes, List<GraphEdge> edges) {
        Map<String, List<Map<String, Object>>> adjacencyList = new HashMap<>();
        
        for (GraphNode node : nodes.values()) {
            adjacencyList.put(node.getId(), new ArrayList<>());
        }
        
        for (GraphEdge edge : edges) {
            Map<String, Object> child = new LinkedHashMap<>();
            GraphNode toNode = nodes.get(edge.getToNodeId());
            child.put("id", edge.getToNodeId());
            child.put("label", shortLabel(toNode));
            child.put("title", nodeTitle(toNode));
            child.put("kind", toNode.getKind().name());
            child.put("vulnCount", toNode.getVulnerabilities().size());
            child.put("color", nodeColor(toNode));
            child.put("border", nodeBorder(toNode));
            child.put("method", edge.getToMethod());
            child.put("line", edge.getSourceLine());
            child.put("children", new ArrayList<>());
            
            adjacencyList.get(edge.getFromNodeId()).add(child);
        }
        
        List<Map<String, Object>> roots = new ArrayList<>();
        Set<String> referenced = new HashSet<>();
        
        for (GraphEdge edge : edges) {
            referenced.add(edge.getToNodeId());
        }
        
        for (GraphNode node : nodes.values()) {
            if (!referenced.contains(node.getId())) {
                Map<String, Object> root = new LinkedHashMap<>();
                root.put("id", node.getId());
                root.put("label", shortLabel(node));
                root.put("title", nodeTitle(node));
                root.put("kind", node.getKind().name());
                root.put("vulnCount", node.getVulnerabilities().size());
                root.put("color", nodeColor(node));
                root.put("border", nodeBorder(node));
                root.put("method", node.getId());
                root.put("line", 0);
                root.put("children", buildChildren(node.getId(), adjacencyList, nodes));
                roots.add(root);
            }
        }
        
        return roots;
    }
    
    private List<Map<String, Object>> buildChildren(String nodeId, Map<String, List<Map<String, Object>>> adjacencyList, Map<String, GraphNode> nodes) {
        List<Map<String, Object>> children = new ArrayList<>();
        for (Map<String, Object> child : adjacencyList.getOrDefault(nodeId, new ArrayList<>())) {
            String childId = (String) child.get("id");
            List<Map<String, Object>> grandchildren = buildChildren(childId, adjacencyList, nodes);
            child.put("children", grandchildren);
            children.add(child);
        }
        return children;
    }

    private List<Map<String, Object>> buildVulnTable(Map<String, GraphNode> nodes) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (GraphNode node : nodes.values()) {
            if (node.getKind() != NodeKind.EXTERNAL_LIBRARY) {
                continue;
            }
            for (Vulnerability vuln : node.getVulnerabilities()) {
                Map<String, Object> row = new HashMap<>();
                row.put("library", node.getDisplayName());
                row.put("id", vuln.id());
                row.put("severity", vuln.severity());
                row.put("summary", vuln.summary());
                rows.add(row);
            }
        }
        return rows;
    }

    private static String shortLabel(GraphNode node) {
        if (node.getKind() == NodeKind.EXTERNAL_LIBRARY) {
            return node.getArtifactId() != null ? node.getArtifactId() : node.getId();
        }
        String id = node.getId();
        int dot = id.lastIndexOf('.');
        return dot >= 0 ? id.substring(dot + 1) : id;
    }

    private static String nodeTitle(GraphNode node) {
        StringBuilder sb = new StringBuilder(node.getDisplayName());
        if (node.hasVulnerabilities()) {
            sb.append("\n\nVulnerabilities:");
            for (Vulnerability v : node.getVulnerabilities()) {
                sb.append("\n- ").append(v.id()).append(" (").append(v.severity()).append("): ")
                        .append(v.summary());
            }
        }
        return sb.toString();
    }

    private static String nodeColor(GraphNode node) {
        if (node.getKind() == NodeKind.EXTERNAL_LIBRARY) {
            return node.hasVulnerabilities() ? "#ffcccc" : "#fff3cd";
        }
        return "#d4edda";
    }

    private static String nodeBorder(GraphNode node) {
        if (node.hasVulnerabilities()) {
            return "#dc3545";
        }
        return node.getKind() == NodeKind.EXTERNAL_LIBRARY ? "#ffc107" : "#28a745";
    }

    private static String template() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8"/>
                  <title>Method Call Tree Security Report</title>
                  <style>
                    body { font-family: Segoe UI, Arial, sans-serif; margin: 0; background: #f8f9fa; }
                    header { background: #212529; color: #fff; padding: 16px 24px; }
                    main { display: grid; grid-template-columns: 2fr 1fr; gap: 16px; padding: 16px; }
                    #tree-container { height: 70vh; background: #fff; border: 1px solid #dee2e6; border-radius: 8px; overflow: auto; padding: 16px; }
                    .panel { background: #fff; border: 1px solid #dee2e6; border-radius: 8px; padding: 16px; }
                    table { width: 100%; border-collapse: collapse; font-size: 13px; }
                    th, td { border-bottom: 1px solid #eee; text-align: left; padding: 8px; vertical-align: top; }
                    th { background: #f1f3f5; }
                    .legend span { display: inline-block; margin-right: 12px; font-size: 13px; }
                    .dot { width: 12px; height: 12px; border-radius: 50%; display: inline-block; margin-right: 4px; }
                    
                    .tree-node { margin-left: 20px; padding: 4px 0; }
                    .tree-node-content { display: flex; align-items: center; padding: 4px 8px; border-radius: 4px; cursor: pointer; }
                    .tree-node-content:hover { background: #f8f9fa; }
                    .tree-node-content.selected { background: #e9ecef; }
                    .tree-toggle { margin-right: 8px; cursor: pointer; user-select: none; font-family: monospace; }
                    .tree-label { flex: 1; font-size: 13px; }
                    .tree-method { color: #6c757d; font-size: 12px; margin-left: 8px; }
                    .tree-line { color: #adb5bd; font-size: 11px; margin-left: 8px; }
                    .tree-vuln-badge { background: #dc3545; color: white; padding: 2px 6px; border-radius: 10px; font-size: 10px; margin-left: 8px; }
                    .tree-children { display: none; }
                    .tree-children.expanded { display: block; }
                    .node-indicator { width: 10px; height: 10px; border-radius: 50%; display: inline-block; margin-right: 8px; }
                    .breadcrumb { background: #e9ecef; padding: 8px 16px; border-radius: 4px; margin-bottom: 12px; font-size: 12px; }
                    .breadcrumb span { color: #6c757d; }
                    .breadcrumb a { color: #007bff; text-decoration: none; cursor: pointer; }
                    .breadcrumb a:hover { text-decoration: underline; }
                  </style>
                </head>
                <body>
                  <header>
                    <h1>Method Call Tree Security Report</h1>
                    <p>Nodes = classes/libraries &nbsp;|&nbsp; Edges = method calls &nbsp;|&nbsp; Red = known CVEs (OSV)</p>
                    <div class="legend">
                      <span><i class="dot" style="background:#d4edda;border:1px solid #28a745"></i>Project class</span>
                      <span><i class="dot" style="background:#fff3cd;border:1px solid #ffc107"></i>External library</span>
                      <span><i class="dot" style="background:#ffcccc;border:1px solid #dc3545"></i>Vulnerable library</span>
                    </div>
                  </header>
                  <main>
                    <div id="tree-container">
                      <div id="breadcrumb" class="breadcrumb"></div>
                      <div id="tree"></div>
                    </div>
                    <div class="panel">
                      <h2>Vulnerabilities</h2>
                      <table id="vuln-table">
                        <thead><tr><th>Library</th><th>ID</th><th>Severity</th><th>Summary</th></tr></thead>
                        <tbody></tbody>
                      </table>
                    </div>
                  </main>
                  <script>
                    const data = {{DATA_JSON}};
                    const breadcrumbPath = [];
                    
                    function renderTree(nodes, container, depth = 0) {
                      nodes.forEach(node => {
                        const nodeDiv = document.createElement('div');
                        nodeDiv.className = 'tree-node';
                        nodeDiv.dataset.id = node.id;
                        
                        const contentDiv = document.createElement('div');
                        contentDiv.className = 'tree-node-content';
                        contentDiv.onclick = () => selectNode(node, contentDiv);
                        
                        const hasChildren = node.children && node.children.length > 0;
                        const toggle = document.createElement('span');
                        toggle.className = 'tree-toggle';
                        toggle.textContent = hasChildren ? '▶' : '•';
                        if (hasChildren) {
                          toggle.onclick = (e) => {
                            e.stopPropagation();
                            toggleNode(nodeDiv, toggle);
                          };
                        }
                        
                        const indicator = document.createElement('span');
                        indicator.className = 'node-indicator';
                        indicator.style.background = node.color;
                        indicator.style.border = '1px solid ' + node.border;
                        
                        const label = document.createElement('span');
                        label.className = 'tree-label';
                        label.textContent = node.label;
                        label.title = node.title;
                        
                        contentDiv.appendChild(toggle);
                        contentDiv.appendChild(indicator);
                        contentDiv.appendChild(label);
                        
                        if (node.method) {
                          const method = document.createElement('span');
                          method.className = 'tree-method';
                          method.textContent = node.method;
                          contentDiv.appendChild(method);
                        }
                        
                        if (node.line > 0) {
                          const line = document.createElement('span');
                          line.className = 'tree-line';
                          line.textContent = 'Line ' + node.line;
                          contentDiv.appendChild(line);
                        }
                        
                        if (node.vulnCount > 0) {
                          const badge = document.createElement('span');
                          badge.className = 'tree-vuln-badge';
                          badge.textContent = node.vulnCount + ' CVE';
                          contentDiv.appendChild(badge);
                        }
                        
                        nodeDiv.appendChild(contentDiv);
                        
                        if (hasChildren) {
                          const childrenDiv = document.createElement('div');
                          childrenDiv.className = 'tree-children';
                          renderTree(node.children, childrenDiv, depth + 1);
                          nodeDiv.appendChild(childrenDiv);
                        }
                        
                        container.appendChild(nodeDiv);
                      });
                    }
                    
                    function toggleNode(nodeDiv, toggle) {
                      const children = nodeDiv.querySelector('.tree-children');
                      if (children) {
                        children.classList.toggle('expanded');
                        toggle.textContent = children.classList.contains('expanded') ? '▼' : '▶';
                      }
                    }
                    
                    function selectNode(node, contentDiv) {
                      document.querySelectorAll('.tree-node-content').forEach(el => el.classList.remove('selected'));
                      contentDiv.classList.add('selected');
                      updateBreadcrumb(node);
                    }
                    
                    function updateBreadcrumb(node) {
                      const breadcrumb = document.getElementById('breadcrumb');
                      breadcrumb.innerHTML = '<span>Path: </span>' + 
                        breadcrumbPath.map((n, i) => 
                          `<a onclick="navigateTo(${i})">${n.label}</a>`
                        ).join('<span> → </span>');
                    }
                    
                    function navigateTo(index) {
                      breadcrumbPath.length = index + 1;
                      updateBreadcrumb(breadcrumbPath[index]);
                    }
                    
                    const treeContainer = document.getElementById('tree');
                    renderTree(data.tree, treeContainer);
                    
                    const tbody = document.querySelector('#vuln-table tbody');
                    if (data.vulnerabilities.length === 0) {
                      tbody.innerHTML = '<tr><td colspan="4">No known vulnerabilities found via OSV.</td></tr>';
                    } else {
                      tbody.innerHTML = data.vulnerabilities.map(v =>
                        `<tr><td>${escapeHtml(v.library)}</td><td>${escapeHtml(v.id)}</td><td>${escapeHtml(v.severity)}</td><td>${escapeHtml(v.summary)}</td></tr>`
                      ).join('');
                    }
                    
                    function escapeHtml(s) {
                      return String(s ?? '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
                    }
                  </script>
                </body>
                </html>
                """;
    }
}
