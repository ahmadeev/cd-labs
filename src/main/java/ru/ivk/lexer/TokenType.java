package ru.ivk.lexer;

public enum TokenType {
    NUMBER,
    ID,
    STRING,

    VAR,
    T_NUMBER,
    T_STRING,
    T_BOOLEAN,

    TRUE,
    FALSE,

    PRINT,
    IF, ELSE,
    WHILE,      // while
    FUNC, RETURN,

    // Operators
    PLUS, MINUS, STAR, SLASH,   // + - * /
    EQ, EQEQ, EXCL, NEQ,        // = == ! !=
    LT, GT, LTEQ, GTEQ,         // < > <= >=
    AND, OR,                    // && ||

    // Grouping & Punctuation
    LPAREN, RPAREN, // ( )
    LBRACE, RBRACE, // { }
    LBRACKET, RBRACKET, // [ ]
    SEMICOLON,      // ;
    QUOTE,          // "
    COMMA,          // ,

    EOF
}
