package ru.ivk.semantic;

import ru.ivk.parser.ast.Expression;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SemanticEnvironment {
    private final SemanticEnvironment parent;
    private final Map<String, VariableStatus> variables;

    public SemanticEnvironment(SemanticEnvironment parent) {
        this.parent = parent;
        this.variables = new HashMap<>();
    }

    public static class VariableStatus {
        public boolean isDefined;
        public boolean isUsed;
        public boolean isInitialized;

        public VariableStatus() {
            this.isDefined = false;
            this.isUsed = false;
            this.isInitialized = false;
        }
    }

    public boolean defineVariable(String name) {
        if (variables.containsKey(name)) {
            return false;
        }

        variables.put(name, new VariableStatus() {{ this.isDefined = true; }});

        return true;
    }

    public boolean isVariableDefined(String name) {
        if (variables.containsKey(name)) {
            return true;
        }

        if (parent == null) {
            return false;
        }

        return parent.isVariableDefined(name);
    }

    public boolean useVariable(String name) {
        SemanticEnvironment env = this.parent;
        VariableStatus vs = variables.get(name);

        while (vs == null && env != null) {
            if (env.variables.containsKey(name)) {
                // нашли -- вышли
                vs = env.variables.get(name);

                break;
            }

            env = env.parent;
        }

        if (vs != null && vs.isDefined) {
            vs.isUsed = true;

            return true;
        }

        return false;
    }

    public boolean initializeVariable(String name) {
        SemanticEnvironment env = this.parent;
        VariableStatus vs = variables.get(name);

        while (vs == null && env != null) {
            System.out.println(env.variables);
            if (env.variables.containsKey(name)) {
                // нашли -- вышли
                vs = env.variables.get(name);

                break;
            }

            env = env.parent;
        }

        if (vs != null && vs.isDefined) {
            vs.isInitialized = true;

            return true;
        }

        return false;
    }

    public List<String> scan() {
        List<String> warnings = new ArrayList<>();

        for (Map.Entry<String, VariableStatus> entry : variables.entrySet()) {
            // System.out.printf("%s: (def) %b, (init) %b, (used) %b%n", entry.getKey(), entry.getValue().isDefined, entry.getValue().isInitialized, entry.getValue().isUsed);

            if (!entry.getValue().isInitialized) {
                warnings.add(String.format("Variable '%s' is not initialized", entry.getKey()));
            }

            if (!entry.getValue().isUsed) {
                warnings.add(String.format("Variable '%s' is unused", entry.getKey()));
            }
        }

        return warnings;
    }
}
