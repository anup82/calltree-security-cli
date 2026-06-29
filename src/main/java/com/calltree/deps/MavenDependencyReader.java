package com.calltree.deps;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MavenDependencyReader {

    private static final Pattern PROPERTY = Pattern.compile("\\$\\{([^}]+)}");

    public List<DependencyCoordinate> readDependencies(Path pomPath) throws Exception {
        Document doc = parseXml(Files.newInputStream(pomPath));
        Map<String, String> properties = readProperties(doc.getDocumentElement());

        List<DependencyCoordinate> deps = new ArrayList<>();
        collectDependencies(doc.getDocumentElement(), properties, deps);

        Path parent = pomPath.getParent();
        if (parent != null) {
            NodeList modules = doc.getElementsByTagName("module");
            for (int i = 0; i < modules.getLength(); i++) {
                Path modulePom = parent.resolve(modules.item(i).getTextContent().trim()).resolve("pom.xml");
                if (Files.isRegularFile(modulePom)) {
                    deps.addAll(readDependencies(modulePom));
                }
            }
        }
        return deps;
    }

    public Map<String, DependencyCoordinate> packagePrefixMap(List<DependencyCoordinate> deps) {
        Map<String, DependencyCoordinate> map = new HashMap<>();
        for (DependencyCoordinate dep : deps) {
            String prefix = guessPackagePrefix(dep);
            map.putIfAbsent(prefix, dep);
        }
        return map;
    }

    public Optional<DependencyCoordinate> resolveClass(String classFqn, Map<String, DependencyCoordinate> prefixMap,
                                                       List<DependencyCoordinate> deps) {
        Optional<String> bestPrefix = prefixMap.keySet().stream()
                .filter(classFqn::startsWith)
                .max(Comparator.comparingInt(String::length));
        if (bestPrefix.isPresent()) {
            return Optional.of(prefixMap.get(bestPrefix.get()));
        }

        String simpleName = classFqn.contains(".")
                ? classFqn.substring(classFqn.lastIndexOf('.') + 1)
                : classFqn;

        return deps.stream()
                .filter(d -> d.artifactId().equalsIgnoreCase(simpleName)
                        || d.artifactId().replace("-", "").equalsIgnoreCase(simpleName))
                .findFirst();
    }

    private static String guessPackagePrefix(DependencyCoordinate dep) {
        String group = dep.groupId();
        if (group.startsWith("org.apache.")) {
            return group;
        }
        if (group.startsWith("com.fasterxml.")) {
            return group;
        }
        if (group.startsWith("org.springframework.")) {
            return group;
        }
        return group;
    }

    private void collectDependencies(Element root, Map<String, String> properties,
                                     List<DependencyCoordinate> out) {
        NodeList depNodes = root.getElementsByTagName("dependency");
        for (int i = 0; i < depNodes.getLength(); i++) {
            Element dep = (Element) depNodes.item(i);
            if (dep.getParentNode() != null
                    && "dependencyManagement".equals(dep.getParentNode().getParentNode().getNodeName())) {
                continue;
            }
            String groupId = text(dep, "groupId");
            String artifactId = text(dep, "artifactId");
            String version = text(dep, "version");
            if (groupId == null || artifactId == null) {
                continue;
            }
            out.add(new DependencyCoordinate(
                    resolveProperty(groupId, properties),
                    resolveProperty(artifactId, properties),
                    resolveProperty(version != null ? version : "unknown", properties)
            ));
        }
    }

    private Map<String, String> readProperties(Element root) {
        Map<String, String> props = new HashMap<>();
        NodeList propNodes = root.getElementsByTagName("properties");
        if (propNodes.getLength() == 0) {
            return props;
        }
        Element properties = (Element) propNodes.item(0);
        NodeList children = properties.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element el) {
                props.put(el.getTagName(), el.getTextContent().trim());
            }
        }
        return props;
    }

    private static String text(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength() == 0) {
            return null;
        }
        return nodes.item(0).getTextContent().trim();
    }

    private static String resolveProperty(String value, Map<String, String> properties) {
        if (value == null) {
            return null;
        }
        Matcher matcher = PROPERTY.matcher(value);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String replacement = properties.getOrDefault(matcher.group(1), matcher.group(1));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static Document parseXml(InputStream in) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(in);
    }
}
