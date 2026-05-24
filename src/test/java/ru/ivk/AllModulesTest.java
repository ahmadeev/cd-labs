package ru.ivk;

import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import ru.ivk.interpreter.InterpreterModuleChecksTest;
import ru.ivk.lexer.LexerModuleChecksTest;
import ru.ivk.optimizer.OptimizerModuleChecksTest;
import ru.ivk.parser.ParserModuleChecksTest;
import ru.ivk.semantic.SemanticModuleChecksTest;

@Suite
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
@SelectClasses({
        LexerModuleChecksTest.class,
        ParserModuleChecksTest.class,
        SemanticModuleChecksTest.class,
        OptimizerModuleChecksTest.class,
        InterpreterModuleChecksTest.class
})
public class AllModulesTest {
}
