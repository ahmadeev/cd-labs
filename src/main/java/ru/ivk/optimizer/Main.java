package ru.ivk.optimizer;

import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Parser parser = new Parser(new Lexer("print 5 + 10; if (false) { print \"false\"; } print \"meow\" + \"woem\";").tokenize());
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

        System.out.println("ast:");
        for (Statement stmt : ast) {
            System.out.println(stmt);
        }
        System.out.println();

        System.out.println("optimized ast:");
        for (Statement stmt : optimizedAst) {
            System.out.println(stmt);
        }
    }
}
