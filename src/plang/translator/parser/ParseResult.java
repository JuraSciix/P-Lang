package plang.translator.parser;

import plang.translator.Ast;

public final class ParseResult {
    private final String sourceName;
    private final Ast.Compound ast;

    public ParseResult(String sourceName, Ast.Compound ast) {
        this.sourceName = sourceName;
        this.ast = ast;
    }

    public String getSourceName() {
        return sourceName;
    }

    public Ast.Compound getAst() {
        return ast;
    }
}
