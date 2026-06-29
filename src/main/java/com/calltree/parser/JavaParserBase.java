package com.calltree.parser;

import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.TokenStream;

public abstract class JavaParserBase extends Parser {

    public JavaParserBase(TokenStream input) {
        super(input);
    }

    public boolean IsNotIdentifierAssign() {
        return _input.LA(1) != JavaParser.ASSIGN;
    }

    public boolean DoLastRecordComponent() {
        return true;
    }
}
