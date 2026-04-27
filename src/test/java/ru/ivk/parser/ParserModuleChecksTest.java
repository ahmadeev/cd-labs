package ru.ivk.parser;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import ru.ivk.lexer.Lexer;
import ru.ivk.parser.ast.FunctionStatement;
import ru.ivk.parser.ast.Statement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Order(2)
public class ParserModuleChecksTest {
    @Test
    void parsesVariableAndFunctionStatements() {
        Parser parser = new Parser(new Lexer("Boolean is = true; fun meow(x, y) { return x + y; }").tokenize());

        List<Statement> ast = parser.parse();

        assertTrue(parser.getErrors().isEmpty());
        assertEquals(2, ast.size());
        assertInstanceOf(Statement.VarStatement.class, ast.get(0));

        FunctionStatement function = assertInstanceOf(FunctionStatement.class, ast.get(1));
        assertEquals("meow", function.name);
        assertEquals(List.of("x", "y"), function.parameters);
        assertEquals(1, function.body.statements.size());
    }
}
