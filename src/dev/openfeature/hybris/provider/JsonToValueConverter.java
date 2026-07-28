package dev.openfeature.hybris.provider;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.ObjectMapper;

import dev.openfeature.sdk.Value;

/**
 * Parses JSON configuration strings into OpenFeature {@link Value} instances.
 * Uses Jackson from the Commerce platform classpath.
 */
final class JsonToValueConverter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * @return structured value, or empty when raw is blank, JSON {@code null}, invalid, or unsupported
     */
    Optional<Value> convert(final String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Optional.empty();
        }
        try {
            final Object parsed = MAPPER.readValue(raw, Object.class);
            if (parsed == null) {
                return Optional.empty();
            }
            return Optional.of(Value.objectToValue(normalize(parsed)));
        } catch (final Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Coerce Jackson number types into forms accepted by {@link Value#objectToValue(Object)}.
     */
    @SuppressWarnings("unchecked")
    Object normalize(final Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map) {
            final Map<String, Object> map = (Map<String, Object>) value;
            final Map<String, Object> normalized = new LinkedHashMap<>(map.size());
            for (final Map.Entry<String, Object> entry : map.entrySet()) {
                normalized.put(entry.getKey(), normalize(entry.getValue()));
            }
            return normalized;
        }
        if (value instanceof List) {
            final List<?> list = (List<?>) value;
            final List<Object> normalized = new ArrayList<>(list.size());
            for (final Object item : list) {
                normalized.add(normalize(item));
            }
            return normalized;
        }
        if (value instanceof Integer || value instanceof Double || value instanceof Boolean || value instanceof String) {
            return value;
        }
        if (value instanceof Long) {
            final long number = ((Long) value).longValue();
            if (number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
                return Integer.valueOf((int) number);
            }
            return Double.valueOf(number);
        }
        if (value instanceof BigInteger) {
            final BigInteger number = (BigInteger) value;
            if (number.compareTo(BigInteger.valueOf(Integer.MIN_VALUE)) >= 0
                    && number.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) <= 0) {
                return Integer.valueOf(number.intValue());
            }
            return Double.valueOf(number.doubleValue());
        }
        if (value instanceof BigDecimal) {
            return Double.valueOf(((BigDecimal) value).doubleValue());
        }
        if (value instanceof Float) {
            return Double.valueOf(((Float) value).doubleValue());
        }
        if (value instanceof Short || value instanceof Byte) {
            return Integer.valueOf(((Number) value).intValue());
        }
        return value;
    }
}
