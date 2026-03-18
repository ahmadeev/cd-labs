package ru.ivk.semantic;

import ru.ivk.lexer.Lexer;
import ru.ivk.lexer.Token;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        String codeExample = "var x = 123; print x + 5; var y;";

        System.out.println(codeExample);

        Lexer lexer = new Lexer(codeExample);
        List<Token> tokens = lexer.tokenize();

        Parser parser = new Parser(tokens);
        List<Statement> ast = parser.parse();

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);
        System.out.printf("Errors: %s", semanticAnalyzer.getErrors());
    }
}
