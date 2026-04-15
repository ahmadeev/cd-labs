package ru.ivk.semantic;

import lombok.Getter;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.Statement;
import ru.ivk.types.Types;

import java.util.ArrayList;
import java.util.List;

public class SemanticAnalyzer {
    private SemanticEnvironment environment = new SemanticEnvironment(null);
    @Getter
    private final List<String> errors = new ArrayList<>();
    @Getter
    private final List<String> warnings = new ArrayList<>();

    public void analyze(List<Statement> statements) {
        for (Statement statement : statements) {
            visitStatement(statement);
        }

        warnings.addAll(environment.scan());
    }

    public void visitStatement(Statement statement) {
        if (statement instanceof Statement.VarStatement) {
            Statement.VarStatement varStatement = (Statement.VarStatement) statement;

            Types variableType = Types.orError(varStatement.type);
            Types valueType = variableType;

            if (varStatement.initializer != null) {
                valueType = visitExpression(varStatement.initializer);
            }

            if (!variableType.isError() && !valueType.isError() && variableType != valueType) {
                errors.add(String.format("Type mismatch in assignment: %s = %s.%n", variableType, valueType));
            }

            if (!environment.defineVariable(varStatement.name, varStatement.type)) {
                errors.add(String.format("Variable '%s' is already defined.", varStatement.name));
            }

            if (varStatement.initializer != null && environment.isVariableDefined(varStatement.name)) {
                environment.initializeVariable(varStatement.name);
            }
        } else if (statement instanceof Statement.PrintStatement) {
            Statement.PrintStatement printStatement = (Statement.PrintStatement) statement;

            visitExpression(printStatement.expression);
        } else if (statement instanceof Statement.ExpressionStatement) {
            Statement.ExpressionStatement expressionStatement = (Statement.ExpressionStatement) statement;

            visitExpression(expressionStatement.expression);
        } else if (statement instanceof Statement.BlockStatement) {
            Statement.BlockStatement blockStatement = (Statement.BlockStatement) statement;

            SemanticEnvironment previousEnvironment = environment;
            environment = new SemanticEnvironment(previousEnvironment);

            for (Statement innerStatement : blockStatement.statements) {
                visitStatement(innerStatement);
            }

            warnings.addAll(environment.scan());

            environment = previousEnvironment;
        } else if (statement instanceof Statement.IfStatement) {
            Statement.IfStatement ifStatement = (Statement.IfStatement) statement;

            visitExpression(ifStatement.condition);
            visitStatement(ifStatement.thenBranch);
            if (ifStatement.elseBranch != null) {
                visitStatement(ifStatement.elseBranch);
            }
        } else if (statement instanceof Statement.WhileStatement) {
            Statement.WhileStatement whileStatement = (Statement.WhileStatement) statement;

            visitExpression(whileStatement.condition);
            visitStatement(whileStatement.body);
        } else {
            errors.add(String.format("Unsupported statement type: %s", statement.getClass().getSimpleName()));
        }
    }


    public Types visitExpression(Expression expression) {
        if (
                expression instanceof Expression.NumberExpression ||
                expression instanceof Expression.StringExpression ||
                expression instanceof Expression.BooleanExpression
        ) {
            return getTypeFromExpressionInstance(expression);
        } else if (expression instanceof Expression.VariableExpression) {
            Expression.VariableExpression v = (Expression.VariableExpression) expression;

            if (!environment.isVariableDefined(v.name)) {
                errors.add(String.format("Variable '%s' is not defined.", v.name));

                return Types.ERROR;
            } else {
                environment.useVariable(v.name);

                return Types.orError(environment.getVariableType(v.name));
            }
        } else if (expression instanceof Expression.AssignExpression) {
            Expression.AssignExpression a = (Expression.AssignExpression) expression;

            Types valueType = visitExpression(a.value);

            if (!environment.isVariableDefined(a.name)) {
                errors.add(String.format("Variable '%s' is not defined.", a.name));

                return Types.ERROR;
            } else {
                environment.initializeVariable(a.name);
                environment.useVariable(a.name);

                Types variableType = Types.orError(environment.getVariableType(a.name));

                if (!variableType.isError() && !valueType.isError() && variableType != valueType) {
                    errors.add(String.format("Type mismatch in assignment: %s = %s.%n", variableType, valueType));
                }

                return variableType;
            }
        } else if (expression instanceof Expression.BinaryExpression) {
            Expression.BinaryExpression b = (Expression.BinaryExpression) expression;

            Types leftType = visitExpression(b.left);
            Types rightType = visitExpression(b.right);

            if (leftType.isError() || rightType.isError()) {
                return Types.ERROR;
            }

            if (leftType != rightType) {
                errors.add(String.format("Type Mismatch Error: %s, %s",
                        leftType, rightType));

                return Types.ERROR;
            }

            return leftType;
        } else if (expression instanceof Expression.UnaryExpression) {
            Expression.UnaryExpression u = (Expression.UnaryExpression) expression;

            Types type = visitExpression(u.right);

            if (type.isError()) {
                return Types.ERROR;
            }

            if (type == Types.NUMBER || type == Types.BOOLEAN) {
                return type;
            } else {
                errors.add(String.format("Invalid operand type for unary operator '%s': %s", u.operator, type));

                return Types.ERROR;
            }
        } else {
            errors.add(String.format("Unsupported expression type: %s", expression.getClass().getSimpleName()));
        }

        return Types.ERROR;
    }

    private Types getTypeFromExpressionInstance(Expression expression) {
        if (expression instanceof Expression.NumberExpression) {
            return Types.NUMBER;
        } else if (expression instanceof Expression.StringExpression) {
            return Types.STRING;
        } else if (expression instanceof Expression.BooleanExpression) {
            return Types.BOOLEAN;
        }

        return Types.ERROR;
    }
}
