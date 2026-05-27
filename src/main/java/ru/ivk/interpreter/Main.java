package ru.ivk.interpreter;

import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        String[] examples = new String[]{
                "var arr = [5, 10]; print arr; arr[1] = 15; print arr;",
                "var arr = [5, 10]; arr[2] = 15;",
        };

        for (String example : examples) {
            runExample(example);
        }
    }

    static void runExample(String code) {
        Parser parser = new Parser(new Lexer(code).tokenize());
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        if (!parser.getErrors().isEmpty() || !semanticAnalyzer.getErrors().isEmpty()) {
            System.out.printf("Parser errors: %s%n", parser.getErrors());
            System.out.printf("Semantic errors: %s%n", semanticAnalyzer.getErrors());
            return;
        }

        new TreeInterpreter().interpret(ast);

        System.out.println("===== конец выполнения =====");
    }
}
