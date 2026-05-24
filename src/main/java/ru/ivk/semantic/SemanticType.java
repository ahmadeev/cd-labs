package ru.ivk.semantic;

import lombok.Getter;

import java.util.Objects;

@Getter
public final class SemanticType {
    public static final SemanticType NUMBER = new SemanticType(DataType.NUMBER, null);
    public static final SemanticType STRING = new SemanticType(DataType.STRING, null);
    public static final SemanticType BOOLEAN = new SemanticType(DataType.BOOLEAN, null);
    public static final SemanticType FUNCTION = new SemanticType(DataType.FUNCTION, null);
    public static final SemanticType UNKNOWN = new SemanticType(DataType.UNKNOWN, null);
    public static final SemanticType ERROR = new SemanticType(DataType.ERROR, null);

    private final DataType baseType;
    private final SemanticType elementType;

    private SemanticType(DataType baseType, SemanticType elementType) {
        this.baseType = baseType;
        this.elementType = elementType;
    }

    public static SemanticType fromDataType(DataType type) {
        if (type == null) {
            return ERROR;
        }

        switch (type) {
            case NUMBER:
                return NUMBER;
            case STRING:
                return STRING;
            case BOOLEAN:
                return BOOLEAN;
            case FUNCTION:
                return FUNCTION;
            case UNKNOWN:
                return UNKNOWN;
            case ERROR:
            default:
                return ERROR;
        }
    }

    public static SemanticType arrayOf(SemanticType elementType) {
        SemanticType type = orError(elementType);

        if (type.isError()) {
            return ERROR;
        }

        return new SemanticType(null, type);
    }

    public static SemanticType orError(SemanticType type) {
        return type == null ? ERROR : type;
    }

    public boolean isArray() {
        return elementType != null;
    }

    public boolean isError() {
        return this == ERROR || baseType == DataType.ERROR || (isArray() && elementType.isError());
    }

    public boolean isUnknown() {
        return this == UNKNOWN || baseType == DataType.UNKNOWN || (isArray() && elementType.isUnknown());
    }

    public boolean is(DataType type) {
        return !isArray() && baseType == type;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof SemanticType)) {
            return false;
        }

        SemanticType other = (SemanticType) obj;

        return baseType == other.baseType && Objects.equals(elementType, other.elementType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseType, elementType);
    }

    @Override
    public String toString() {
        if (isArray()) {
            return "ARRAY<" + elementType + ">";
        }

        return String.valueOf(baseType);
    }
}
