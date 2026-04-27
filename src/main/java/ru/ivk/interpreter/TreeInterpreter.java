package ru.ivk.interpreter;

import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.Expression.AssignExpression;
import ru.ivk.parser.ast.Expression.BinaryExpression;
import ru.ivk.parser.ast.Expression.NumberExpression;
import ru.ivk.parser.ast.Expression.StringExpression;
import ru.ivk.parser.ast.Expression.UnaryExpression;
import ru.ivk.parser.ast.Expression.VariableExpression;
import ru.ivk.parser.ast.Statement;
import ru.ivk.parser.ast.Statement.BlockStatement;
import ru.ivk.parser.ast.Statement.ExpressionStatement;
import ru.ivk.parser.ast.Statement.IfStatement;
import ru.ivk.parser.ast.Statement.PrintStatement;
import ru.ivk.parser.ast.Statement.VarStatement;
import ru.ivk.parser.ast.Statement.WhileStatement;

public class TreeInterpreter {
    private RuntimeEnvironment _environment = new RuntimeEnvironment();

    public void Interpret(Iterable<Statement> statements) {
        try {
            for (Statement statement : statements) {
                Execute(statement);
            }
        } catch (RuntimeException ex) {
            System.out.print("\u001B[31m");
            System.out.println("[CRITICAL RUNTIME ERROR]: " + ex.getMessage());
            System.out.print("\u001B[0m");
        }
    }

    private void Execute(Statement stmt) {
        if (stmt instanceof PrintStatement) {
            PrintStatement p = (PrintStatement) stmt;
            Object value = Evaluate(p.expression);
            System.out.println(value);
        } else if (stmt instanceof VarStatement) {
            VarStatement v = (VarStatement) stmt;
            Object initValue = null;
            if (v.initializer != null) {
                initValue = Evaluate(v.initializer);
            }
            _environment.Define(v.name, initValue);
        } else if (stmt instanceof ExpressionStatement) {
            ExpressionStatement e = (ExpressionStatement) stmt;
            Evaluate(e.expression);
        } else if (stmt instanceof BlockStatement) {
            BlockStatement b = (BlockStatement) stmt;
            RuntimeEnvironment previousEnv = _environment;
            _environment = new RuntimeEnvironment(previousEnv);
            try {
                for (Statement innerStmt : b.statements) {
                    Execute(innerStmt);
                }
            } finally {
                _environment = previousEnv;
            }
        } else if (stmt instanceof IfStatement) {
            IfStatement i = (IfStatement) stmt;
            if (IsTruthy(Evaluate(i.condition))) {
                Execute(i.thenBranch);
            } else if (i.elseBranch != null) {
                Execute(i.elseBranch);
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement w = (WhileStatement) stmt;
            while (IsTruthy(Evaluate(w.condition))) {
                Execute(w.body);
            }
        } else {
            throw new RuntimeException("Неизвестная инструкция: " + stmt.getClass().getSimpleName());
        }
    }

    private Object Evaluate(Expression expr) {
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
            return _environment.Get(v.name);
        }
        if (expr instanceof AssignExpression) {
            AssignExpression a = (AssignExpression) expr;
            Object val = Evaluate(a.value);
            _environment.Assign(a.name, val);
            return val;
        }
        if (expr instanceof BinaryExpression) {
            BinaryExpression b = (BinaryExpression) expr;
            // Ленивые вычисления для && и ||
            if (b.operator == TokenType.OR) {
                Object leftOr = Evaluate(b.left);

                if (IsTruthy(leftOr))
                    return true; // Если слева true, правое даже не вычисляем!

                return IsTruthy(Evaluate(b.right));
            }
            if (b.operator == TokenType.AND) {
                Object leftAnd = Evaluate(b.left);

                if (!IsTruthy(leftAnd))
                    return false; // Если слева false, правое не вычисляем!

                return IsTruthy(Evaluate(b.right));
            }

            // Для остального вычисляем обе части
            Object left = Evaluate(b.left);
            Object right = Evaluate(b.right);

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
                        return ToRuntimeString(left) + ToRuntimeString(right);

                    break;

                // Сравнения
                case GT: return (Double) left > (Double) right;
                case GTEQ: return (Double) left >= (Double) right;
                case LT: return (Double) left < (Double) right;
                case LTEQ: return (Double) left <= (Double) right;

                // Равенство
                case EQEQ: return IsEqual(left, right);
                case NEQ: return !IsEqual(left, right);
            }
            throw new RuntimeException("Неизвестный бинарный оператор.");
        }
        if (expr instanceof UnaryExpression) {
            UnaryExpression u = (UnaryExpression) expr;
            Object rightVal = Evaluate(u.right);
            if (u.operator == TokenType.MINUS) return -(Double) rightVal;
            if (u.operator == TokenType.EXCL) return !IsTruthy(rightVal);
            return rightVal;
        }

        throw new RuntimeException("Неизвестное выражение: " + expr.getClass().getSimpleName());
    }

    // Вспомогательный метод: проверка на Истину
    private boolean IsTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        return true; // В нашем языке всё, что не null и не false - это true
    }

    // Вспомогательный метод: проверка на равенство
    private boolean IsEqual(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null) return false;
        return a.equals(b);
    }

    private String ToRuntimeString(Object value) {
        return value == null ? "" : value.toString();
    }
}