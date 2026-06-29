package com.calltree.parser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SourceFileInfo {
    private final Path path;
    private String packageName = "";
    private final Set<String> imports = new LinkedHashSet<>();
    private final List<ParsedMethodCall> methodCalls = new ArrayList<>();

    public SourceFileInfo(Path path) {
        this.path = path;
    }

    public Path getPath() {
        return path;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName != null ? packageName : "";
    }

    public Set<String> getImports() {
        return imports;
    }

    public List<ParsedMethodCall> getMethodCalls() {
        return methodCalls;
    }

    public String classFqn(String simpleClassName) {
        if (packageName.isBlank()) {
            return simpleClassName;
        }
        return packageName + "." + simpleClassName;
    }
}
