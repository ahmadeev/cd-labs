package ru.ivk.semantic;

public enum DataType {
    NUMBER,
    STRING,
    BOOLEAN,
    FUNCTION,
    UNKNOWN,
    ERROR;

    public boolean isError() {
        return this == ERROR;
    }

    public static DataType orError(DataType type) {
        return type == null ? ERROR : type;
    }
}
