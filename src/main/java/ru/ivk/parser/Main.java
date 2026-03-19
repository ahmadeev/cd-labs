package ru.ivk.parser;

import ru.ivk.lexer.Lexer;
import ru.ivk.lexer.Token;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        String codeExample = "var x;"; // var x = 123; print x + 5;

        System.out.println(codeExample);

        Lexer lexer = new Lexer(codeExample);
        List<Token> tokens = lexer.tokenize();

        Parser parser = new Parser(tokens);
        List<Statement> ast = parser.parse();

        System.out.printf("Успешно распарсено: %d инструкций на верхнем уровне.%n%n", ast.size());

        System.out.println("Инструкции:");

        for (Statement statement : ast) {
            System.out.println(statement.getClass().getSimpleName());
        }
    }
}
