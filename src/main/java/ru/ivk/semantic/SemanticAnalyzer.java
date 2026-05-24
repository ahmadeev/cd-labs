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

            SemanticType conditionType = visitExpression(ifStatement.condition);
            validateConditionType(conditionType, statement);
            visitStatement(ifStatement.thenBranch);

            if (ifStatement.elseBranch != null) {
                visitStatement(ifStatement.elseBranch);
            }
        } else if (statement instanceof Statement.WhileStatement) {
            Statement.WhileStatement whileStatement = (Statement.WhileStatement) statement;

            SemanticType conditionType = visitExpression(whileStatement.condition);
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

    private SemanticType analyzeFunctionCallExpression(CallExpression expr)
    {
        var symbol = environment.getVariable(expr.calleeName);

        if (symbol == null || !SemanticType.orError(symbol.semanticType).is(DataType.FUNCTION))
        {
            errors.add(String.format(
                    "[%d:%d] Вызов неопределенной функции '%s'.",
                    expr.line,
                    expr.col,
                    expr.calleeName
            ));
            return SemanticType.UNKNOWN;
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
        return SemanticType.UNKNOWN;
    }


    public SemanticType visitExpression(Expression expression) {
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

                return SemanticType.ERROR;
            } else {
                environment.useVariable(v.name);

                return SemanticType.orError(environment.getVariableSemanticType(v.name));
            }
        } else if (expression instanceof Expression.AssignExpression) {
            Expression.AssignExpression a = (Expression.AssignExpression) expression;

            SemanticType valueType = visitExpression(a.value);

            if (!environment.isVariableDefined(a.name)) {
                errors.add(String.format("Variable '%s' is not defined.", a.name));

                return SemanticType.ERROR;
            } else {
                environment.initializeVariable(a.name);
                environment.useVariable(a.name);

                SemanticType variableType = SemanticType.orError(environment.getVariableSemanticType(a.name));

                if (!variableType.isError()
                        && !valueType.isError()
                        && !variableType.isUnknown()
                        && !valueType.isUnknown()
                        && !variableType.equals(valueType)) {
                    errors.add(String.format("Type mismatch in assignment: %s = %s.%n", variableType, valueType));
                }

                return variableType;
            }
        } else if (expression instanceof Expression.ArrayExpression) {
            return analyzeArrayExpression((Expression.ArrayExpression) expression, null);
        } else if (expression instanceof Expression.IndexExpression) {
            return analyzeIndexExpression((Expression.IndexExpression) expression);
        } else if (expression instanceof Expression.IndexAssignExpression) {
            return analyzeIndexAssignExpression((Expression.IndexAssignExpression) expression);
        } else if (expression instanceof Expression.BinaryExpression) {
            Expression.BinaryExpression b = (Expression.BinaryExpression) expression;

            SemanticType leftType = visitExpression(b.left);
            SemanticType rightType = visitExpression(b.right);

            return resolveBinaryExpressionType(b.operator, leftType, rightType);
        } else if (expression instanceof Expression.UnaryExpression) {
            Expression.UnaryExpression u = (Expression.UnaryExpression) expression;

            SemanticType type = visitExpression(u.right);

            return resolveUnaryExpressionType(u.operator, type);
        } else if (expression instanceof CallExpression) {
            CallExpression c = (CallExpression) expression;

            return analyzeFunctionCallExpression(c);
        } else {
            errors.add(String.format("Unsupported expression type: %s", expression.getClass().getSimpleName()));
        }

        return SemanticType.ERROR;
    }

    private SemanticType analyzeIndexExpression(Expression.IndexExpression expression) {
        SemanticType targetType = visitExpression(expression.target);
        SemanticType indexType = visitExpression(expression.index);

        validateArrayIndexType(indexType);

        if (targetType.isError()) {
            return SemanticType.ERROR;
        }

        if (targetType.isUnknown()) {
            return SemanticType.UNKNOWN;
        }

        if (!targetType.isArray()) {
            errors.add(String.format("Only arrays can be indexed, got %s.", targetType));

            return SemanticType.ERROR;
        }

        return targetType.getElementType();
    }

    private SemanticType analyzeIndexAssignExpression(Expression.IndexAssignExpression expression) {
        SemanticType targetType = visitExpression(expression.target);
        SemanticType indexType = visitExpression(expression.index);
        SemanticType valueType = visitExpression(expression.value);

        validateArrayIndexType(indexType);

        if (targetType.isError() || valueType.isError()) {
            return SemanticType.ERROR;
        }

        if (targetType.isUnknown() || valueType.isUnknown()) {
            return SemanticType.UNKNOWN;
        }

        if (!targetType.isArray()) {
            errors.add(String.format("Only arrays can be indexed, got %s.", targetType));

            return SemanticType.ERROR;
        }

        SemanticType elementType = targetType.getElementType();

        if (!elementType.isUnknown() && !elementType.equals(valueType)) {
            errors.add(String.format("Type mismatch in array assignment: %s = %s.%n", elementType, valueType));

            return SemanticType.ERROR;
        }

        return elementType;
    }

    private SemanticType getTypeFromExpressionInstance(Expression expression) {
        if (expression instanceof Expression.NumberExpression) {
            return SemanticType.NUMBER;
        } else if (expression instanceof Expression.StringExpression) {
            return SemanticType.STRING;
        } else if (expression instanceof Expression.BooleanExpression) {
            return SemanticType.BOOLEAN;
        }

        return SemanticType.ERROR;
    }

    private void visitVarStatement(Statement.VarStatement varStatement) {
        SemanticType declaredType = varStatement.semanticType;
        SemanticType initializerType = varStatement.initializer == null
                ? SemanticType.ERROR
                : visitInitializerExpression(varStatement.initializer, declaredType);
        SemanticType variableType = resolveDeclaredVariableType(varStatement, initializerType);

        if (!environment.defineVariable(varStatement.name, variableType)) {
            errors.add(String.format("Variable '%s' is already defined.", varStatement.name));
            return;
        }

        if (varStatement.initializer != null) {
            environment.initializeVariable(varStatement.name);
        }
    }

    private SemanticType visitInitializerExpression(Expression initializer, SemanticType declaredType) {
        if (initializer instanceof Expression.ArrayExpression) {
            return analyzeArrayExpression((Expression.ArrayExpression) initializer, declaredType);
        }

        return visitExpression(initializer);
    }

    private SemanticType analyzeArrayExpression(Expression.ArrayExpression expression, SemanticType expectedType) {
        if (expression.elements.isEmpty()) {
            if (expectedType != null && expectedType.isArray()) {
                return expectedType;
            }

            errors.add("Cannot infer type of empty array.");

            return SemanticType.ERROR;
        }

        SemanticType elementType = null;

        for (Expression element : expression.elements) {
            SemanticType currentType = visitExpression(element);

            if (currentType.isError()) {
                return SemanticType.ERROR;
            }

            if (elementType == null) {
                elementType = currentType;
                continue;
            }

            if (!elementType.isUnknown()
                    && !currentType.isUnknown()
                    && !elementType.equals(currentType)) {
                errors.add(String.format(
                        "Array elements must have the same type: %s and %s.",
                        elementType,
                        currentType
                ));

                return SemanticType.ERROR;
            }

            if (elementType.isUnknown()) {
                elementType = currentType;
            }
        }

        SemanticType arrayType = SemanticType.arrayOf(elementType);

        if (expectedType != null
                && expectedType.isArray()
                && !arrayType.isUnknown()
                && !arrayType.equals(expectedType)) {
            errors.add(String.format("Type mismatch in assignment: %s = %s.%n", expectedType, arrayType));

            return SemanticType.ERROR;
        }

        return arrayType;
    }

    private SemanticType resolveDeclaredVariableType(Statement.VarStatement varStatement, SemanticType initializerType) {
        if (varStatement.semanticType == null) {
            return initializerType;
        }

        SemanticType declaredType = SemanticType.orError(varStatement.semanticType);

        if (!initializerType.isError()
                && !initializerType.isUnknown()
                && !declaredType.isUnknown()
                && !initializerType.equals(declaredType)) {
            errors.add(String.format("Type mismatch in assignment: %s = %s.%n", declaredType, initializerType));
        }

        return declaredType;
    }

    private SemanticType resolveBinaryExpressionType(TokenType operator, SemanticType leftType, SemanticType rightType) {
        if (leftType.isError() || rightType.isError()) {
            return SemanticType.ERROR;
        }

        if (leftType.isUnknown() || rightType.isUnknown()) {
            return SemanticType.UNKNOWN;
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
                return SemanticType.ERROR;
        }
    }

    private SemanticType resolveUnaryExpressionType(TokenType operator, SemanticType operandType) {
        if (operandType.isError()) {
            return SemanticType.ERROR;
        }

        if (operandType.isUnknown()) {
            return SemanticType.UNKNOWN;
        }

        switch (operator) {
            case MINUS:
                if (operandType.is(DataType.NUMBER)) {
                    return SemanticType.NUMBER;
                }
                break;
            case EXCL:
                if (operandType.is(DataType.BOOLEAN)) {
                    return SemanticType.BOOLEAN;
                }
                break;
            default:
                errors.add(String.format("Unsupported unary operator '%s'.", operator));
                return SemanticType.ERROR;
        }

        errors.add(String.format(
                "Invalid operand type for unary operator '%s': %s.",
                operator,
                operandType
        ));

        return SemanticType.ERROR;
    }

    private SemanticType resolvePlusType(SemanticType leftType, SemanticType rightType) {
        if (leftType.is(DataType.NUMBER) && rightType.is(DataType.NUMBER)) {
            return SemanticType.NUMBER;
        }

        if (leftType.is(DataType.STRING) || rightType.is(DataType.STRING)) {
            return SemanticType.STRING;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '+': %s, %s.",
                leftType,
                rightType
        ));

        return SemanticType.ERROR;
    }

    private SemanticType resolveNumericBinaryType(TokenType operator, SemanticType leftType, SemanticType rightType) {
        if (leftType.is(DataType.NUMBER) && rightType.is(DataType.NUMBER)) {
            return SemanticType.NUMBER;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return SemanticType.ERROR;
    }

    private SemanticType resolveComparisonType(TokenType operator, SemanticType leftType, SemanticType rightType) {
        if (leftType.is(DataType.NUMBER) && rightType.is(DataType.NUMBER)) {
            return SemanticType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return SemanticType.ERROR;
    }

    private SemanticType resolveEqualityType(TokenType operator, SemanticType leftType, SemanticType rightType) {
        if (leftType.equals(rightType)) {
            return SemanticType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return SemanticType.ERROR;
    }

    private SemanticType resolveLogicalType(TokenType operator, SemanticType leftType, SemanticType rightType) {
        if (leftType.is(DataType.BOOLEAN) && rightType.is(DataType.BOOLEAN)) {
            return SemanticType.BOOLEAN;
        }

        errors.add(String.format(
                "Invalid operand types for binary operator '%s': %s, %s.",
                operator,
                leftType,
                rightType
        ));

        return SemanticType.ERROR;
    }

    private void validateConditionType(SemanticType conditionType, Statement statement) {
        if (conditionType.isError() || conditionType.isUnknown()) {
            return;
        }

        if (!conditionType.is(DataType.BOOLEAN)) {
            errors.add(String.format(
                    "Condition in '%s' statement must have type BOOLEAN, got %s.",
                    getStatementName(statement),
                    conditionType
            ));
        }
    }

    private void validateArrayIndexType(SemanticType indexType) {
        if (indexType.isError() || indexType.isUnknown()) {
            return;
        }

        if (!indexType.is(DataType.NUMBER)) {
            errors.add(String.format("Array index must have type NUMBER, got %s.", indexType));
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
