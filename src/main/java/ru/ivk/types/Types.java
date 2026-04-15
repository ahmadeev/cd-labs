package ru.ivk.types;

public enum Types {
    NUMBER,
    STRING,
    BOOLEAN,
    ERROR;

    public boolean isError() {
        return this == ERROR;
    }

    public static Types orError(Types type) {
        return type == null ? ERROR : type;
    }
}
