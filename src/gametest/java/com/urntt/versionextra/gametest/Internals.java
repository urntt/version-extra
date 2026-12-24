package com.urntt.versionextra.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** Uses what only the game itself may use, by its name in the development environment. */
final class Internals {
	private Internals() {
	}

	private static Field field(final Class<?> owner, final String name) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (NoSuchFieldException e) {
			throw new AssertionError(e);
		}
	}

	static Object get(final Object target, final Class<?> owner, final String field) {
		try {
			return field(owner, field).get(target);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	static void set(final Object target, final Class<?> owner, final String field, final Object value) {
		try {
			field(owner, field).set(target, value);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	static Method method(final Class<?> owner, final String name, final Class<?>... types) {
		try {
			Method method = owner.getDeclaredMethod(name, types);
			method.setAccessible(true);
			return method;
		} catch (NoSuchMethodException e) {
			throw new AssertionError(e);
		}
	}

	static Object call(final Method method, final Object target, final Object... arguments) {
		try {
			return method.invoke(target, arguments);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		} catch (InvocationTargetException e) {
			throw new AssertionError(e.getCause());
		}
	}
}
