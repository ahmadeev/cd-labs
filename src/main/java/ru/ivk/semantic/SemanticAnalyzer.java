package ru.ivk.semantic;

import lombok.Getter;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.Statement;

import java.util.ArrayList;
import java.util.List;

public class SemanticAnalyzer {
    private SemanticEnvironment environment = new SemanticEnvironment(null);
    @Getter
    private final List<String> errors = new ArrayList<>();

    public void Analyze(List<Statement> statements) {
        for (Statement statement : statements) {
            VisitStatement(statement);
        }
    }

    public void VisitStatement(Statement statement) {
        switch (statement) {
            case (statement instanceof Statement.VarStatement):
                Statement.VarStatement varStatement = (Statement.VarStatement) statement;

                if (varStatement.initializer != null)
                {
                    VisitExpression(varStatement.initializer);
                }

                if (!environment.defineVariable(varStatement.name))
                {
                    errors.add(String.format("Variable '%s' is already defined.", varStatement.name));
                }

                break;
            case (statement instanceof Statement.PrintStatement):
                Statement.PrintStatement printStatement = (Statement.PrintStatement) statement;

                VisitExpression(printStatement.expression);
                break;
            case (statement instanceof Statement.ExpressionStatement):
                Statement.ExpressionStatement expressionStatement = (Statement.ExpressionStatement) statement;

                VisitExpression(expressionStatement.expression);
                break;
            case (statement instanceof Statement.BlockStatement):
                Statement.BlockStatement blockStatement = (Statement.BlockStatement) statement;

                SemanticEnvironment previousEnvironment = environment;
                environment = new SemanticEnvironment(previousEnvironment);

                for (Statement innerStatement : blockStatement.statements){
                    VisitStatement(innerStatement);
                }

            environment = previousEnvironment;

            break;
            case (statement instanceof Statement.IfStatement):
                Statement.IfStatement ifStatement = (Statement.IfStatement) statement;

                VisitExpression(ifStatement.condition);
                VisitStatement(ifStatement.thenBranch);
                if (ifStatement.elseBranch != null)
                {
                    VisitStatement(ifStatement.elseBranch);
                }
                break;

            case (statement instanceof Statement.WhileStatement):
                Statement.WhileStatement whileStatement = (Statement.WhileStatement) statement;

                VisitExpression(whileStatement.condition);
                VisitStatement(whileStatement.body);
                break;

            default:
                errors.add(String.format("Unsupported statement type: %s", statement.getClass().getSimpleName()));
                break;
        }
    }


    public void VisitExpression(Expression expression)
    {
        switch (expression)
        {
            case (expression instanceof Expression.NumberExpression):
            case (expression instanceof Expression.StringExpression):
                break;

            case (expression instanceof Expression.VariableExpression):
                Expression.VariableExpression v = (Expression.VariableExpression) expression;

                if (!environment.isVariableDefined(v.name))
                {
                    errors.add(String.format("Variable '%s' is not defined.", v.name));
                }
                break;
            case (expression instanceof Expression.AssignExpression):
                Expression.AssignExpression a = (Expression.AssignExpression) expression;

                VisitExpression(a.value);
                if (!environment.isVariableDefined(a.name)) {
                    errors.add(String.format("Variable '%s' is not defined.", a.name));
                }
                break;
            case (expression instanceof Expression.BinaryExpression):
                Expression.BinaryExpression b = (Expression.BinaryExpression) expression;

                VisitExpression(b.left);
                VisitExpression(b.right);
                break;
            case (expression instanceof Expression.UnaryExpression):
                Expression.UnaryExpression u = (Expression.UnaryExpression) expression;

                VisitExpression(u.right);
                break;
            default:
                errors.add(String.format("Unsupported expression type: %s", expression.getClass().getSimpleName()));
                break;
        }
    }
}
