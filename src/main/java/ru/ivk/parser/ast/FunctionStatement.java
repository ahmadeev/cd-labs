package ru.ivk.parser.ast;

import lombok.Getter;

import java.util.List;

@Getter
public class FunctionStatement extends Statement {
    public final String name;
    public final List<String> parameters;
    public final Statement.BlockStatement body;
    public final int line;
    public final int col;

    public FunctionStatement(String name, List<String> parameters, Statement.BlockStatement body, int line, int col) {
        this.name = name;
        this.parameters = parameters;
        this.body = body;
        this.line = line;
        this.col = col;
    }
}
