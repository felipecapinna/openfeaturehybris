package dev.openfeature.hybris.context;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.Value;

/**
 * Fluent builder for OpenFeature {@link EvaluationContext} from plain attribute maps.
 */
public final class EvaluationContextBuilder {

    private String targetingKey;
    private final Map<String, Value> attributes = new LinkedHashMap<>();

    public EvaluationContextBuilder targetingKey(final String targetingKey) {
        this.targetingKey = targetingKey;
        return this;
    }

    public EvaluationContextBuilder put(final String key, final String value) {
        if (value != null) {
            attributes.put(key, new Value(value));
        }
        return this;
    }

    public EvaluationContextBuilder put(final String key, final boolean value) {
        attributes.put(key, new Value(value));
        return this;
    }

    public EvaluationContextBuilder put(final String key, final Collection<String> values) {
        if (values != null && !values.isEmpty()) {
            final List<Value> list = new ArrayList<>(values.size());
            for (final String value : values) {
                if (value != null && !value.isEmpty()) {
                    list.add(new Value(value));
                }
            }
            if (!list.isEmpty()) {
                attributes.put(key, new Value(list));
            }
        }
        return this;
    }

    public EvaluationContextBuilder put(final String key, final Value value) {
        if (value != null && !value.isNull()) {
            attributes.put(key, value);
        }
        return this;
    }

    public EvaluationContextBuilder putAll(final Map<String, ?> values) {
        if (values == null) {
            return this;
        }
        for (final Map.Entry<String, ?> entry : values.entrySet()) {
            putObject(entry.getKey(), entry.getValue());
        }
        return this;
    }

    @SuppressWarnings("unchecked")
    private void putObject(final String key, final Object value) {
        if (key == null || value == null) {
            return;
        }
        if (value instanceof Value) {
            put(key, (Value) value);
        } else if (value instanceof Boolean) {
            put(key, ((Boolean) value).booleanValue());
        } else if (value instanceof Collection) {
            final Collection<?> collection = (Collection<?>) value;
            final List<String> strings = new ArrayList<>(collection.size());
            for (final Object item : collection) {
                if (item != null) {
                    strings.add(Objects.toString(item));
                }
            }
            put(key, strings);
        } else {
            put(key, Objects.toString(value));
        }
    }

    public EvaluationContext build() {
        if (targetingKey == null || targetingKey.isEmpty()) {
            return attributes.isEmpty() ? ImmutableContext.EMPTY : new ImmutableContext(attributes);
        }
        return new ImmutableContext(targetingKey, attributes);
    }
}
