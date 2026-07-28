package dev.openfeature.hybris.provider;

import de.hybris.platform.servicelayer.config.ConfigurationService;

import java.util.Objects;

import org.apache.commons.configuration.Configuration;

import dev.openfeature.hybris.OpenFeatureHybrisConstants;
import dev.openfeature.hybris.provider.FlagTargetingResolver.ResolvedFlagValue;
import dev.openfeature.sdk.ErrorCode;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.FeatureProvider;
import dev.openfeature.sdk.Metadata;
import dev.openfeature.sdk.ProviderEvaluation;
import dev.openfeature.sdk.Reason;
import dev.openfeature.sdk.Value;

/**
 * OpenFeature {@link FeatureProvider} backed by SAP Commerce {@link ConfigurationService}.
 * <p>
 * Flags are read from properties using {@code <prefix><flagKey>} (default prefix
 * {@value OpenFeatureHybrisConstants#DEFAULT_FLAG_PREFIX}). Optional context overrides use
 * {@code <prefix><flagKey>.when.<dimension>.<value>} (see {@link FlagTargetingResolver}).
 */
public class HybrisConfigFeatureProvider implements FeatureProvider {

    private ConfigurationService configurationService;
    private String flagPrefix = OpenFeatureHybrisConstants.DEFAULT_FLAG_PREFIX;
    private FlagTargetingResolver targetingResolver = new FlagTargetingResolver();
    private JsonToValueConverter jsonToValueConverter = new JsonToValueConverter();

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setFlagPrefix(final String flagPrefix) {
        this.flagPrefix = isBlank(flagPrefix) ? OpenFeatureHybrisConstants.DEFAULT_FLAG_PREFIX : flagPrefix;
    }

    public void setTargetingResolver(final FlagTargetingResolver targetingResolver) {
        this.targetingResolver = targetingResolver == null ? new FlagTargetingResolver() : targetingResolver;
    }

    @Override
    public Metadata getMetadata() {
        return () -> OpenFeatureHybrisConstants.PROVIDER_NAME;
    }

    @Override
    public ProviderEvaluation<Boolean> getBooleanEvaluation(final String key, final Boolean defaultValue,
            final EvaluationContext ctx) {
        final ResolvedFlagValue resolved = resolveRaw(key, ctx);
        if (!resolved.isPresent()) {
            return notFound(defaultValue);
        }
        final String raw = resolved.getRaw();
        if ("true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw)) {
            return value(Boolean.parseBoolean(raw), resolved.isTargetingMatch());
        }
        return typeMismatch(defaultValue, "Expected boolean, got: " + raw);
    }

    @Override
    public ProviderEvaluation<String> getStringEvaluation(final String key, final String defaultValue,
            final EvaluationContext ctx) {
        final ResolvedFlagValue resolved = resolveRaw(key, ctx);
        if (!resolved.isPresent()) {
            return notFound(defaultValue);
        }
        return value(resolved.getRaw(), resolved.isTargetingMatch());
    }

    @Override
    public ProviderEvaluation<Integer> getIntegerEvaluation(final String key, final Integer defaultValue,
            final EvaluationContext ctx) {
        final ResolvedFlagValue resolved = resolveRaw(key, ctx);
        if (!resolved.isPresent()) {
            return notFound(defaultValue);
        }
        try {
            return value(Integer.valueOf(resolved.getRaw().trim()), resolved.isTargetingMatch());
        } catch (final NumberFormatException e) {
            return typeMismatch(defaultValue, "Expected integer, got: " + resolved.getRaw());
        }
    }

    @Override
    public ProviderEvaluation<Double> getDoubleEvaluation(final String key, final Double defaultValue,
            final EvaluationContext ctx) {
        final ResolvedFlagValue resolved = resolveRaw(key, ctx);
        if (!resolved.isPresent()) {
            return notFound(defaultValue);
        }
        try {
            return value(Double.valueOf(resolved.getRaw().trim()), resolved.isTargetingMatch());
        } catch (final NumberFormatException e) {
            return typeMismatch(defaultValue, "Expected double, got: " + resolved.getRaw());
        }
    }

    @Override
    public ProviderEvaluation<Value> getObjectEvaluation(final String key, final Value defaultValue,
            final EvaluationContext ctx) {
        final ResolvedFlagValue resolved = resolveRaw(key, ctx);
        if (!resolved.isPresent()) {
            return notFound(defaultValue);
        }
        return jsonToValueConverter.convert(resolved.getRaw())
                .map(parsed -> value(parsed, resolved.isTargetingMatch()))
                .orElseGet(() -> typeMismatch(defaultValue, "Expected JSON object, got: " + resolved.getRaw()));
    }

    /**
     * @return global property value, or {@code null} if the key is absent / blank
     */
    String readRaw(final String flagKey) {
        final ResolvedFlagValue resolved = resolveRaw(flagKey, null);
        return resolved.getRaw();
    }

    ResolvedFlagValue resolveRaw(final String flagKey, final EvaluationContext ctx) {
        Objects.requireNonNull(configurationService, "configurationService");
        final Configuration configuration = configurationService.getConfiguration();
        return targetingResolver.resolve(configuration, flagPrefix, flagKey, ctx);
    }

    private static boolean isBlank(final String value) {
        return value == null || value.trim().isEmpty();
    }

    private static <T> ProviderEvaluation<T> value(final T value, final boolean targetingMatch) {
        return ProviderEvaluation.<T>builder()
                .value(value)
                .reason(targetingMatch ? Reason.TARGETING_MATCH.toString() : Reason.STATIC.toString())
                .build();
    }

    private static <T> ProviderEvaluation<T> notFound(final T defaultValue) {
        return ProviderEvaluation.<T>builder()
                .value(defaultValue)
                .reason(Reason.ERROR.toString())
                .errorCode(ErrorCode.FLAG_NOT_FOUND)
                .errorMessage("Flag not found in Hybris configuration")
                .build();
    }

    private static <T> ProviderEvaluation<T> typeMismatch(final T defaultValue, final String message) {
        return ProviderEvaluation.<T>builder()
                .value(defaultValue)
                .reason(Reason.ERROR.toString())
                .errorCode(ErrorCode.TYPE_MISMATCH)
                .errorMessage(message)
                .build();
    }
}
