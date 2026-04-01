package ru.ivk.lexer;

import java.util.List;
import java.util.Random;

public class Main {
    public static void main(String[] args) {
        String codeExample = "Boolean x = true;"; // var x = 123; print x + 5;

        Lexer lexer = new Lexer(codeExample);
        List<Token> tokens = lexer.tokenize();

        for (Token token : tokens) {
            System.out.println(token);
        }

        //for (int i = 0; i < 3; i++)
        //{
        //    Console.WriteLine("\n--- Generating random test program ---\n");
        //    var randomProgram = GenerateRandomTestProgram();
        //    Console.WriteLine(randomProgram);

        //    var randomLexer = new Lexer(randomProgram);
        //    var randomTokens = randomLexer.Tokenize();

        //    foreach (var token in randomTokens)
        //    {
        //        Console.WriteLine(token);
        //    }
        //}
    }

/*    static String generateRandomTestProgram() {
        Random random = new Random();
        var variables = new[] { "a", "b", "c", "x", "y", "z" };
        var operators = new[] { "+", "-", "*", "/" };

        var program = new StringBuilder();

        for (int i = 0; i < 5; i++)
        {
            var varName = variables[random.Next(variables.Length)];
            var number = random.Next(1, 100);
            program.AppendLine($"var {varName} = {number};");
        }

        for (int i = 0; i < 5; i++)
        {
            var var1 = variables[random.Next(variables.Length)];
            var var2 = variables[random.Next(variables.Length)];
            var op = operators[random.Next(operators.Length)];
            program.AppendLine($"print {var1} {op} {var2};");
        }

        return program.ToString();
    }*/
}
