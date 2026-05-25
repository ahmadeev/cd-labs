package ru.ivk.optimizer;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.CallExpression;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.ReturnStatement;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.DataType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;

@Order(4)
public class OptimizerModuleChecksTest {
    private final AstOptimizer optimizer = new AstOptimizer();

    @Test
    void foldsArithmeticLiterals() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.NumberExpression(2),
                TokenType.PLUS,
                new Expression.NumberExpression(3)
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.NumberExpression number = assertInstanceOf(Expression.NumberExpression.class, optimized);
        assertEquals(5, number.value);
    }

    @Test
    void foldsNestedArithmeticExpressions() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.NumberExpression(2),
                TokenType.PLUS,
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(3),
                        TokenType.STAR,
                        new Expression.NumberExpression(4)
                )
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.NumberExpression number = assertInstanceOf(Expression.NumberExpression.class, optimized);
        assertEquals(14, number.value);
    }

    @Test
    void foldsStringConcatenation() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.BinaryExpression(
                        new Expression.StringExpression("a"),
                        TokenType.PLUS,
                        new Expression.StringExpression("b")
                ),
                TokenType.PLUS,
                new Expression.StringExpression("c")
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.StringExpression string = assertInstanceOf(Expression.StringExpression.class, optimized);
        assertEquals("abc", string.value);
    }

    @Test
    void foldsBooleanExpressions() {
        Expression expression = new Expression.UnaryExpression(
                TokenType.EXCL,
                new Expression.BinaryExpression(
                        new Expression.BooleanExpression(true),
                        TokenType.AND,
                        new Expression.BooleanExpression(false)
                )
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.BooleanExpression bool = assertInstanceOf(Expression.BooleanExpression.class, optimized);
        assertEquals(true, bool.value);
    }

    @Test
    void foldsLiteralComparisons() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.NumberExpression(2),
                TokenType.GT,
                new Expression.NumberExpression(3)
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.BooleanExpression bool = assertInstanceOf(Expression.BooleanExpression.class, optimized);
        assertEquals(false, bool.value);
    }

    @Test
    void keepsDivisionByZeroExpression() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.NumberExpression(10),
                TokenType.SLASH,
                new Expression.NumberExpression(0)
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.BinaryExpression binary = assertInstanceOf(Expression.BinaryExpression.class, optimized);
        assertEquals(TokenType.SLASH, binary.operator);
        assertInstanceOf(Expression.NumberExpression.class, binary.left);
        assertInstanceOf(Expression.NumberExpression.class, binary.right);
    }

    @Test
    void keepsExpressionsWithVariables() {
        Expression expression = new Expression.BinaryExpression(
                new Expression.VariableExpression("x"),
                TokenType.PLUS,
                new Expression.NumberExpression(1)
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.BinaryExpression binary = assertInstanceOf(Expression.BinaryExpression.class, optimized);
        assertInstanceOf(Expression.VariableExpression.class, binary.left);
        assertInstanceOf(Expression.NumberExpression.class, binary.right);
    }

    @Test
    void simplifiesIfWithTrueCondition() {
        Statement thenBranch = new Statement.PrintStatement(new Expression.StringExpression("then"));
        Statement elseBranch = new Statement.PrintStatement(new Expression.StringExpression("else"));
        Statement statement = new Statement.IfStatement(
                new Expression.BooleanExpression(true),
                thenBranch,
                elseBranch
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.PrintStatement print = assertInstanceOf(Statement.PrintStatement.class, optimized);
        Expression.StringExpression value = assertInstanceOf(Expression.StringExpression.class, print.expression);
        assertEquals("then", value.value);
    }

    @Test
    void keepsBlockScopeWhenSimplifyingIfWithTrueCondition() {
        Statement.BlockStatement thenBranch = new Statement.BlockStatement(List.of(
                new Statement.VarStatement(
                        DataType.NUMBER,
                        "local",
                        new Expression.NumberExpression(1)
                )
        ));
        Statement statement = new Statement.IfStatement(
                new Expression.BooleanExpression(true),
                thenBranch
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.BlockStatement block = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(1, block.statements.size());
        Statement.VarStatement local = assertInstanceOf(Statement.VarStatement.class, block.statements.get(0));
        assertEquals("local", local.name);
    }

    @Test
    void simplifiesIfWithFalseCondition() {
        Statement thenBranch = new Statement.PrintStatement(new Expression.StringExpression("then"));
        Statement elseBranch = new Statement.PrintStatement(new Expression.StringExpression("else"));
        Statement statement = new Statement.IfStatement(
                new Expression.BooleanExpression(false),
                thenBranch,
                elseBranch
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.PrintStatement print = assertInstanceOf(Statement.PrintStatement.class, optimized);
        Expression.StringExpression value = assertInstanceOf(Expression.StringExpression.class, print.expression);
        assertEquals("else", value.value);
    }

    @Test
    void keepsBlockScopeWhenSimplifyingIfWithFalseCondition() {
        Statement.BlockStatement elseBranch = new Statement.BlockStatement(List.of(
                new Statement.VarStatement(
                        DataType.NUMBER,
                        "local",
                        new Expression.NumberExpression(2)
                )
        ));
        Statement statement = new Statement.IfStatement(
                new Expression.BooleanExpression(false),
                new Statement.PrintStatement(new Expression.StringExpression("then")),
                elseBranch
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.BlockStatement block = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(1, block.statements.size());
        Statement.VarStatement local = assertInstanceOf(Statement.VarStatement.class, block.statements.get(0));
        assertEquals("local", local.name);
    }

    @Test
    void simplifiesIfFalseWithoutElseToEmptyBlock() {
        Statement statement = new Statement.IfStatement(
                new Expression.BooleanExpression(false),
                new Statement.PrintStatement(new Expression.StringExpression("then"))
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.BlockStatement block = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(0, block.statements.size());
    }

    @Test
    void simplifiesIfAfterConditionFolding() {
        Statement statement = new Statement.IfStatement(
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(4),
                        TokenType.EQEQ,
                        new Expression.NumberExpression(4)
                ),
                new Statement.PrintStatement(new Expression.StringExpression("then")),
                new Statement.PrintStatement(new Expression.StringExpression("else"))
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.PrintStatement print = assertInstanceOf(Statement.PrintStatement.class, optimized);
        Expression.StringExpression value = assertInstanceOf(Expression.StringExpression.class, print.expression);
        assertEquals("then", value.value);
    }

    @Test
    void removesStatementsAfterReturnInsideBlock() {
        Statement.BlockStatement block = new Statement.BlockStatement(List.of(
                new ReturnStatement(new Expression.NumberExpression(5), 1, 1),
                new Statement.PrintStatement(new Expression.StringExpression("unreachable"))
        ));

        Statement optimized = optimizer.optimizeStatement(block);

        Statement.BlockStatement optimizedBlock = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(1, optimizedBlock.statements.size());
        assertInstanceOf(ReturnStatement.class, optimizedBlock.statements.get(0));
    }

    @Test
    void simplifiesWhileFalseToEmptyBlock() {
        Statement statement = new Statement.WhileStatement(
                new Expression.BooleanExpression(false),
                new Statement.PrintStatement(new Expression.StringExpression("unreachable"))
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.BlockStatement block = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(0, block.statements.size());
    }

    @Test
    void doesNotMutateSourceAst() {
        Expression.BinaryExpression source = new Expression.BinaryExpression(
                new Expression.NumberExpression(2),
                TokenType.PLUS,
                new Expression.NumberExpression(3)
        );

        Expression optimized = optimizer.optimizeExpression(source);

        assertNotSame(source, optimized);
        assertInstanceOf(Expression.NumberExpression.class, optimized);
        assertInstanceOf(Expression.NumberExpression.class, source.left);
        assertInstanceOf(Expression.NumberExpression.class, source.right);
        assertEquals(TokenType.PLUS, source.operator);
    }

    @Test
    void keepsFunctionCallsAndOptimizesArguments() {
        Statement.BlockStatement block = new Statement.BlockStatement(List.of(
                new Statement.ExpressionStatement(
                        new CallExpression(
                                "foo",
                                List.of(new Expression.BinaryExpression(
                                        new Expression.NumberExpression(1),
                                        TokenType.PLUS,
                                        new Expression.NumberExpression(2)
                                )),
                                1,
                                1
                        )
                )
        ));

        Statement optimized = optimizer.optimizeStatement(block);

        Statement.BlockStatement optimizedBlock = assertInstanceOf(Statement.BlockStatement.class, optimized);
        assertEquals(1, optimizedBlock.statements.size());

        Statement.ExpressionStatement expressionStatement = assertInstanceOf(
                Statement.ExpressionStatement.class,
                optimizedBlock.statements.get(0)
        );
        CallExpression call = assertInstanceOf(CallExpression.class, expressionStatement.expression);
        Expression.NumberExpression argument = assertInstanceOf(Expression.NumberExpression.class, call.arguments.get(0));

        assertEquals("foo", call.calleeName);
        assertEquals(3, argument.value);
    }

    @Test
    void optimizesVariableInitializerWithoutChangingDeclaration() {
        Statement.VarStatement statement = new Statement.VarStatement(
                DataType.NUMBER,
                "x",
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(10),
                        TokenType.MINUS,
                        new Expression.NumberExpression(4)
                )
        );

        Statement optimized = optimizer.optimizeStatement(statement);

        Statement.VarStatement varStatement = assertInstanceOf(Statement.VarStatement.class, optimized);
        Expression.NumberExpression initializer = assertInstanceOf(
                Expression.NumberExpression.class,
                varStatement.initializer
        );

        assertEquals(DataType.NUMBER, varStatement.type);
        assertEquals("x", varStatement.name);
        assertEquals(6, initializer.value);
    }

    @Test
    void optimizesArrayElements() {
        Expression expression = new Expression.ArrayExpression(List.of(
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(1),
                        TokenType.PLUS,
                        new Expression.NumberExpression(2)
                )
        ));

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.ArrayExpression array = assertInstanceOf(Expression.ArrayExpression.class, optimized);
        Expression.NumberExpression element = assertInstanceOf(Expression.NumberExpression.class, array.elements.get(0));
        assertEquals(3, element.value);
    }

    @Test
    void optimizesArrayIndexParts() {
        Expression expression = new Expression.IndexExpression(
                new Expression.ArrayExpression(List.of(new Expression.NumberExpression(10))),
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(0),
                        TokenType.PLUS,
                        new Expression.NumberExpression(0)
                )
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.IndexExpression index = assertInstanceOf(Expression.IndexExpression.class, optimized);
        assertInstanceOf(Expression.ArrayExpression.class, index.target);
        Expression.NumberExpression indexValue = assertInstanceOf(Expression.NumberExpression.class, index.index);
        assertEquals(0, indexValue.value);
    }

    @Test
    void keepsArrayIndexAssignmentAndOptimizesParts() {
        Expression expression = new Expression.IndexAssignExpression(
                new Expression.VariableExpression("arr"),
                new Expression.NumberExpression(0),
                new Expression.BinaryExpression(
                        new Expression.NumberExpression(5),
                        TokenType.STAR,
                        new Expression.NumberExpression(2)
                )
        );

        Expression optimized = optimizer.optimizeExpression(expression);

        Expression.IndexAssignExpression assignment = assertInstanceOf(
                Expression.IndexAssignExpression.class,
                optimized
        );
        assertInstanceOf(Expression.VariableExpression.class, assignment.target);
        assertInstanceOf(Expression.NumberExpression.class, assignment.index);
        Expression.NumberExpression value = assertInstanceOf(Expression.NumberExpression.class, assignment.value);
        assertEquals(10, value.value);
    }
}
