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
        VariableInfo variableInfo = resolveVariableInfo(variableName);

        if (variableInfo == null) {
            return null;
        }

        return variableInfo.type;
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
        return resolveVariableInfo(name) != null;
    }

    public boolean useVariable(String name) {
        VariableInfo variableInfo = resolveVariableInfo(name);

        if (variableInfo != null && variableInfo.isDefined) {
            variableInfo.isUsed = true;

            return true;
        }

        return false;
    }

    public boolean initializeVariable(String name) {
        VariableInfo variableInfo = resolveVariableInfo(name);

        if (variableInfo != null && variableInfo.isDefined) {
            variableInfo.isInitialized = true;

            return true;
        }

        return false;
    }

    public List<String> scan() {
        List<String> warnings = new ArrayList<>();

        for (Map.Entry<String, VariableInfo> entry : variables.entrySet()) {
            if (!entry.getValue().isInitialized) {
                warnings.add(String.format("Variable '%s' is not initialized.", entry.getKey()));
            }

            if (!entry.getValue().isUsed) {
                warnings.add(String.format("Variable '%s' is unused.", entry.getKey()));
            }
        }

        return warnings;
    }

    private VariableInfo resolveVariableInfo(String name) {
        SemanticEnvironment env = this;

        while (env != null) {
            VariableInfo variableInfo = env.variables.get(name);

            if (variableInfo != null) {
                return variableInfo;
            }

            env = env.parent;
        }

        return null;
    }
}
