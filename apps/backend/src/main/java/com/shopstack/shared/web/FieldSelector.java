package com.shopstack.shared.web;

import com.shopstack.shared.error.ApiException;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Selects a subset of record components for dynamic field projection (?fields=a,b).
 * Default (null/blank) returns the original record. Unknown fields fail fast.
 */
public final class FieldSelector {

	private FieldSelector() {
	}

	public static @Nullable Object select(@Nullable Object value, @Nullable String fieldsCsv) {
		if (value == null || fieldsCsv == null || fieldsCsv.isBlank()) {
			return value;
		}
		if (!(value instanceof Record record)) {
			return value;
		}
		Set<String> requested = parse(fieldsCsv);
		RecordComponent[] components = record.getClass().getRecordComponents();
		validateRequested(requested, allowedNames(components));
		return project(record, components, requested);
	}

	private static Set<String> allowedNames(RecordComponent[] components) {
		Set<String> allowed = new LinkedHashSet<>();
		for (RecordComponent component : components) {
			allowed.add(component.getName());
		}
		return allowed;
	}

	private static void validateRequested(Set<String> requested, Set<String> allowed) {
		for (String field : requested) {
			if (!allowed.contains(field)) {
				throw new ApiException.BadRequest("Unknown field '" + field + "'. Allowed: " + allowed);
			}
		}
	}

	private static Map<String, Object> project(Record record, RecordComponent[] components, Set<String> requested) {
		Map<String, Object> out = new LinkedHashMap<>();
		for (RecordComponent component : components) {
			if (requested.contains(component.getName())) {
				out.put(component.getName(), readComponent(record, component));
			}
		}
		return out;
	}

	private static @Nullable Object readComponent(Record record, RecordComponent component) {
		try {
			return component.getAccessor().invoke(record);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException("Cannot read record component " + component.getName(), ex);
		}
	}

	private static Set<String> parse(String fieldsCsv) {
		Set<String> fields = new LinkedHashSet<>();
		Arrays.stream(fieldsCsv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).forEach(fields::add);
		if (fields.isEmpty()) {
			throw new ApiException.BadRequest("fields must not be empty when provided.");
		}
		return fields;
	}

}
