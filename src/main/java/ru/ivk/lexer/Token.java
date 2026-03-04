package ru.ivk.lexer;

import lombok.Getter;

@Getter
public class Token {
    public TokenType type;
    public String value;
    public int position;
    public int line;     // Добавили строку
    public int column;   // Добавили колонку

    public Token(TokenType type, String value, int position, int line, int column) {
        this.type = type;
        this.value = value;
        this.position = position;
        this.line = line;
        this.column = column;
    }

    @Override
    public String toString() {
        return String.format("[%d : %d] Token(%s, '%s')", this.line, this.column, this.type, this.value);
    }
}
