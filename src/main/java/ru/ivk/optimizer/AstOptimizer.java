package ru.ivk.optimizer;

import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.CallExpression;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.FunctionStatement;
import ru.ivk.parser.ast.ReturnStatement;
import ru.ivk.parser.ast.Statement;

import java.util.ArrayList;
import java.util.List;

public class AstOptimizer {
    public List<Statement> optimize(List<Statement> statements) {
        List<Statement> optimized = new ArrayList<>();

        for (Statement statement : statements) {
            optimized.add(optimizeStatement(statement));
        }

        return optimized;
    }

    public Statement optimizeStatement(Statement statement) {
        if (statement instanceof Statement.ExpressionStatement) {
            return optimizeExpressionStatement((Statement.ExpressionStatement) statement);
        }
        if (statement instanceof Statement.PrintStatement) {
            return optimizePrintStatement((Statement.PrintStatement) statement);
        }
        if (statement instanceof Statement.VarStatement) {
            return optimizeVarStatement((Statement.VarStatement) statement);
        }
        if (statement instanceof Statement.BlockStatement) {
            return optimizeBlockStatement((Statement.BlockStatement) statement);
        }
        if (statement instanceof Statement.IfStatement) {
            return optimizeIfStatement((Statement.IfStatement) statement);
        }
        if (statement instanceof Statement.WhileStatement) {
            return optimizeWhileStatement((Statement.WhileStatement) statement);
        }
        if (statement instanceof FunctionStatement) {
            return optimizeFunctionStatement((FunctionStatement) statement);
        }
        if (statement instanceof ReturnStatement) {
            return optimizeReturnStatement((ReturnStatement) statement);
        }

        throw new IllegalArgumentException("Unsupported statement type: " + statement.getClass().getSimpleName());
    }

    public Expression optimizeExpression(Expression expression) {
        if (expression == null) {
            return null;
        }

        if (expression instanceof Expression.NumberExpression) {
            return new Expression.NumberExpression(((Expression.NumberExpression) expression).value);
        }
        if (expression instanceof Expression.StringExpression) {
            return new Expression.StringExpression(((Expression.StringExpression) expression).value);
        }
        if (expression instanceof Expression.BooleanExpression) {
            return new Expression.BooleanExpression(((Expression.BooleanExpression) expression).value);
        }
        if (expression instanceof Expression.VariableExpression) {
            return new Expression.VariableExpression(((Expression.VariableExpression) expression).name);
        }
        if (expression instanceof Expression.BinaryExpression) {
            return optimizeBinaryExpression((Expression.BinaryExpression) expression);
        }
        if (expression instanceof Expression.UnaryExpression) {
            return optimizeUnaryExpression((Expression.UnaryExpression) expression);
        }
        if (expression instanceof Expression.AssignExpression) {
            return optimizeAssignExpression((Expression.AssignExpression) expression);
        }
        if (expression instanceof Expression.ArrayExpression) {
            return optimizeArrayExpression((Expression.ArrayExpression) expression);
        }
        if (expression instanceof Expression.IndexExpression) {
            return optimizeIndexExpression((Expression.IndexExpression) expression);
        }
        if (expression instanceof Expression.IndexAssignExpression) {
            return optimizeIndexAssignExpression((Expression.IndexAssignExpression) expression);
        }
        if (expression instanceof CallExpression) {
            return optimizeCallExpression((CallExpression) expression);
        }

        throw new IllegalArgumentException("Unsupported expression type: " + expression.getClass().getSimpleName());
    }

    private Statement optimizeExpressionStatement(Statement.ExpressionStatement statement) {
        return new Statement.ExpressionStatement(optimizeExpression(statement.expression));
    }

    private Statement optimizePrintStatement(Statement.PrintStatement statement) {
        return new Statement.PrintStatement(optimizeExpression(statement.expression));
    }

    private Statement optimizeVarStatement(Statement.VarStatement statement) {
        return new Statement.VarStatement(
                statement.semanticType,
                statement.name,
                optimizeExpression(statement.initializer)
        );
    }

    private Statement optimizeBlockStatement(Statement.BlockStatement statement) {
        List<Statement> optimizedStatements = new ArrayList<>();

        for (Statement innerStatement : statement.statements) {
            Statement optimizedStatement = optimizeStatement(innerStatement);
            optimizedStatements.add(optimizedStatement);

            if (isTerminatingStatement(optimizedStatement)) {
                break;
            }
        }

        return new Statement.BlockStatement(optimizedStatements);
    }

    private Statement optimizeIfStatement(Statement.IfStatement statement) {
        Expression condition = optimizeExpression(statement.condition);
        Statement thenBranch = optimizeStatement(statement.thenBranch);
        Statement elseBranch = statement.elseBranch == null ? null : optimizeStatement(statement.elseBranch);

        if (condition instanceof Expression.BooleanExpression) {
            boolean value = ((Expression.BooleanExpression) condition).value;

            if (value) {
                return thenBranch;
            }

            return elseBranch == null ? new Statement.BlockStatement(List.of()) : elseBranch;
        }

        return new Statement.IfStatement(condition, thenBranch, elseBranch);
    }

    private Statement optimizeWhileStatement(Statement.WhileStatement statement) {
        Expression condition = optimizeExpression(statement.condition);
        Statement body = optimizeStatement(statement.body);

        if (condition instanceof Expression.BooleanExpression
                && !((Expression.BooleanExpression) condition).value) {
            return new Statement.BlockStatement(List.of());
        }

        return new Statement.WhileStatement(condition, body);
    }

