package com.calltree.parser;

public record ParsedMethodCall(
        String callerClassFqn,
        String callerMethod,
        String calleeExpression,
        String calleeMethod,
        int line
) {
    public String callerMethodFqn() {
        return callerClassFqn + "." + callerMethod;
    }

    public String calleeMethodFqn() {
        if (calleeExpression == null || calleeExpression.isBlank()) {
            return calleeMethod;
        }
        return calleeExpression + "." + calleeMethod;
    }
}
