package ru.ivk.interpreter;

import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Parser parser = new Parser(new Lexer("fun initArray(x, y) { return [x, y]; } print initArray(5, 10);").tokenize());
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
