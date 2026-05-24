package ru.ivk.lexer;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Order(1)
public class LexerModuleChecksTest {
    @Test
    void tokenizesTypedBooleanDeclaration() {
        Lexer lexer = new Lexer("Boolean x = true;");

        List<Token> tokens = lexer.tokenize();

        assertEquals(TokenType.T_BOOLEAN, tokens.get(0).type);
        assertEquals(TokenType.ID, tokens.get(1).type);
        assertEquals("x", tokens.get(1).value);
        assertEquals(TokenType.EQ, tokens.get(2).type);
        assertEquals(TokenType.TRUE, tokens.get(3).type);
        assertEquals(TokenType.SEMICOLON, tokens.get(4).type);
        assertEquals(TokenType.EOF, tokens.get(5).type);
    }

    @Test
    void tokenizesArrayDeclarationAndLiteral() {
        Lexer lexer = new Lexer("Number[] arr = [1, 2];");

        List<Token> tokens = lexer.tokenize();

        assertEquals(TokenType.T_NUMBER, tokens.get(0).type);
        assertEquals(TokenType.LBRACKET, tokens.get(1).type);
        assertEquals(TokenType.RBRACKET, tokens.get(2).type);
        assertEquals(TokenType.ID, tokens.get(3).type);
        assertEquals("arr", tokens.get(3).value);
        assertEquals(TokenType.EQ, tokens.get(4).type);
        assertEquals(TokenType.LBRACKET, tokens.get(5).type);
        assertEquals(TokenType.NUMBER, tokens.get(6).type);
        assertEquals(TokenType.COMMA, tokens.get(7).type);
        assertEquals(TokenType.NUMBER, tokens.get(8).type);
        assertEquals(TokenType.RBRACKET, tokens.get(9).type);
        assertEquals(TokenType.SEMICOLON, tokens.get(10).type);
        assertEquals(TokenType.EOF, tokens.get(11).type);
    }
}
