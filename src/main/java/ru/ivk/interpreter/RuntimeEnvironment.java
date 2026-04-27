package ru.ivk.interpreter;

import java.util.HashMap;
import java.util.Map;

public class RuntimeEnvironment {
    private final RuntimeEnvironment parent;

    private final Map<String, Object> values;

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
}
