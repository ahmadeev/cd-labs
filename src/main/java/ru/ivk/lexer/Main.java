package ru.ivk.lexer;

public class Main {
    public static void main(String[] args) {
        Lexer lexer = new Lexer("Boolean x = true;");

        for (Token token : lexer.tokenize()) {
            System.out.println(token);
        }
    }
}
