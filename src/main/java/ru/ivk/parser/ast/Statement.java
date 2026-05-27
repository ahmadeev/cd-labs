package ru.ivk.parser.ast;

import lombok.Getter;
import lombok.ToString;
import ru.ivk.semantic.DataType;
import ru.ivk.semantic.SemanticType;

import java.util.List;

/// <summary>
/// Базовый класс для всех ИНСТРУКЦИЙ (Statements).
///
/// Инструкция — это законченная команда, которая ВЫПОЛНЯЕТ ДЕЙСТВИЕ.
/// Инструкция НЕ возвращает никаких значений. Она управляет потоком выполнения,
/// создает переменные, пишет в консоль или вызывает функции.
/// В языках вроде C# инструкции обычно заканчиваются точкой с запятой ';' или оборачиваются в блок '{ }'.
///
/// Примеры инструкций:
/// - "var x = 5;" (Действие: выделить память и записать туда результат выражения "5")
/// - "print x + 2;" (Действие: вывести в консоль результат выражения "x + 2")
/// - "while (x < 10) { ... }" (Действие: повторять блок кода)
/// - "if (true) { ... }" (Действие: ветвление логики)
///
/// Инструкции часто СОДЕРЖАТ внутри себя выражения, но сами выражениями не являются.
/// </summary>
public class Statement {
    /// <summary>
    /// Инструкция-обертка над выражением.
    /// Позволяет использовать выражение там, где ожидается инструкция (например: "x = 5;" или "foo();")
    /// </summary>
    @Getter
    @ToString
    public static class ExpressionStatement extends Statement {
        public Expression expression;

        public ExpressionStatement(Expression expression) {
            this.expression = expression;
        }
    }

    /// <summary>
    /// Вывод в консоль: print x + 2;
    /// </summary>
    @Getter
    @ToString
    public static class PrintStatement extends Statement {
        public Expression expression;

        public PrintStatement(Expression expression) {
            this.expression = expression;
        }
    }

    /// <summary>
    /// Объявление новой переменной: var x = 5;
    /// </summary>
    @Getter
    @ToString
    public static class VarStatement extends Statement {
        public DataType type;
        public SemanticType semanticType;
        public String name;
        public Expression initializer; // Может быть null, если разрешено писать просто "var x;"

        public VarStatement(DataType type, String name, Expression initializer) {
            this(type == null ? null : SemanticType.fromDataType(type), name, initializer);
        }

        public VarStatement(SemanticType semanticType, String name, Expression initializer) {
            this.semanticType = semanticType;
            this.type = semanticType == null ? null : semanticType.getBaseType();
            this.name = name;
            this.initializer = initializer;
        }
    }

    /// <summary>
    /// Блок кода. Группирует несколько инструкций в одну (всё, что внутри { ... }).
    /// Жизненно необходимо для if и while.
    /// </summary>
    @Getter
    @ToString
    public static class BlockStatement extends Statement {
        public List<Statement> statements;
        
        public BlockStatement(List<Statement> statements) {
            this.statements = statements;
        }
    }

    /// <summary>
    /// Инструкция ветвления: if (условие) { ... } else { ... }
    /// </summary>
    @Getter
    @ToString
    public static class IfStatement extends Statement
    {
        public Expression condition;
        public Statement thenBranch; // То, что выполняется, если true
        public Statement elseBranch; // Может быть null, если блока else нет

        public IfStatement(Expression condition, Statement thenBranch) {
            this.condition = condition;
            this.thenBranch = thenBranch;
            this.elseBranch = null;
        }

        public IfStatement(Expression condition, Statement thenBranch, Statement elseBranch) {
            this.condition = condition;
            this.thenBranch = thenBranch;
            this.elseBranch = elseBranch;
        }
    }

    /// <summary>
    /// Цикл: while (условие) { ... }
    /// </summary>
    @Getter
    @ToString
    public static class WhileStatement extends Statement {
        public Expression condition;
        public Statement body;

        public WhileStatement(Expression condition, Statement body) {
            this.condition = condition;
            this.body = body;
        }
    }
}
