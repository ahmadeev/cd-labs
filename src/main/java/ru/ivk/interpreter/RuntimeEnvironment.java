package ru.ivk.interpreter;

import java.util.HashMap;
import java.util.Map;

public class RuntimeEnvironment {
    private final RuntimeEnvironment _parent;

    private final Map<String, Object> _values;

    public RuntimeEnvironment() {
        this(null);
    }

    public RuntimeEnvironment(RuntimeEnvironment parent) {
        _parent = parent;
        _values = new HashMap<>();
    }

    public void Define(String name, Object value) {
        _values.put(name, value);
    }

    public void Assign(String name, Object value) {
        if (_values.containsKey(name)) {
            _values.put(name, value);
            return;
        }

        if (_parent != null) {
            _parent.Assign(name, value);
            return;
        }

        throw new RuntimeException("[Runtime Error] Неизвестная переменная '" + name + "'.");
    }

    public Object Get(String name) {
        if (_values.containsKey(name)) {
            return _values.get(name);
        }

        if (_parent != null) {
            return _parent.Get(name);
        }

        throw new RuntimeException("[Runtime Error] Неизвестная переменная '" + name + "'.");
    }
}
