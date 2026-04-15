package ru.ivk.semantic;

import lombok.Getter;
import ru.ivk.lexer.TokenType;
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
            visitVarStatement(varStatement);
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

            Types conditionType = visitExpression(ifStatement.condition);
            validateConditionType(conditionType, statement);
            visitStatement(ifStatement.thenBranch);

            if (ifStatement.elseBranch != null) {
                visitStatement(ifStatement.elseBranch);
            }
        } else if (statement instanceof Statement.WhileStatement) {
            Statement.WhileStatement whileStatement = (Statement.WhileStatement) statement;

            Types conditionType = visitExpression(whileStatement.condition);
            validateConditionType(conditionType, statement);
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

            return resolveBinaryExpressionType(b.operator, leftType, rightType);
        } else if (expression instanceof Expression.UnaryExpression) {
            Expression.UnaryExpression u = (Expression.UnaryExpression) expression;

            Types type = visitExpression(u.right);

            return resolveUnaryExpressionType(u.operator, type);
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

    private void visitVarStatement(Statement.VarStatement varStatement) {
        Types initializerType = varStatement.initializer == null
                ? Types.ERROR
                : visitExpression(varStatement.initializer);
        Types variableType = resolveDeclaredVariableType(varStatement, initializerType);

        if (!environment.defineVariable(varStatement.name, variableType)) {
            errors.add(String.format("Variable '%s' is already defined.", varStatement.name));
            return;
        }

        if (varStatement.initializer != null) {
            environment.initializeVariable(varStatement.name);
        }
    }

    private Types resolveDeclaredVariableType(Statement.VarStatement varStatement, Types initializerType) {
        if (varStatement.type == null) {
            return initializerType;
        }

        Types declaredType = Types.orError(varStatement.type);

        if (!initializerType.isError() && initializerType != declaredType) {
            errors.add(String.format("Type mismatch in assignment: %s = %s.%n", declaredType, initializerType));
        }

        return declaredType;
    }

    private Types resolveBinaryExpressionType(TokenType operator, Types leftType, Types rightType) {
        if (leftType.isError() || rightType.isError()) {
            return Types.ERROR;
        }

        switch (operator) {
            case PLUS:
                return resolvePlusType(leftType, rightType);
            case MINUS:
            case STAR:
            case SLASH:
                return resolveNumericBinaryType(operator, leftType, rightType);
            case LT:
            case LTEQ:
            case GT:
            case GTEQ:
                return resolveComparisonType(operator, leftType, rightType);
            case EQEQ:
            case NEQ:
                return resolveEqualityType(operator, leftType, rightType);
            case AND:
            case OR:
                return resolveLogicalType(operator, leftType, rightType);
            default:
                errors.add(String.format("Unsupported binary operator '%s'.", operator));
                return Types.ERROR;
        }
    }

    private Types resolveUnaryExpressionType(TokenType operator, Types operandType) {
        if (operandType.isError()) {
            return Types.ERROR;
        }

        switch (operator) {
            case MINUS:
                if (operandType == Types.NUMBER) {
                    return Types.NUMBER;
                }
                break;
            case EXCL:
                if (operandType == Types.BOOLEAN) {
                    return Types.BOOLEAN;
                }
                break;
            default:
                errors.add(String.format("Unsupported unary operator '%s'.", operator));
                return Types.ERROR;
        }

        errors.add(String.format(
                "Invalid operand type for unary operator '%s': %s.",
                operator,
                operandType
        ));

        return Types.ERROR;
    }

    private Types resolvePlusType(Types leftType, Types rightType) {
        if (leftType == Types.NUMBER && rightType == Types.NUMBER) {
            return Types.NUMBER;
        }

        if (leftType == Types.STRING || rightType == Types.STRING) {
            return Types.STRING;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '+': %s, %s.",
                leftType,
                rightType
        ));

        return Types.ERROR;
    }

    private Types resolveNumericBinaryType(TokenType operator, Types leftType, Types rightType) {
        if (leftType == Types.NUMBER && rightType == Types.NUMBER) {
            return Types.NUMBER;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return Types.ERROR;
    }

    private Types resolveComparisonType(TokenType operator, Types leftType, Types rightType) {
        if (leftType == Types.NUMBER && rightType == Types.NUMBER) {
            return Types.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return Types.ERROR;
    }

    private Types resolveEqualityType(TokenType operator, Types leftType, Types rightType) {
        if (leftType == rightType) {
            return Types.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return Types.ERROR;
    }

    private Types resolveLogicalType(TokenType operator, Types leftType, Types rightType) {
        if (leftType == Types.BOOLEAN && rightType == Types.BOOLEAN) {
            return Types.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return Types.ERROR;
    }

    private void validateConditionType(Types conditionType, Statement statement) {
        if (conditionType.isError()) {
            return;
        }

        if (conditionType != Types.BOOLEAN) {
            errors.add(String.format(
                    "Condition in '%s' statement must have type BOOLEAN, got %s.",
                    getStatementName(statement),
                    conditionType
            ));
        }
    }

    private String getStatementName(Statement statement) {
        if (statement instanceof Statement.IfStatement) {
            return "if";
        }

        if (statement instanceof Statement.WhileStatement) {
            return "while";
        }

        return statement.getClass().getSimpleName();
    }
}
