package org.craftamethyst.luminara.common.util;

import io.izzel.arclight.api.Unsafe;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

public final class EnumHelper {
    private static final long ENUM_CONSTANTS_OFFSET = classFieldOffset("enumConstants");
    private static final long ENUM_CONSTANT_DIRECTORY_OFFSET =
            classFieldOffset("enumConstantDirectory");

    private EnumHelper() {}

    public static <T extends Enum<T>> T makeEnum(
            Class<T> enumClass,
            String name,
            int ordinal,
            List<Class<?>> constructorTypes,
            List<Object> constructorArguments) {
        return io.izzel.arclight.api.EnumHelper.makeEnum(
                enumClass, name, ordinal, constructorTypes, constructorArguments);
    }

    public static <T extends Enum<T>> T addEnum(
            Class<T> enumClass,
            String name,
            List<Class<?>> constructorTypes,
            List<Object> constructorArguments) {
        Unsafe.ensureClassInitialized(enumClass);
        Field valuesField = valuesField(enumClass);
        T[] values = enumValues(enumClass, valuesField);
        T value = makeEnum(enumClass, name, values.length, constructorTypes, constructorArguments);
        append(enumClass, valuesField, List.of(value));
        return value;
    }

    public static <T extends Enum<T>> void addEnums(Class<T> enumClass, List<T> additions) {
        if (additions.isEmpty()) return;
        Unsafe.ensureClassInitialized(enumClass);
        append(enumClass, valuesField(enumClass), additions);
    }

    private static <T extends Enum<T>> void append(
            Class<T> enumClass, Field valuesField, List<T> additions) {
        Object base = Unsafe.staticFieldBase(valuesField);
        long offset = Unsafe.staticFieldOffset(valuesField);
        T[] values = enumValues(enumClass, valuesField);
        @SuppressWarnings("unchecked")
        T[] expanded = (T[]) Array.newInstance(enumClass, values.length + additions.size());
        System.arraycopy(values, 0, expanded, 0, values.length);
        for (int i = 0; i < additions.size(); i++) {
            expanded[values.length + i] = additions.get(i);
        }
        Unsafe.putObject(base, offset, expanded);
        Unsafe.putObjectVolatile(enumClass, ENUM_CONSTANTS_OFFSET, null);
        Unsafe.putObjectVolatile(enumClass, ENUM_CONSTANT_DIRECTORY_OFFSET, null);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Enum<T>> T[] enumValues(Class<T> enumClass, Field valuesField) {
        return (T[])
                Unsafe.getObject(
                        Unsafe.staticFieldBase(valuesField), Unsafe.staticFieldOffset(valuesField));
    }

    private static Field valuesField(Class<?> enumClass) {
        for (Field field : enumClass.getDeclaredFields()) {
            if (field.isSynthetic()
                    && Modifier.isStatic(field.getModifiers())
                    && field.getType().isArray()
                    && field.getType().getComponentType() == enumClass) {
                return field;
            }
        }
        throw new IllegalStateException(
                "No synthetic values field for enum " + enumClass.getName());
    }

    private static long classFieldOffset(String name) {
        try {
            return Unsafe.objectFieldOffset(Class.class.getDeclaredField(name));
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
