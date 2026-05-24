package ru.ivk.lexer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.util.Map.entry;

public class Lexer {
    private final String input;
    private int position;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            entry("var",TokenType.VAR),
            entry("Number",TokenType.T_NUMBER),
            entry("String",TokenType.T_STRING),
            entry("Boolean",TokenType.T_BOOLEAN),
            entry("print",TokenType.PRINT),
            entry("if",TokenType.IF),
            entry("else",TokenType.ELSE),
            entry("while",TokenType.WHILE),
            entry("true",TokenType.TRUE),
            entry("false",TokenType.FALSE),
            entry("fun",TokenType.FUNC),
            entry("return",TokenType.RETURN)
            );

    private static final Map<String, TokenType> OPERATORS = Map.ofEntries(
            entry("==",TokenType.EQEQ),
            entry("!=",TokenType.NEQ),
            entry("<=",TokenType.LTEQ),
            entry(">=",TokenType.GTEQ),
            entry("&&",TokenType.AND),
            entry("||",TokenType.OR),
            entry("+",TokenType.PLUS),
            entry("-",TokenType.MINUS),
            entry("*",TokenType.STAR),
            entry("/",TokenType.SLASH),
            entry("=",TokenType.EQ),
            entry("<",TokenType.LT),
            entry(">",TokenType.GT),
            entry("!",TokenType.EXCL),
            entry("(",TokenType.LPAREN),
            entry(")",TokenType.RPAREN),
            entry("{",TokenType.LBRACE),
            entry("}",TokenType.RBRACE),
            entry("[",TokenType.LBRACKET),
            entry("]",TokenType.RBRACKET),
            entry(";",TokenType.SEMICOLON),
            entry("\"",TokenType.QUOTE),
            entry(",",TokenType.COMMA)
    );

    public Lexer(String input) {
        this.input = input == null ? "" : input;

        this.position = 0;
    }

    public List<Token> tokenize() {
        List<Token> list = new ArrayList<>();

        while (position < input.length()) {
            char current = peek();

            if (Character.isWhitespace(current)) {
                next();

                continue;
            }

            if (Character.isDigit(current)) {
                list.add(readNumber()); // ?

                continue;
            }

            if (Character.isLetter(current)) {
                list.add(readWord()); // ?

                continue;
            }

            list.add(readOperatorOrPunctuation()); // ?
        }

        list.add(new Token(TokenType.EOF, "\0", position, line, column)); // ?

        return list;
    }

    private Token readNumber() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        while (Character.isDigit(peek())) {
            next();
        }

        String text = input.substring(startPos, position);

        return new Token(TokenType.NUMBER, text, startPos, startLine, startCol);
    }

    private Token readWord() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        while (Character.isLetterOrDigit(peek())) {
            next();
        }

        String text = input.substring(startPos, position);
        TokenType kwType = KEYWORDS.get(text);
        TokenType type = kwType != null ? kwType : TokenType.ID;

        return new Token(type, text, startPos, startLine, startCol);
    }

    private Token readString() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        next(); // пропуск quote

        while (peek() != '"' && peek() != '\0') {
            next();
        }

        if (peek() != '"') {
            throw new IllegalStateException("[Lexer Error] Expected '\"' at the end of the string");
        }

        next(); // пропуск quote

        String text = input.substring(startPos + 1, position - 1);

        return new Token(TokenType.STRING, text, startPos, startLine, startCol);
    }

    private Token readOperatorOrPunctuation() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        if (position + 1 < input.length()) {
            String twoChars = input.substring(position, position + 2);

            //пробуем считать операторы вида ==, !=
            TokenType opType = OPERATORS.get(twoChars);

            if (opType != null) {
                next();
                next();

                return new Token(opType, twoChars, startPos, startLine, startCol);
            }
        }

        String oneChar = input.charAt(position) + "";

        TokenType type = OPERATORS.get(oneChar);

        if (type == TokenType.QUOTE) {
            return readString();
        }

        if (type != null) {
            next();

            return new Token(type, oneChar, startPos, startLine, startCol);
        }

        char badChar = peek();

        throw new RuntimeException(
                String.format("[Lexer Error] Unexpected character '%c' at Line %d, Column %d", badChar, startLine, startCol)
        );
    }

    private char peek() {
        return position >= input.length() ? '\0' : input.charAt(position);
    }

    private char next() {
        if (position >= input.length()) return '\0';

        char current = input.charAt(position++);

        if (current == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }

        return current;
    }
}
