package ru.ivk.interpreter;

import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.*;
import ru.ivk.parser.ast.Expression.*;
import ru.ivk.parser.ast.Statement.*;

import java.util.ArrayList;
import java.util.List;

public class TreeInterpreter {
    private static class ReturnException extends RuntimeException {
        private final Object value;

        public ReturnException(Object value) {
            this.value = value;
        }
    }

    private RuntimeEnvironment environment = new RuntimeEnvironment();

    public void interpret(Iterable<Statement> statements) {
        try {
            for (Statement statement : statements) {
                execute(statement);
            }
        } catch (RuntimeException ex) {
            System.out.print("\u001B[31m");
            System.out.println("[CRITICAL RUNTIME ERROR]: " + ex.getMessage());
            System.out.print("\u001B[0m");
        }
    }

    private void execute(Statement stmt) {
        if (stmt instanceof PrintStatement) {
            PrintStatement p = (PrintStatement) stmt;
            Object value = evaluate(p.expression);
            System.out.println(value);
        } else if (stmt instanceof VarStatement) {
            VarStatement v = (VarStatement) stmt;
            Object initValue = null;
            if (v.initializer != null) {
                initValue = evaluate(v.initializer);
            }
            environment.define(v.name, initValue);
        } else if (stmt instanceof ExpressionStatement) {
            ExpressionStatement e = (ExpressionStatement) stmt;
            evaluate(e.expression);
        } else if (stmt instanceof BlockStatement) {
            BlockStatement b = (BlockStatement) stmt;
            RuntimeEnvironment previousEnv = environment;
            environment = new RuntimeEnvironment(previousEnv);
            try {
                for (Statement innerStmt : b.statements) {
                    execute(innerStmt);
                }
            } finally {
                environment = previousEnv;
            }
        } else if (stmt instanceof IfStatement) {
            IfStatement i = (IfStatement) stmt;
            if (isTruthy(evaluate(i.condition))) {
                execute(i.thenBranch);
            } else if (i.elseBranch != null) {
                execute(i.elseBranch);
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement w = (WhileStatement) stmt;
            while (isTruthy(evaluate(w.condition))) {
                execute(w.body);
            }
        } else if (stmt instanceof FunctionStatement) {
            FunctionStatement f = (FunctionStatement) stmt;
            environment.defineFunction(f.name, f);
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement r = (ReturnStatement) stmt;
            Object returnValue = null;
            if (r.value != null) {
                returnValue = evaluate(r.value);
            }
            throw new ReturnException(returnValue);
        } else {
            throw new RuntimeException("Неизвестная инструкция: " + stmt.getClass().getSimpleName());
        }
    }

    private Object evaluate(Expression expr) {
        if (expr instanceof NumberExpression) {
            NumberExpression n = (NumberExpression) expr;
            return n.value;
        }
        if (expr instanceof StringExpression) {
            StringExpression s = (StringExpression) expr;
            return s.value;
        }
        if (expr instanceof VariableExpression) {
            VariableExpression v = (VariableExpression) expr;
            return environment.get(v.name);
        }
        if (expr instanceof AssignExpression) {
            AssignExpression a = (AssignExpression) expr;
            Object val = evaluate(a.value);
            environment.assign(a.name, val);
            return val;
        }
        if (expr instanceof ArrayExpression) {
            ArrayExpression array = (ArrayExpression) expr;
            List<Object> values = new ArrayList<>();

            for (Expression element : array.elements) {
                values.add(evaluate(element));
            }

            return values;
        }
        if (expr instanceof IndexExpression) {
            IndexExpression indexExpression = (IndexExpression) expr;
            Object target = evaluate(indexExpression.target);
            Object indexValue = evaluate(indexExpression.index);

            if (!(target instanceof List)) {
                throw new RuntimeException("Индексировать можно только массив.");
            }

            List<?> array = (List<?>) target;
            int index = resolveArrayIndex(indexValue, array.size());

            return array.get(index);
        }
        if (expr instanceof IndexAssignExpression) {
            IndexAssignExpression indexAssignExpression = (IndexAssignExpression) expr;
            Object target = evaluate(indexAssignExpression.target);
            Object indexValue = evaluate(indexAssignExpression.index);
            Object value = evaluate(indexAssignExpression.value);

            if (!(target instanceof List)) {
                throw new RuntimeException("Индексировать можно только массив.");
            }

            List<Object> array = (List<Object>) target;
            int index = resolveArrayIndex(indexValue, array.size());
            array.set(index, value);

            return value;
        }
        if (expr instanceof BinaryExpression) {
            BinaryExpression b = (BinaryExpression) expr;
            // Ленивые вычисления для && и ||
            if (b.operator == TokenType.OR) {
                Object leftOr = evaluate(b.left);

                if (isTruthy(leftOr))
                    return true; // Если слева true, правое даже не вычисляем!

                return isTruthy(evaluate(b.right));
            }
            if (b.operator == TokenType.AND) {
                Object leftAnd = evaluate(b.left);

                if (!isTruthy(leftAnd))
                    return false; // Если слева false, правое не вычисляем!

                return isTruthy(evaluate(b.right));
            }

            // Для остального вычисляем обе части
            Object left = evaluate(b.left);
            Object right = evaluate(b.right);

            switch (b.operator) {
                // Математика (мы точно знаем, что тут double, т.к. SemanticAnalyzer проверил)
                case MINUS:
                    return (Double) left - (Double) right;

                case SLASH:

                    if ((Double) right == 0)
                        throw new RuntimeException("Деление на ноль!");

                    return (Double) left / (Double) right;
                case STAR: return (Double) left * (Double) right;

                case PLUS:

                    if (left instanceof Double && right instanceof Double)
                        return (Double) left + (Double) right;

                    if (left instanceof String || right instanceof String)
                        return toRuntimeString(left) + toRuntimeString(right);

                    break;

                // Сравнения
                case GT: return (Double) left > (Double) right;
                case GTEQ: return (Double) left >= (Double) right;
                case LT: return (Double) left < (Double) right;
                case LTEQ: return (Double) left <= (Double) right;

                // Равенство
                case EQEQ: return isEqual(left, right);
                case NEQ: return !isEqual(left, right);
            }
            throw new RuntimeException("Неизвестный бинарный оператор.");
        }
        if (expr instanceof UnaryExpression) {
            UnaryExpression u = (UnaryExpression) expr;
            Object rightVal = evaluate(u.right);
            if (u.operator == TokenType.MINUS) return -(Double) rightVal;
            if (u.operator == TokenType.EXCL) return !isTruthy(rightVal);
            return rightVal;
        }

        if (expr instanceof CallExpression) {
            CallExpression call = (CallExpression) expr;
            FunctionStatement functionDecl = environment.getFunction(call.calleeName);
            List<Object> args = new ArrayList<>();
            for (Expression argExpr : call.arguments) {
                args.add(evaluate(argExpr));
            }

            RuntimeEnvironment callEnv = new RuntimeEnvironment(environment);
            for (int i = 0; i < functionDecl.parameters.size(); i++) {
                String paramName = functionDecl.parameters.get(i);
                Object argValue = i < args.size() ? args.get(i) : null;
                callEnv.define(paramName, argValue);
            }

            RuntimeEnvironment previousEnv = environment;
            environment = callEnv;
            try {
                for (Statement stmt : functionDecl.body.statements) {
                    execute(stmt);
                }
            } catch (ReturnException ret) {
                return ret.value;
            } finally {
                environment = previousEnv;
            }

            return null;
        }
        throw new RuntimeException("Неизвестное выражение: " + expr.getClass().getSimpleName());
    }

    // Вспомогательный метод: проверка на Истину
    private boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        return true; // В нашем языке всё, что не null и не false - это true
    }

    // Вспомогательный метод: проверка на равенство
    private boolean isEqual(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null) return false;
        return a.equals(b);
    }

    private String toRuntimeString(Object value) {
        return value == null ? "" : value.toString();
    }

    private int resolveArrayIndex(Object indexValue, int arraySize) {
        if (!(indexValue instanceof Double)) {
            throw new RuntimeException("Индекс массива должен быть числом.");
        }

        double number = (Double) indexValue;

        if (number % 1 != 0) {
            throw new RuntimeException("Индекс массива должен быть целым числом.");
        }

        int index = (int) number;

        if (index < 0 || index >= arraySize) {
            throw new RuntimeException("Индекс массива выходит за границы.");
        }

        return index;
    }
}
