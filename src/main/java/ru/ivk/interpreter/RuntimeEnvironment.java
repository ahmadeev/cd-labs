package ru.ivk.interpreter;

import ru.ivk.parser.ast.FunctionStatement;

import java.util.HashMap;
import java.util.Map;

public class RuntimeEnvironment {
    private final RuntimeEnvironment parent;

    private final Map<String, Object> values;
    private final Map<String, FunctionStatement> functions = new HashMap<>();

    public RuntimeEnvironment() {
        this(null);
    }

    public RuntimeEnvironment(RuntimeEnvironment parent) {
        this.parent = parent;
        values = new HashMap<>();
    }

    public void define(String name, Object value) {
        values.put(name, value);
    }

    public void assign(String name, Object value) {
        if (values.containsKey(name)) {
            values.put(name, value);
            return;
        }

        if (parent != null) {
            parent.assign(name, value);
            return;
        }

        throw new RuntimeException("[Runtime Error] Неизвестная переменная '" + name + "'.");
    }

    public Object get(String name) {
        if (values.containsKey(name)) {
            return values.get(name);
        }

        if (parent != null) {
            return parent.get(name);
        }

        throw new RuntimeException("[Runtime Error] Неизвестная переменная '" + name + "'.");
    }

    public void defineFunction(String name, FunctionStatement function) {
        functions.put(name, function);
    }

    public FunctionStatement getFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }

        if (parent != null) {
            return parent.getFunction(name);
        }

        throw new RuntimeException("[Runtime Error] Неизвестная функция '" + name + "'.");
    }
}