    private Statement optimizeFunctionStatement(FunctionStatement statement) {
        Statement.BlockStatement body = (Statement.BlockStatement) optimizeStatement(statement.body);

        return new FunctionStatement(
                statement.name,
                new ArrayList<>(statement.parameters),
                body,
                statement.line,
                statement.col
        );
    }

    private Statement optimizeReturnStatement(ReturnStatement statement) {
        return new ReturnStatement(optimizeExpression(statement.value), statement.line, statement.col);
    }

    private Expression optimizeBinaryExpression(Expression.BinaryExpression expression) {
        Expression left = optimizeExpression(expression.left);
        Expression right = optimizeExpression(expression.right);

        Expression folded = foldBinaryExpression(left, expression.operator, right);

        if (folded != null) {
            return folded;
        }

        return new Expression.BinaryExpression(left, expression.operator, right);
    }

    private Expression optimizeUnaryExpression(Expression.UnaryExpression expression) {
        Expression right = optimizeExpression(expression.right);

        if (expression.operator == TokenType.MINUS && right instanceof Expression.NumberExpression) {
            return new Expression.NumberExpression(-((Expression.NumberExpression) right).value);
        }

        if (expression.operator == TokenType.EXCL && right instanceof Expression.BooleanExpression) {
            return new Expression.BooleanExpression(!((Expression.BooleanExpression) right).value);
        }

        return new Expression.UnaryExpression(expression.operator, right);
    }

    private Expression optimizeAssignExpression(Expression.AssignExpression expression) {
        return new Expression.AssignExpression(expression.name, optimizeExpression(expression.value));
    }

    private Expression optimizeArrayExpression(Expression.ArrayExpression expression) {
        List<Expression> elements = new ArrayList<>();

        for (Expression element : expression.elements) {
            elements.add(optimizeExpression(element));
        }

        return new Expression.ArrayExpression(elements);
    }

    private Expression optimizeIndexExpression(Expression.IndexExpression expression) {
        return new Expression.IndexExpression(
                optimizeExpression(expression.target),
                optimizeExpression(expression.index)
        );
    }

    private Expression optimizeIndexAssignExpression(Expression.IndexAssignExpression expression) {
        return new Expression.IndexAssignExpression(
                optimizeExpression(expression.target),
                optimizeExpression(expression.index),
                optimizeExpression(expression.value)
        );
    }

    private Expression optimizeCallExpression(CallExpression expression) {
        List<Expression> arguments = new ArrayList<>();

        for (Expression argument : expression.arguments) {
            arguments.add(optimizeExpression(argument));
        }

        return new CallExpression(expression.calleeName, arguments, expression.line, expression.col);
    }

    private Expression foldBinaryExpression(Expression left, TokenType operator, Expression right) {
        if (left instanceof Expression.NumberExpression && right instanceof Expression.NumberExpression) {
            return foldNumberBinaryExpression(
                    ((Expression.NumberExpression) left).value,
                    operator,
                    ((Expression.NumberExpression) right).value
            );
        }

        if (left instanceof Expression.StringExpression && right instanceof Expression.StringExpression) {
            return foldStringBinaryExpression(
                    ((Expression.StringExpression) left).value,
                    operator,
                    ((Expression.StringExpression) right).value
            );
        }

        if (left instanceof Expression.BooleanExpression && right instanceof Expression.BooleanExpression) {
            return foldBooleanBinaryExpression(
                    ((Expression.BooleanExpression) left).value,
                    operator,
                    ((Expression.BooleanExpression) right).value
            );
        }

        return null;
    }

    private Expression foldNumberBinaryExpression(double left, TokenType operator, double right) {
        switch (operator) {
            case PLUS:
                return new Expression.NumberExpression(left + right);
            case MINUS:
                return new Expression.NumberExpression(left - right);
            case STAR:
                return new Expression.NumberExpression(left * right);
            case SLASH:
                if (right == 0) {
                    return null;
                }

                return new Expression.NumberExpression(left / right);
            case GT:
                return new Expression.BooleanExpression(left > right);
            case GTEQ:
                return new Expression.BooleanExpression(left >= right);
            case LT:
                return new Expression.BooleanExpression(left < right);
            case LTEQ:
                return new Expression.BooleanExpression(left <= right);
            case EQEQ:
                return new Expression.BooleanExpression(left == right);
            case NEQ:
                return new Expression.BooleanExpression(left != right);
            default:
                return null;
        }
    }

    private Expression foldStringBinaryExpression(String left, TokenType operator, String right) {
        switch (operator) {
            case PLUS:
                return new Expression.StringExpression(left + right);
            case EQEQ:
                return new Expression.BooleanExpression(left.equals(right));
            case NEQ:
                return new Expression.BooleanExpression(!left.equals(right));
            default:
                return null;
        }
    }

    private Expression foldBooleanBinaryExpression(boolean left, TokenType operator, boolean right) {
        switch (operator) {
            case AND:
                return new Expression.BooleanExpression(left && right);
            case OR:
                return new Expression.BooleanExpression(left || right);
            case EQEQ:
                return new Expression.BooleanExpression(left == right);
            case NEQ:
                return new Expression.BooleanExpression(left != right);
            default:
                return null;
        }
    }

    private boolean isTerminatingStatement(Statement statement) {
        return statement instanceof ReturnStatement;
    }
}
