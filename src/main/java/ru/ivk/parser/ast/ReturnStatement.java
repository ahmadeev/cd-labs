package ru.ivk.parser.ast;

import lombok.Getter;

@Getter
public class ReturnStatement extends Statement {
    public final Expression value;
    public final int line;
    public final int col;

    public ReturnStatement(Expression value, int line, int col) {
        this.value = value;
        this.line = line;
        this.col = col;
    }
}
