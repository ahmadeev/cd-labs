package ru.ivk.interpreter;

import ru.ivk.lexer.Lexer;
import ru.ivk.lexer.Token;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        String[] codeExamples = new String[]{
                "var x = 123; print x + 5;",
                "var x = \"result: \"; var y = 10; print x + y;",
                "var x = 0; while (x < 3) { print x; x = x + 1; }",
                "var x = 10; if (x > 5) { print \"big\"; } else { print \"small\"; }",
                "fun add(x, y) { return x + y; } print add(5, 10);"
        };

        for (String codeExample : codeExamples) {
            System.out.println("============ " + codeExample + " ============");

            Lexer lexer = new Lexer(codeExample);
            List<Token> tokens = lexer.tokenize();

            Parser parser = new Parser(tokens);
            List<Statement> ast = parser.parse();

            SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
            semanticAnalyzer.analyze(ast);

            if (!semanticAnalyzer.getErrors().isEmpty()) {
                System.out.printf("Errors: %s%n", semanticAnalyzer.getErrors());
                System.out.printf("Warnings: %s%n%n", semanticAnalyzer.getWarnings());
                continue;
            }

            TreeInterpreter interpreter = new TreeInterpreter();
            interpreter.interpret(ast);

            if (!semanticAnalyzer.getWarnings().isEmpty()) {
                System.out.printf("Warnings: %s%n", semanticAnalyzer.getWarnings());
            }

            System.out.println();
        }
    }
}
