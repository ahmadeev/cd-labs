package ru.ivk.parser;

import lombok.Getter;
import ru.ivk.lexer.Token;
import ru.ivk.lexer.TokenType;
import ru.ivk.parser.ast.CallExpression;
import ru.ivk.parser.ast.Expression;
import ru.ivk.parser.ast.FunctionStatement;
import ru.ivk.parser.ast.ReturnStatement;
import ru.ivk.parser.ast.Statement;
import ru.ivk.semantic.DataType;
import ru.ivk.semantic.SemanticType;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private static class ParseException extends RuntimeException {
    }

    private final List<Token> tokens;
    private int position;
    @Getter
    private final List<String> errors = new ArrayList<>();

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        position = 0;
    }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();

        while (!isAtEnd()) {
            try {
                statements.add(parseDeclaration());
            } catch (ParseException ex) {
                synchronize();
            }
        }

        return statements;
    }

    private Statement parseDeclaration() {
        TokenType tokenType = peek().type;

        if (match(TokenType.FUNC)) {
            return parseFunction();
        }

        if (match(TokenType.VAR, TokenType.T_NUMBER, TokenType.T_BOOLEAN, TokenType.T_STRING)) {
            return parseVarDeclaration(tokenType);
        }

        return parseStatement();
    }

    private Statement parseFunction() {
        Token keyword = previous();
        Token name = consume(TokenType.ID, "Expected function name.");

        consume(TokenType.LPAREN, "Expected '(' after function name.");

        List<String> parameters = new ArrayList<>();

        if (!check(TokenType.RPAREN)) {
            do {
                Token parameter = consume(TokenType.ID, "Expected parameter name.");
                parameters.add(parameter.value);
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Expected ')' after function parameters.");
        consume(TokenType.LBRACE, "Expected '{' before function body.");

        Statement.BlockStatement body = new Statement.BlockStatement(parseBlock());

        return new FunctionStatement(name.value, parameters, body, keyword.line, keyword.column);
    }

    private Statement parseStatement() {
        if (match(TokenType.IF)) {
            return parseIfStatement();
        }

        if (match(TokenType.WHILE)) {
            return parseWhileStatement();
        }

        if (match(TokenType.PRINT)) {
            return parsePrintStatement();
        }

        if (match(TokenType.RETURN)) {
            return parseReturnStatement();
        }

        if (match(TokenType.LBRACE)) {
            return new Statement.BlockStatement(parseBlock());
        }

        return parseExpressionStatement();
    }

    private Statement parseVarDeclaration(TokenType variableType) {
        Token declarationToken = previous();
        SemanticType declaredType = variableType == TokenType.VAR
                ? null
                : getSemanticTypeFromTokenType(variableType);

        if (variableType != TokenType.VAR && match(TokenType.LBRACKET)) {
            consume(TokenType.RBRACKET, "Expected ']' after array type.");
            declaredType = SemanticType.arrayOf(declaredType);
        }

        Token name = consume(TokenType.ID, "Expected variable name.");
        Expression initializer = null;

        if (match(TokenType.EQ)) {
            initializer = parseExpression();
        } else if (variableType == TokenType.VAR) {
            error(declarationToken, "Variable declared with 'var' must have an initializer.");
            throw new ParseException();
        }

        consume(TokenType.SEMICOLON, "Expected ';' after variable declaration.");

        return new Statement.VarStatement(declaredType, name.value, initializer);
    }

    private Statement parseIfStatement() {
        consume(TokenType.LPAREN, "Expected '(' after 'if'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after 'if' condition.");

        Statement thenBranch = parseStatement();
        Statement elseBranch = null;

        if (match(TokenType.ELSE)) {
            elseBranch = parseStatement();
        }

        return new Statement.IfStatement(condition, thenBranch, elseBranch);
    }

    private Statement parseWhileStatement() {
        consume(TokenType.LPAREN, "Expected '(' after 'while'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after 'while' condition.");

        Statement body = parseStatement();

        return new Statement.WhileStatement(condition, body);
    }

    private Statement parsePrintStatement() {
        Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Expected ';' after value.");

        return new Statement.PrintStatement(value);
    }

    private Statement parseReturnStatement() {
        Token keyword = previous();
        Expression value = null;

        if (!check(TokenType.SEMICOLON)) {
            value = parseExpression();
        }

        consume(TokenType.SEMICOLON, "Expected ';' after return statement.");

        return new ReturnStatement(value, keyword.line, keyword.column);
    }

    private Statement parseExpressionStatement() {
        Expression expr = parseExpression();
        consume(TokenType.SEMICOLON, "Expected ';' after expression.");

        return new Statement.ExpressionStatement(expr);
    }

    private List<Statement> parseBlock() {
        List<Statement> statements = new ArrayList<>();

        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add(parseDeclaration());
        }

        consume(TokenType.RBRACE, "Expected '}' after block.");

        return statements;
    }

    private Expression parseExpression() {
        return parseAssignment();
    }

    // 1. Присваивание (самый низкий приоритет)
    private Expression parseAssignment() {
        // Сначала парсим левую часть так, как будто это обычное логическое выражение
        Expression expr = parseLogicalOr();

        if (match(TokenType.EQ)) {
            Token equals = previous();
            Expression value = parseAssignment();

            if (expr instanceof Expression.VariableExpression) {
                return new Expression.AssignExpression(((Expression.VariableExpression) expr).name, value);
            }

            if (expr instanceof Expression.IndexExpression) {
                Expression.IndexExpression indexExpression = (Expression.IndexExpression) expr;

                return new Expression.IndexAssignExpression(
                        indexExpression.target,
                        indexExpression.index,
                        value
                );
            }

            error(equals, "Invalid assignment target.");
            throw new ParseException();
        }

        return expr;
    }

    // 2. Логическое ИЛИ (||)
    private Expression parseLogicalOr() {
        Expression expr = parseLogicalAnd();

        while (match(TokenType.OR)) {
            TokenType op = previous().type;
            Expression right = parseLogicalAnd();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    // 3. Логическое И (&&)
    private Expression parseLogicalAnd() {
        Expression expr = parseEquality();

        while (match(TokenType.AND)) {
            TokenType op = previous().type;
            Expression right = parseEquality();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    // 4. Сравнения на равенство (==, !=)
    private Expression parseEquality() {
        Expression expr = parseComparison();

        while (match(TokenType.EQEQ, TokenType.NEQ)) {
            TokenType op = previous().type;
            Expression right = parseComparison();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    // 5. Меньше, больше (<, >, <=, >=)
    private Expression parseComparison() {
        Expression expr = parseTerm();

        while (match(TokenType.LT, TokenType.LTEQ, TokenType.GT, TokenType.GTEQ)) {
            TokenType op = previous().type;
            Expression right = parseTerm();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    // 6. Сложение и вычитание (+, -)
    private Expression parseTerm() {
        Expression expr = parseFactor();

        while (match(TokenType.PLUS, TokenType.MINUS)) {
            TokenType op = previous().type;
            Expression right = parseFactor();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    // 7. Умножение и деление (*, /)
    private Expression parseFactor() {
        Expression expr = parseUnary();

        while (match(TokenType.STAR, TokenType.SLASH)) {
            TokenType op = previous().type;
            Expression right = parseUnary();
            expr = new Expression.BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseUnary() {
        if (match(TokenType.EXCL, TokenType.MINUS)) {
            TokenType op = previous().type;
            Expression right = parseUnary();
            return new Expression.UnaryExpression(op, right);
        }

        return parseCall();
    }

    private Expression parseCall() {
        Expression expr = parsePrimary();

        while (true) {
            if (match(TokenType.LPAREN)) {
                List<Expression> arguments = new ArrayList<>();
                
                if (!check(TokenType.RPAREN)) {
                    do {
                        arguments.add(parseExpression());
                    } while (match(TokenType.COMMA));
                }

                Token paren = consume(TokenType.RPAREN, "Expected ')' after arguments.");

                if (expr instanceof Expression.VariableExpression) {
                    Expression.VariableExpression variableExpression = (Expression.VariableExpression) expr;
                    expr = new CallExpression(variableExpression.name, arguments, paren.line, paren.column);
                } else {
                    error(paren, "Expected function name before '('.");
                    throw new ParseException();
                }
            } else if (match(TokenType.LBRACKET)) {
                Expression index = parseExpression();
                consume(TokenType.RBRACKET, "Expected ']' after array index.");

                expr = new Expression.IndexExpression(expr, index);
            } else {
                break;
            }
        }

        return expr;
    }

    // 9. Примитивы (Числа, Переменные, Скобки) - наивысший приоритет
    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            double value = Double.parseDouble(previous().value);

            return new Expression.NumberExpression(value);
        }

        if (match(TokenType.STRING)) {
            return new Expression.StringExpression(previous().value);
        }

        if (match(TokenType.TRUE, TokenType.FALSE)) {
            boolean value = Boolean.parseBoolean(previous().value);

            return new Expression.BooleanExpression(value);
        }

        if (match(TokenType.ID)) {
            return new Expression.VariableExpression(previous().value);
        }

        if (match(TokenType.LPAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RPAREN, "Expected ')' after expression.");

            return expr;
        }

        if (match(TokenType.LBRACKET)) {
            return parseArrayExpression();
        }

        Token token = peek();

        error(token, "Expected expression.");
        throw new ParseException();
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();

                return true;
            }
        }

        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) {
            return false;
        }

        return peek().type == type;
    }

    private Token advance() {
        if (!isAtEnd()) {
            ++position;
        }

        return previous();
    }

    private boolean isAtEnd() {
        return peek().type == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token previous() {
        return tokens.get(position - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) {
            return advance();
        }

        Token token = peek();

        error(token, message);

        throw new ParseException();
    }

    private void error(Token token, String message) {
        errors.add(
                String.format(
                        "[Parser Error] Line %d, Col %d: %s",
                        token.line,
                        token.column,
                        message
                )
        );
    }

    private void synchronize() {
        advance();

        while (!isAtEnd()) {
            if (previous().type == TokenType.SEMICOLON) {
                return;
            }

            switch (peek().type) {
                case FUNC:
                case VAR:
                case T_NUMBER:
                case T_STRING:
                case T_BOOLEAN:
                case PRINT:
                case IF:
                case WHILE:
                case RETURN:
                    return;
            }

            advance();
        }
    }

    public DataType getTypeFromTokenType(TokenType tokenType) {
        switch (tokenType) {
            case T_NUMBER:
                return DataType.NUMBER;
            case T_STRING:
                return DataType.STRING;
            case T_BOOLEAN:
                return DataType.BOOLEAN;
            default:
                return null;
        }
    }

    public SemanticType getSemanticTypeFromTokenType(TokenType tokenType) {
        return SemanticType.fromDataType(getTypeFromTokenType(tokenType));
    }

    private Expression parseArrayExpression() {
        List<Expression> elements = new ArrayList<>();

        if (!check(TokenType.RBRACKET)) {
            do {
                elements.add(parseExpression());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RBRACKET, "Expected ']' after array elements.");

        return new Expression.ArrayExpression(elements);
    }
}
