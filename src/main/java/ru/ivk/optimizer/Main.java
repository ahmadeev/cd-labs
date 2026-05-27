package ru.ivk.optimizer;

import ru.ivk.interpreter.TreeInterpreter;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import javax.swing.plaf.nimbus.State;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Parser parser = new Parser(new Lexer("print 5 + 10;").tokenize());
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        if (!parser.getErrors().isEmpty() || !semanticAnalyzer.getErrors().isEmpty()) {
            System.out.printf("Parser errors: %s%n", parser.getErrors());
            System.out.printf("Semantic errors: %s%n", semanticAnalyzer.getErrors());
            return;
        }

        AstOptimizer optimizer = new AstOptimizer();

        List<Statement> optimizedAst = optimizer.optimize(ast);

        System.out.println(ast);
        System.out.println(optimizedAst);
    }
}
