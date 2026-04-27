package ru.ivk.semantic;

import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Parser parser = new Parser(new Lexer("Boolean is = true; fun meow(x, y) { return x + y; }").tokenize());
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        System.out.printf("Parser errors: %s%n", parser.getErrors());
        System.out.printf("Semantic errors: %s%n", semanticAnalyzer.getErrors());
        System.out.printf("Semantic warnings: %s%n", semanticAnalyzer.getWarnings());
    }
}
