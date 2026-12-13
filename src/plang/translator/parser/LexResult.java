package plang.translator.parser;

import java.nio.CharBuffer;
import java.util.Collections;
import java.util.List;

public final class LexResult {

    private final String sourceName;
    private final CharBuffer content;
    private final List<Token> tokens;

    public LexResult(String sourceName, CharBuffer content, List<Token> tokens) {
        this.sourceName = sourceName;
        this.content = content;
        this.tokens = tokens;
    }

    public String getSourceName() {
        return sourceName;
    }

    public CharBuffer getContent() {
        return content;
    }

    public List<Token> getTokens() {
        return Collections.unmodifiableList(tokens);
    }
}
