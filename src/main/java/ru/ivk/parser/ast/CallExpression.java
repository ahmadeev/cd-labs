package ru.ivk.parser.ast;

import lombok.Getter;

import java.util.List;

@Getter
public class CallExpression extends Expression {
    public final String calleeName;
    public final List<Expression> arguments;
    public final int line;
    public final int col;

    public CallExpression(String calleeName, List<Expression> arguments, int line, int col) {
        this.calleeName = calleeName;
        this.arguments = arguments;
        this.line = line;
        this.col = col;
    }
}
