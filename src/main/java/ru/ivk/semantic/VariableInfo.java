package ru.ivk.semantic;

import lombok.Getter;
import lombok.Setter;

@Getter
public class VariableInfo {
    public DataType type;
    public SemanticType semanticType;
    @Setter public boolean isDefined;
    @Setter public boolean isUsed;
    @Setter public boolean isInitialized;
    @Setter public Integer arity; // Для функций - количество параметров

    public VariableInfo(DataType type, boolean isDefined, boolean isUsed, boolean isInitialized, Integer arity) {
        this(SemanticType.fromDataType(type), isDefined, isUsed, isInitialized, arity);
    }

    public VariableInfo(SemanticType semanticType, boolean isDefined, boolean isUsed, boolean isInitialized, Integer arity) {
        this.semanticType = SemanticType.orError(semanticType);
        this.type = this.semanticType.getBaseType();
        this.isDefined = isDefined;
        this.isUsed = isUsed;
        this.isInitialized = isInitialized;
        this.arity = arity;
    }

    public VariableInfo() {
        this.type = null;
        this.semanticType = null;
        this.isDefined = false;
        this.isUsed = false;
        this.isInitialized = false;
        this.arity = null;
    }

    public void setType(DataType type) {
        setSemanticType(SemanticType.fromDataType(type));
    }

    public void setSemanticType(SemanticType semanticType) {
        this.semanticType = SemanticType.orError(semanticType);
        this.type = this.semanticType.getBaseType();
    }
}
