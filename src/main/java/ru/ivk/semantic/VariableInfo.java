package ru.ivk.semantic;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class VariableInfo {
    public DataType type;
    public boolean isDefined;
    public boolean isUsed;
    public boolean isInitialized;
    public Integer arity; // Для функций - количество параметров

    public VariableInfo() {
        this.type = null;
        this.isDefined = false;
        this.isUsed = false;
        this.isInitialized = false;
        this.arity = null;
    }
}
