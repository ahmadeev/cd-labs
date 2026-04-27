package ru.ivk.parser;

import ru.ivk.lexer.Lexer;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Parser parser = new Parser(new Lexer("Boolean is = true; fun meow(x, y) { return x + y; }").tokenize());
        List<Statement> ast = parser.parse();

        System.out.printf("Parsed statements: %d%n", ast.size());
        System.out.printf("Errors: %s%n", parser.getErrors());
    }
}
