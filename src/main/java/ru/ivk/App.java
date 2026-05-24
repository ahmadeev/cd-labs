package ru.ivk;

import ru.ivk.interpreter.TreeInterpreter;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

public class App {
    public static void main( String[] args ) {
        Parser parser = new Parser(new Lexer("Number[] arr = [23, 42]; print arr;").tokenize());
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        if (!parser.getErrors().isEmpty() || !semanticAnalyzer.getErrors().isEmpty()) {
            System.out.printf("Parser errors: %s%n", parser.getErrors());
            System.out.printf("Semantic errors: %s%n", semanticAnalyzer.getErrors());
            return;
        }

        new TreeInterpreter().interpret(ast);
    }
}
