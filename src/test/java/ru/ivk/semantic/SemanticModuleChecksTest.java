package ru.ivk.semantic;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.Parser;
import ru.ivk.parser.ast.Statement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Order(3)
public class SemanticModuleChecksTest {
    @Test
    void reportsInvalidBinaryExpressionTypes() {
        SemanticAnalyzer semanticAnalyzer = analyze("var x = (1 + true) * (false - \"x\");");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void allowsFunctionParametersWithUnknownType() {
        SemanticAnalyzer semanticAnalyzer = analyze("Boolean is = true; fun meow(x, y) { return x + y; }");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsUnusedVariableWarning() {
        SemanticAnalyzer semanticAnalyzer = analyze("var x = 0;");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
        assertFalse(semanticAnalyzer.getWarnings().isEmpty());
    }

    @Test
    void allowsArrayWithSameElementTypes() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, 2, 3];");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void allowsEmptyArrayWithExplicitType() {
        SemanticAnalyzer semanticAnalyzer = analyze("Number[] arr = [];");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsArrayWithMixedElementTypes() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, \"text\"];");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsEmptyArrayWithoutExplicitType() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [];");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void allowsArrayIndexRead() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, 2, 3]; var item = arr[0];");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsIndexingNonArray() {
        SemanticAnalyzer semanticAnalyzer = analyze("var x = 1; var item = x[0];");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsArrayIndexWithNonNumberType() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, 2, 3]; var item = arr[\"0\"];");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void allowsArrayIndexAssignment() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, 2, 3]; arr[0] = 10;");

        assertTrue(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsArrayIndexAssignmentWithWrongValueType() {
        SemanticAnalyzer semanticAnalyzer = analyze("var arr = [1, 2, 3]; arr[0] = \"text\";");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    @Test
    void reportsArrayIndexAssignmentOnNonArray() {
        SemanticAnalyzer semanticAnalyzer = analyze("var x = 1; x[0] = 10;");

        assertFalse(semanticAnalyzer.getErrors().isEmpty());
    }

    private SemanticAnalyzer analyze(String code) {
        Parser parser = new Parser(new Lexer(code).tokenize());
        List<Statement> ast = parser.parse();
        assertTrue(parser.getErrors().isEmpty());

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(ast);

        return semanticAnalyzer;
    }
}
