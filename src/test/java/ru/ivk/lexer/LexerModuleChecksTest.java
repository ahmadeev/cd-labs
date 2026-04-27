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
}
