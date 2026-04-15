package ru.ivk.semantic;

import lombok.Setter;
import ru.ivk.types.Types;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SemanticEnvironment {
    private final SemanticEnvironment parent;
    private final Map<String, VariableInfo> variables;

    public SemanticEnvironment(SemanticEnvironment parent) {
        this.parent = parent;
        this.variables = new HashMap<>();
    }

    @Setter
    public static class VariableInfo {
        public Types type;
        public boolean isDefined;
        public boolean isUsed;
        public boolean isInitialized;

        public VariableInfo() {
            this.type = null;
            this.isDefined = false;
            this.isUsed = false;
            this.isInitialized = false;
        }
    }

    public Types getVariableType(String variableName) {
        // todo: check parent
        if (!variables.containsKey(variableName)) {
            return null;
        }

        return variables.get(variableName).type;
    }

    public boolean defineVariable(String name, Types type) {
        if (variables.containsKey(name)) {
            return false;
        }

        VariableInfo info = new VariableInfo();

        info.setDefined(true);
        info.setType(type);

        variables.put(name, info);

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
        VariableInfo vs = variables.get(name);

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
        VariableInfo vs = variables.get(name);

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

        for (Map.Entry<String, VariableInfo> entry : variables.entrySet()) {
            // System.out.printf("%s: (def) %b, (init) %b, (used) %b%n", entry.getKey(), entry.getValue().isDefined, entry.getValue().isInitialized, entry.getValue().isUsed);

            if (!entry.getValue().isInitialized) {
                warnings.add(String.format("Variable '%s' is not initialized.", entry.getKey()));
            }

            if (!entry.getValue().isUsed) {
                warnings.add(String.format("Variable '%s' is unused.", entry.getKey()));
            }
        }

        return warnings;
    }
}
