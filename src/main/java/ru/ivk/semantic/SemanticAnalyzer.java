package ru.ivk.semantic;

import lombok.Getter;
import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.*;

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

            DataType conditionType = visitExpression(ifStatement.condition);
            validateConditionType(conditionType, statement);
            visitStatement(ifStatement.thenBranch);

            if (ifStatement.elseBranch != null) {
                visitStatement(ifStatement.elseBranch);
            }
        } else if (statement instanceof Statement.WhileStatement) {
            Statement.WhileStatement whileStatement = (Statement.WhileStatement) statement;

            DataType conditionType = visitExpression(whileStatement.condition);
            validateConditionType(conditionType, statement);
            visitStatement(whileStatement.body);
        } else if (statement instanceof FunctionStatement) {
            FunctionStatement funcStatement = (FunctionStatement) statement;

            analyzeFunctionStatement(funcStatement);
        } else if (statement instanceof ReturnStatement) {
            ReturnStatement returnStatement = (ReturnStatement) statement;

            visitExpression(returnStatement.value);
        } else {
            errors.add(String.format("Unsupported statement type: %s", statement.getClass().getSimpleName()));
        }
    }

    public void analyzeFunctionStatement(FunctionStatement stmt) {
        if (!environment.defineFunction(stmt.name, stmt.parameters.size()))
        {
            errors.add(String.format(
                    "[%d:%d] Функция '%s' уже объявлена в этой области видимости.",
                    stmt.line,
                    stmt.col,
                    stmt.name
            ));
            return;
        }

        var previousEnvironment = environment;
        environment = new SemanticEnvironment(previousEnvironment);

        // Регистрируем параметры функции как локальные переменные
        for (var param : stmt.parameters) {
            if (!environment.defineVariable(param, DataType.UNKNOWN)) {
                environment.initializeVariable(param);

                errors.add(String.format(
                        "[%d:%d] Параметр '%s' уже объявлен в функции '%s'.",
                        stmt.line,
                        stmt.col,
                        param,
                        stmt.name
                ));
            }
        }

        for (var innerStatement : stmt.body.statements) {
            visitStatement(innerStatement);
        }

        // Выходим из области видимости функции - проверяем, не забыли ли использовать параметры
        environment.scan();
        environment = previousEnvironment;
    }

    private DataType analyzeFunctionCallExpression(CallExpression expr)
    {
        var symbol = environment.getVariable(expr.calleeName);

        if (symbol == null || symbol.type != DataType.FUNCTION)
        {
            errors.add(String.format(
                    "[%d:%d] Вызов неопределенной функции '%s'.",
                    expr.line,
                    expr.col,
                    expr.calleeName
            ));
            return DataType.UNKNOWN;
        }

        symbol.isUsed = true; // Снимаем метку "неиспользуемая" для функции


        if (expr.arguments.size() != symbol.arity) {
            errors.add(String.format(
                    "[%d:%d] Неверное количество аргументов при вызове функции '%s'. Ожидалось: %d, получено: %d.",
                    expr.line,
                    expr.col,
                    expr.calleeName,
                    symbol.arity,
                    expr.arguments.size()
            ));
        }
        for (var arg : expr.arguments) {
            visitExpression(arg);
        }

        // Для простоты предположим, что все функции возвращают тип Unknown
        return DataType.UNKNOWN;
    }


    public DataType visitExpression(Expression expression) {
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

                return DataType.ERROR;
            } else {
                environment.useVariable(v.name);

                return DataType.orError(environment.getVariableType(v.name));
            }
        } else if (expression instanceof Expression.AssignExpression) {
            Expression.AssignExpression a = (Expression.AssignExpression) expression;

            DataType valueType = visitExpression(a.value);

            if (!environment.isVariableDefined(a.name)) {
                errors.add(String.format("Variable '%s' is not defined.", a.name));

                return DataType.ERROR;
            } else {
                environment.initializeVariable(a.name);
                environment.useVariable(a.name);

                DataType variableType = DataType.orError(environment.getVariableType(a.name));

                if (!variableType.isError()
                        && !valueType.isError()
                        && !variableType.isUnknown()
                        && !valueType.isUnknown()
                        && variableType != valueType) {
                    errors.add(String.format("Type mismatch in assignment: %s = %s.%n", variableType, valueType));
                }

                return variableType;
            }
        } else if (expression instanceof Expression.BinaryExpression) {
            Expression.BinaryExpression b = (Expression.BinaryExpression) expression;

            DataType leftType = visitExpression(b.left);
            DataType rightType = visitExpression(b.right);

            return resolveBinaryExpressionType(b.operator, leftType, rightType);
        } else if (expression instanceof Expression.UnaryExpression) {
            Expression.UnaryExpression u = (Expression.UnaryExpression) expression;

            DataType type = visitExpression(u.right);

            return resolveUnaryExpressionType(u.operator, type);
        } else if (expression instanceof CallExpression) {
            CallExpression c = (CallExpression) expression;

            return analyzeFunctionCallExpression(c);
        } else {
            errors.add(String.format("Unsupported expression type: %s", expression.getClass().getSimpleName()));
        }

        return DataType.ERROR;
    }

    private DataType getTypeFromExpressionInstance(Expression expression) {
        if (expression instanceof Expression.NumberExpression) {
            return DataType.NUMBER;
        } else if (expression instanceof Expression.StringExpression) {
            return DataType.STRING;
        } else if (expression instanceof Expression.BooleanExpression) {
            return DataType.BOOLEAN;
        }

        return DataType.ERROR;
    }

    private void visitVarStatement(Statement.VarStatement varStatement) {
        DataType initializerType = varStatement.initializer == null
                ? DataType.ERROR
                : visitExpression(varStatement.initializer);
        DataType variableType = resolveDeclaredVariableType(varStatement, initializerType);

        if (!environment.defineVariable(varStatement.name, variableType)) {
            errors.add(String.format("Variable '%s' is already defined.", varStatement.name));
            return;
        }

        if (varStatement.initializer != null) {
            environment.initializeVariable(varStatement.name);
        }
    }

    private DataType resolveDeclaredVariableType(Statement.VarStatement varStatement, DataType initializerType) {
        if (varStatement.type == null) {
            return initializerType;
        }

        DataType declaredType = DataType.orError(varStatement.type);

        if (!initializerType.isError()
                && !initializerType.isUnknown()
                && !declaredType.isUnknown()
                && initializerType != declaredType) {
            errors.add(String.format("Type mismatch in assignment: %s = %s.%n", declaredType, initializerType));
        }

        return declaredType;
    }

    private DataType resolveBinaryExpressionType(TokenType operator, DataType leftType, DataType rightType) {
        if (leftType.isError() || rightType.isError()) {
            return DataType.ERROR;
        }

        if (leftType.isUnknown() || rightType.isUnknown()) {
            return DataType.UNKNOWN;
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
                return DataType.ERROR;
        }
    }

    private DataType resolveUnaryExpressionType(TokenType operator, DataType operandType) {
        if (operandType.isError()) {
            return DataType.ERROR;
        }

        if (operandType.isUnknown()) {
            return DataType.UNKNOWN;
        }

        switch (operator) {
            case MINUS:
                if (operandType == DataType.NUMBER) {
                    return DataType.NUMBER;
                }
                break;
            case EXCL:
                if (operandType == DataType.BOOLEAN) {
                    return DataType.BOOLEAN;
                }
                break;
            default:
                errors.add(String.format("Unsupported unary operator '%s'.", operator));
                return DataType.ERROR;
        }

        errors.add(String.format(
                "Invalid operand type for unary operator '%s': %s.",
                operator,
                operandType
        ));

        return DataType.ERROR;
    }

    private DataType resolvePlusType(DataType leftType, DataType rightType) {
        if (leftType == DataType.NUMBER && rightType == DataType.NUMBER) {
            return DataType.NUMBER;
        }

        if (leftType == DataType.STRING || rightType == DataType.STRING) {
            return DataType.STRING;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '+': %s, %s.",
                leftType,
                rightType
        ));

        return DataType.ERROR;
    }

    private DataType resolveNumericBinaryType(TokenType operator, DataType leftType, DataType rightType) {
        if (leftType == DataType.NUMBER && rightType == DataType.NUMBER) {
            return DataType.NUMBER;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return DataType.ERROR;
    }

    private DataType resolveComparisonType(TokenType operator, DataType leftType, DataType rightType) {
        if (leftType == DataType.NUMBER && rightType == DataType.NUMBER) {
            return DataType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return DataType.ERROR;
    }

    private DataType resolveEqualityType(TokenType operator, DataType leftType, DataType rightType) {
        if (leftType == rightType) {
            return DataType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return DataType.ERROR;
    }

    private DataType resolveLogicalType(TokenType operator, DataType leftType, DataType rightType) {
        if (leftType == DataType.BOOLEAN && rightType == DataType.BOOLEAN) {
            return DataType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return DataType.ERROR;
    }

    private void validateConditionType(DataType conditionType, Statement statement) {
        if (conditionType.isError() || conditionType.isUnknown()) {
            return;
        }

        if (conditionType != DataType.BOOLEAN) {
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
