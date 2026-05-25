package ru.ivk.interpreter;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.SemanticAnalyzer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Order(4)
public class InterpreterModuleChecksTest {
    @Test
    void interpretsArithmeticAndPrintProgram() {
        interpret("var x = 123; print x + 5;");
    }

    @Test
    void interpretsStringConcatenationProgram() {
        interpret("var x = \"result: \"; var y = 10; print x + y;");
    }

    @Test
    void interpretsLoopProgram() {
        interpret("var x = 0; while (x < 3) { print x; x = x + 1; }");
    }

    @Test
    void interpretsIfElseProgram() {
        interpret("var x = 10; if (x > 5) { print \"big\"; } else { print \"small\"; }");
    }

    @Test
    void interpretsFunctionCallProgram() {
        interpret("fun add(x, y) { return x + y; } print add(5, 10);");
    }

    @Test
    void interpretsArrayLiteralProgram() {
        interpret("Number[] arr = [1, 2, 3]; print arr;");
    }

    @Test
    void interpretsArrayIndexReadProgram() {
        interpret("Number[] arr = [1, 2, 3]; print arr[1];");
    }

    @Test
    void interpretsArrayIndexAssignmentProgram() {
        interpret("Number[] arr = [1, 2, 3]; arr[1] = 10; print arr[1];");
    }

    @Test
    void handlesArrayIndexOutOfBoundsProgram() {
        interpret("Number[] arr = [1, 2, 3]; print arr[10];");
    }

    private void interpret(String code) {
        Parser parser = new Parser(new Lexer(code).tokenize());
        List<Statement> ast = parser.parse();
        assertTrue(parser.getErrors().isEmpty());

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        assertTrue(semanticAnalyzer.getErrors().isEmpty());

        TreeInterpreter interpreter = new TreeInterpreter();
        interpreter.interpret(ast);
    }
}
