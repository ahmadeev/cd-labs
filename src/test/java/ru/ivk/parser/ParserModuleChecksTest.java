package ru.ivk.parser;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.ast.FunctionStatement;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.DataType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Order(2)
public class ParserModuleChecksTest {
    @Test
    void parsesVariableAndFunctionStatements() {
        Parser parser = new Parser(new Lexer("Boolean is = true; fun meow(x, y) { return x + y; }").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(2, ast.size());
        assertInstanceOf(Statement.VarStatement.class, ast.get(0));

        FunctionStatement function = assertInstanceOf(FunctionStatement.class, ast.get(1));
        assertEquals("meow", function.name);
        assertEquals(List.of("x", "y"), function.parameters);
        assertEquals(1, function.body.statements.size());
    }

    @Test
    void parsesTypedArrayDeclaration() {
        Parser parser = new Parser(new Lexer("Number[] arr = [1, 2, 3];").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(1, ast.size());

        Statement.VarStatement variable = assertInstanceOf(Statement.VarStatement.class, ast.get(0));
        assertEquals("arr", variable.name);
        assertTrue(variable.semanticType.isArray());
        assertEquals(DataType.NUMBER, variable.semanticType.getElementType().getBaseType());

        Expression.ArrayExpression array = assertInstanceOf(Expression.ArrayExpression.class, variable.initializer);
        assertEquals(3, array.elements.size());
    }

    @Test
    void parsesVarArrayDeclaration() {
        Parser parser = new Parser(new Lexer("var arr = [true, false];").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(1, ast.size());

        Statement.VarStatement variable = assertInstanceOf(Statement.VarStatement.class, ast.get(0));
        assertEquals("arr", variable.name);
        assertNull(variable.semanticType);

        Expression.ArrayExpression array = assertInstanceOf(Expression.ArrayExpression.class, variable.initializer);
        assertEquals(2, array.elements.size());
    }

    @Test
    void parsesArrayIndexExpression() {
        Parser parser = new Parser(new Lexer("var item = arr[0];").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(1, ast.size());

        Statement.VarStatement variable = assertInstanceOf(Statement.VarStatement.class, ast.get(0));
        Expression.IndexExpression indexExpression = assertInstanceOf(
                Expression.IndexExpression.class,
                variable.initializer
        );

        assertInstanceOf(Expression.VariableExpression.class, indexExpression.target);
        assertInstanceOf(Expression.NumberExpression.class, indexExpression.index);
    }

    @Test
    void parsesArrayLiteralIndexExpression() {
        Parser parser = new Parser(new Lexer("var item = [1, 2][0];").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(1, ast.size());

        Statement.VarStatement variable = assertInstanceOf(Statement.VarStatement.class, ast.get(0));
        Expression.IndexExpression indexExpression = assertInstanceOf(
                Expression.IndexExpression.class,
                variable.initializer
        );

        assertInstanceOf(Expression.ArrayExpression.class, indexExpression.target);
        assertInstanceOf(Expression.NumberExpression.class, indexExpression.index);
    }

    @Test
    void parsesArrayIndexAssignmentExpression() {
        Parser parser = new Parser(new Lexer("arr[1] = 10;").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(1, ast.size());

        Statement.ExpressionStatement statement = assertInstanceOf(Statement.ExpressionStatement.class, ast.get(0));
        Expression.IndexAssignExpression assignment = assertInstanceOf(
                Expression.IndexAssignExpression.class,
                statement.expression
        );

        assertInstanceOf(Expression.VariableExpression.class, assignment.target);
        assertInstanceOf(Expression.NumberExpression.class, assignment.index);
        assertInstanceOf(Expression.NumberExpression.class, assignment.value);
    }
}
