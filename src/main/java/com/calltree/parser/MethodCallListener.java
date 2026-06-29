package com.calltree.parser;

import org.antlr.v4.runtime.tree.ParseTreeWalker;

import java.util.ArrayDeque;
import java.util.Deque;

public final class MethodCallListener extends JavaParserBaseListener {

    private final SourceFileInfo fileInfo;
    private final Deque<String> classStack = new ArrayDeque<>();
    private String currentMethod;

    public MethodCallListener(SourceFileInfo fileInfo) {
        this.fileInfo = fileInfo;
    }

    @Override
    public void enterPackageDeclaration(JavaParser.PackageDeclarationContext ctx) {
        if (ctx.qualifiedName() != null) {
            fileInfo.setPackageName(ctx.qualifiedName().getText());
        }
    }

    @Override
    public void enterImportDeclaration(JavaParser.ImportDeclarationContext ctx) {
        String importName = ctx.qualifiedName().getText();
        if (ctx.getText().contains("*")) {
            fileInfo.getImports().add(importName + ".*");
        } else {
            fileInfo.getImports().add(importName);
        }
    }

    @Override
    public void enterClassDeclaration(JavaParser.ClassDeclarationContext ctx) {
        classStack.push(ctx.identifier().getText());
    }

    @Override
    public void exitClassDeclaration(JavaParser.ClassDeclarationContext ctx) {
        if (!classStack.isEmpty()) {
            classStack.pop();
        }
    }

    @Override
    public void enterInterfaceDeclaration(JavaParser.InterfaceDeclarationContext ctx) {
        classStack.push(ctx.identifier().getText());
    }

    @Override
    public void exitInterfaceDeclaration(JavaParser.InterfaceDeclarationContext ctx) {
        if (!classStack.isEmpty()) {
            classStack.pop();
        }
    }

    @Override
    public void enterRecordDeclaration(JavaParser.RecordDeclarationContext ctx) {
        classStack.push(ctx.identifier().getText());
    }

    @Override
    public void exitRecordDeclaration(JavaParser.RecordDeclarationContext ctx) {
        if (!classStack.isEmpty()) {
            classStack.pop();
        }
    }

    @Override
    public void enterMethodDeclaration(JavaParser.MethodDeclarationContext ctx) {
        currentMethod = ctx.identifier().getText();
    }

    @Override
    public void exitMethodDeclaration(JavaParser.MethodDeclarationContext ctx) {
        currentMethod = null;
    }

    @Override
    public void enterInterfaceCommonBodyDeclaration(JavaParser.InterfaceCommonBodyDeclarationContext ctx) {
        currentMethod = ctx.identifier().getText();
    }

    @Override
    public void exitInterfaceCommonBodyDeclaration(JavaParser.InterfaceCommonBodyDeclarationContext ctx) {
        currentMethod = null;
    }

    @Override
    public void enterConstructorDeclaration(JavaParser.ConstructorDeclarationContext ctx) {
        currentMethod = ctx.identifier().getText();
    }

    @Override
    public void exitConstructorDeclaration(JavaParser.ConstructorDeclarationContext ctx) {
        currentMethod = null;
    }

    @Override
    public void enterMethodCallExpression(JavaParser.MethodCallExpressionContext ctx) {
        recordCall(ctx.methodCall(), ctx.getStart().getLine());
    }

    @Override
    public void enterMemberReferenceExpression(JavaParser.MemberReferenceExpressionContext ctx) {
        if (ctx.methodCall() != null) {
            String receiver = ctx.expression() != null ? ctx.expression().getText() : "";
            String methodName = methodNameFromCall(ctx.methodCall());
            recordDirectCall(receiver, methodName, ctx.getStart().getLine());
        }
    }

    private void recordCall(JavaParser.MethodCallContext ctx, int line) {
        if (currentMethod == null || classStack.isEmpty()) {
            return;
        }
        String methodName = methodNameFromCall(ctx);
        String receiver = receiverFromCall(ctx);
        recordDirectCall(receiver, methodName, line);
    }

    private void recordDirectCall(String receiver, String methodName, int line) {
        if (currentMethod == null || classStack.isEmpty() || methodName == null || methodName.isBlank()) {
            return;
        }
        String classFqn = fileInfo.classFqn(classStack.peek());
        fileInfo.getMethodCalls().add(new ParsedMethodCall(
                classFqn,
                currentMethod,
                receiver,
                methodName,
                line
        ));
    }

    private static String methodNameFromCall(JavaParser.MethodCallContext ctx) {
        if (ctx.identifier() != null) {
            return ctx.identifier().getText();
        }
        if (ctx.THIS() != null) {
            return "this";
        }
        if (ctx.SUPER() != null) {
            return "super";
        }
        return "unknown";
    }

    private static String receiverFromCall(JavaParser.MethodCallContext ctx) {
        if (ctx.identifier() != null) {
            return ctx.identifier().getText();
        }
        if (ctx.THIS() != null) {
            return "this";
        }
        if (ctx.SUPER() != null) {
            return "super";
        }
        return "";
    }
}
