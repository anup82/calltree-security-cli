package com.calltree.parser;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class JavaSourceParser {

    public List<SourceFileInfo> parseDirectory(Path sourceRoot) throws IOException {
        List<SourceFileInfo> results = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            paths.filter(p -> p.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            results.add(parseFile(path));
                        } catch (IOException e) {
                            throw new RuntimeException("Failed to parse " + path + ": " + e.getMessage(), e);
                        }
                    });
        }
        return results;
    }

    public SourceFileInfo parseFile(Path file) throws IOException {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        SourceFileInfo info = new SourceFileInfo(file);

        JavaLexer lexer = new JavaLexer(CharStreams.fromString(source));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        JavaParser parser = new JavaParser(tokens);
        parser.removeErrorListeners();

        JavaParser.CompilationUnitContext tree = parser.compilationUnit();
        ParseTreeWalker.DEFAULT.walk(new MethodCallListener(info), tree);
        return info;
    }
}
