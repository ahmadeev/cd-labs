package ru.ivk.semantic;

import ru.ivk.lexer.Lexer;
import ru.ivk.lexer.Token;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        // var y = 1; // used = false
        // var x = 123; print x + 5; var y; // init = false, used = false
        // var y; { y = 1; } // ok
        // var y; // init = false, used = false;
        // var y = 0; var x; while (y < 1) { x = 1; y = y + 1; } // ok
        // var y = 0; var x; if (y < 1) { x = 1; } // ok
        // var y = 0; var x; if (y < 1) { y = 1; } // init = false, used = false
        String codeExample = "var x; var y = x + 1;";

        // x = 1; // def = false
        // var y = 1; // used = false
        // var x; var y = x + 1; // init = false

        System.out.println(codeExample);

        Lexer lexer = new Lexer(codeExample);
        List<Token> tokens = lexer.tokenize();

        Parser parser = new Parser(tokens);
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);
        System.out.printf("Errors: %s%n", semanticAnalyzer.getErrors());
        System.out.printf("Warnings: %s%n", semanticAnalyzer.getWarnings());
    }
}
