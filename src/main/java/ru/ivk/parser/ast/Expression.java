package ru.ivk.parser.ast;

import lombok.Getter;
import lombok.ToString;
import ru.ivk.lexer.TokenType;

import java.util.List;

/// <summary>
/// Базовый класс для всех ВЫРАЖЕНИЙ (Expressions).
///
/// Выражение — это фрагмент кода, который ВСЕГДА вычисляется в какое-то ЗНАЧЕНИЕ.
/// Выражение само по себе ничего не делает (не меняет состояние программы), оно только производит результат.
/// Выражения могут вкладываться друг в друга бесконечно.
///
/// Примеры выражений:
/// - "42" (вычисляется в число 42)
/// - "x" (вычисляется в значение, лежащее в переменной x)
/// - "2 + 2" (вычисляется в 4)
/// - "x > 5 && y == 3" (вычисляется в true или false)
///
/// Ментальная проверка: если вы можете подставить это в правую часть присваивания (var a = ...;), то это Expression.
/// </summary>
public class Expression {
    // ==========================================
    // ВЫРАЖЕНИЯ (Expressions)
    // ==========================================

    /// <summary>
    /// Числовой литерал (например: 42, 3.14)
    /// </summary>
    @Getter
    @ToString
    public static class NumberExpression extends Expression {
        public double value;
        public NumberExpression(double value) {
            this.value = value;
        }
    }

    /// <summary>
    /// Строковый литерал
    /// </summary>
    @Getter
    @ToString
    public static class StringExpression extends Expression {
        public String value;

        public StringExpression(String value) {
            this.value = value;
        }
    }

    /// <summary>
    /// Строковый литерал
    /// </summary>
    @Getter
    @ToString
    public static class BooleanExpression extends Expression {
        public boolean value;

        public BooleanExpression(boolean value) {
            this.value = value;
        }
    }

    /// <summary>
    /// Обращение к переменной по имени (например: x)
    /// </summary>
    @Getter
    @ToString
    public static class VariableExpression extends Expression {
        public String name;

        public VariableExpression(String name) {
            this.name = name;
        }
    }

    @Getter
    @ToString
    public static class ArrayExpression extends Expression {
        public List<Expression> elements;

        public ArrayExpression(List<Expression> elements) {
            this.elements = elements;
        }
    }

    @Getter
    @ToString
    public static class IndexExpression extends Expression {
        public Expression target;
        public Expression index;

        public IndexExpression(Expression target, Expression index) {
            this.target = target;
            this.index = index;
        }
    }

    @Getter
    @ToString
    public static class IndexAssignExpression extends Expression {
        public Expression target;
        public Expression index;
        public Expression value;

        public IndexAssignExpression(Expression target, Expression index, Expression value) {
            this.target = target;
            this.index = index;
            this.value = value;
        }
    }

    /// <summary>
    /// Бинарная операция (математика, логика, сравнение).
    /// Например: x + 5, y == 10, a && b
    /// </summary>
    @Getter
    @ToString
    public static class BinaryExpression extends Expression {
        public Expression left;
        public TokenType operator; // Храним тип оператора (PLUS, MINUS, EQEQ, AND и т.д.)
        public Expression right;

        public BinaryExpression(Expression left, TokenType operator, Expression right)
        {
            this.left = left;
            this.operator = operator;
            this.right = right;
        }
    }

    /// <summary>
    /// Унарная операция (оператор перед одним выражением).
    /// Например: -x, !isValid
    /// </summary>
    @Getter
    @ToString
    public static class UnaryExpression extends Expression {
        public TokenType operator; // MINUS или EXCL (!)
        public Expression right;

        public UnaryExpression(TokenType operator, Expression right) {
            this.operator = operator;
            this.right = right;
        }
    }

    /// <summary>
    /// Выражение присваивания (например: x = 10 + 5)
    /// Почему это Expression? Чтобы можно было делать так: a = b = 5;
    /// </summary>
    @Getter
    @ToString
    public static class AssignExpression extends Expression
    {
        public String name; // Имя переменной, в которую записываем
        public Expression value; // То, что записываем

        public AssignExpression(String name, Expression value) {
            this.name = name;
            this.value = value;
        }
    }
}
