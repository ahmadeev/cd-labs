package ru.ivk.parser;

import ru.ivk.lexer.Lexer;
import ru.ivk.lexer.Token;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.Statement;

import java.util.List;

public class Main {
    public static void main(String[] args) {
//        String codeExample = "var x = true;"; // var x = 123; print x + 5; // String x; Number y; Boolean z;
        String codeExample = "Boolean is = true; fun meow() { return a + b; }";

        System.out.println(codeExample);

        Lexer lexer = new Lexer(codeExample);
        List<Token> tokens = lexer.tokenize();

        Parser parser = new Parser(tokens);
        List<Statement> ast = parser.parse();

        System.out.printf("Успешно распарсено: %d инструкций на верхнем уровне.%n%n", ast.size());

        System.out.println("Инструкции:");

        for (Statement statement : ast) {
//            System.out.println(statement.getClass().getSimpleName());

            if (statement instanceof Statement.VarStatement) {
                System.out.printf("%s: %s%n", statement.getClass().getSimpleName(), ((Statement.VarStatement) statement).type);
                System.out.println(((Statement.VarStatement) statement).initializer);
//                System.out.println(((Expression.StringExpression) (((Statement.VarStatement) statement).initializer)).value);
            } else {
                System.out.println(statement.getClass().getSimpleName());
            }
        }
    }
}
