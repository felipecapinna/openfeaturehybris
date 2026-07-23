package dev.openfeature.hybris.provider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.apache.commons.configuration.Configuration;

import dev.openfeature.hybris.context.EvaluationContextKeys;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.Value;

/**
 * Resolves flag property values with optional {@code .when.<dimension>.<value>} overrides
 * based on OpenFeature {@link EvaluationContext}.
 */
public class FlagTargetingResolver {

    public static final String WHEN_SEGMENT = ".when.";

    /** Precedence order (first match wins). Dimension name used in property keys. */
    private static final String[] DIMENSION_ORDER = {
            "user",
            "group",
            "store",
            "site",
            "channel",
            "currency",
            "language",
            "country",
            "region",
            "anonymous"
    };

    /**
     * Resolve the raw configuration value for a flag.
     *
     * @param configuration Hybris configuration
     * @param flagPrefix    property prefix (e.g. {@code openfeature.flag.})
     * @param flagKey       logical flag key
     * @param ctx           evaluation context (may be {@code null})
     * @return resolved value with targeting metadata; {@code raw} is {@code null} if absent
     */
    public ResolvedFlagValue resolve(final Configuration configuration, final String flagPrefix,
            final String flagKey, final EvaluationContext ctx) {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(flagPrefix, "flagPrefix");
        Objects.requireNonNull(flagKey, "flagKey");

        final String baseKey = flagPrefix + flagKey;

        if (ctx != null && !ctx.isEmpty()) {
            for (final String dimension : DIMENSION_ORDER) {
                final List<String> candidates = candidatesForDimension(ctx, dimension);
                for (final String candidate : candidates) {
                    final String overrideKey = baseKey + WHEN_SEGMENT + dimension + "." + candidate;
                    final String raw = readProperty(configuration, overrideKey);
                    if (raw != null) {
                        return ResolvedFlagValue.targeting(raw);
                    }
                }
            }
        }

        final String global = readProperty(configuration, baseKey);
        if (global != null) {
            return ResolvedFlagValue.global(global);
        }
        return ResolvedFlagValue.notFound();
    }

    private static List<String> candidatesForDimension(final EvaluationContext ctx, final String dimension) {
        switch (dimension) {
            case "user":
                return singleOrEmpty(firstNonBlank(stringAttr(ctx, EvaluationContextKeys.USER), ctx.getTargetingKey()));
            case "group":
                return listAttr(ctx, EvaluationContextKeys.USER_GROUPS);
            case "store":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.STORE));
            case "site":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.SITE));
            case "channel":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.CHANNEL));
            case "currency":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.CURRENCY));
            case "language":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.LANGUAGE));
            case "country":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.COUNTRY));
            case "region":
                return singleOrEmpty(stringAttr(ctx, EvaluationContextKeys.REGION));
            case "anonymous":
                return singleOrEmpty(booleanAttrAsString(ctx, EvaluationContextKeys.ANONYMOUS));
            default:
                return Collections.emptyList();
        }
    }

    private static String stringAttr(final EvaluationContext ctx, final String key) {
        final Value value = ctx.getValue(key);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isString()) {
            return blankToNull(value.asString());
        }
        if (value.isBoolean()) {
            return Boolean.toString(value.asBoolean());
        }
        if (value.isNumber()) {
            return value.asInteger() != null ? value.asInteger().toString() : String.valueOf(value.asDouble());
        }
        final Object object = value.asObject();
        return object == null ? null : blankToNull(object.toString());
    }

    private static String booleanAttrAsString(final EvaluationContext ctx, final String key) {
        final Value value = ctx.getValue(key);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isBoolean()) {
            return Boolean.toString(value.asBoolean());
        }
        if (value.isString()) {
            final String raw = value.asString();
            if ("true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw)) {
                return Boolean.toString(Boolean.parseBoolean(raw));
            }
        }
        return null;
    }

    private static List<String> listAttr(final EvaluationContext ctx, final String key) {
        final Value value = ctx.getValue(key);
        if (value == null || value.isNull()) {
            return Collections.emptyList();
        }
        if (value.isList()) {
            final List<String> result = new ArrayList<>();
            for (final Value item : value.asList()) {
                if (item != null && item.isString()) {
                    final String s = blankToNull(item.asString());
                    if (s != null) {
                        result.add(s);
                    }
                }
            }
            Collections.sort(result);
            return result;
        }
        final String single = stringAttr(ctx, key);
        return single == null ? Collections.emptyList() : Collections.singletonList(single);
    }

    private static List<String> singleOrEmpty(final String value) {
        return value == null ? Collections.emptyList() : Collections.singletonList(value);
    }

    private static String firstNonBlank(final String primary, final String secondary) {
        if (primary != null) {
            return primary;
        }
        return blankToNull(secondary);
    }

    private static String blankToNull(final String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String readProperty(final Configuration configuration, final String propertyKey) {
        if (!configuration.containsKey(propertyKey)) {
            return null;
        }
        final String value = configuration.getString(propertyKey);
        return blankToNull(value);
    }

    /**
     * Result of resolving a flag property, including whether a targeting override matched.
     */
    public static final class ResolvedFlagValue {

        private final String raw;
        private final boolean targetingMatch;

        private ResolvedFlagValue(final String raw, final boolean targetingMatch) {
            this.raw = raw;
            this.targetingMatch = targetingMatch;
        }

        public static ResolvedFlagValue targeting(final String raw) {
            return new ResolvedFlagValue(raw, true);
        }

        public static ResolvedFlagValue global(final String raw) {
            return new ResolvedFlagValue(raw, false);
        }

        public static ResolvedFlagValue notFound() {
            return new ResolvedFlagValue(null, false);
        }

        public String getRaw() {
            return raw;
        }

        public boolean isPresent() {
            return raw != null;
        }

        public boolean isTargetingMatch() {
            return targetingMatch;
        }
    }
}
