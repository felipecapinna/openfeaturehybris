package dev.openfeature.hybris.service.impl;

import dev.openfeature.hybris.context.CommerceEvaluationContextFactory;
import dev.openfeature.hybris.service.OpenFeatureService;
import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.OpenFeatureAPI;
import dev.openfeature.sdk.Value;

/**
 * Default {@link OpenFeatureService} delegating to the global OpenFeature client.
 * No-arg overloads evaluate with the current Commerce session context when a
 * {@link CommerceEvaluationContextFactory} is configured.
 */
public class DefaultOpenFeatureService implements OpenFeatureService {

    private OpenFeatureAPI openFeatureAPI;
    private CommerceEvaluationContextFactory evaluationContextFactory;

    public void setOpenFeatureAPI(final OpenFeatureAPI openFeatureAPI) {
        this.openFeatureAPI = openFeatureAPI;
    }

    public void setEvaluationContextFactory(final CommerceEvaluationContextFactory evaluationContextFactory) {
        this.evaluationContextFactory = evaluationContextFactory;
    }

    @Override
    public boolean getBooleanValue(final String flagKey, final boolean defaultValue) {
        return getBooleanValue(flagKey, defaultValue, currentContext());
    }

    @Override
    public boolean getBooleanValue(final String flagKey, final boolean defaultValue,
            final EvaluationContext context) {
        return client().getBooleanValue(flagKey, defaultValue, context);
    }

    @Override
    public String getStringValue(final String flagKey, final String defaultValue) {
        return getStringValue(flagKey, defaultValue, currentContext());
    }

    @Override
    public String getStringValue(final String flagKey, final String defaultValue,
            final EvaluationContext context) {
        return client().getStringValue(flagKey, defaultValue, context);
    }

    @Override
    public int getIntegerValue(final String flagKey, final int defaultValue) {
        return getIntegerValue(flagKey, defaultValue, currentContext());
    }

    @Override
    public int getIntegerValue(final String flagKey, final int defaultValue,
            final EvaluationContext context) {
        return client().getIntegerValue(flagKey, defaultValue, context);
    }

    @Override
    public double getDoubleValue(final String flagKey, final double defaultValue) {
        return getDoubleValue(flagKey, defaultValue, currentContext());
    }

    @Override
    public double getDoubleValue(final String flagKey, final double defaultValue,
            final EvaluationContext context) {
        return client().getDoubleValue(flagKey, defaultValue, context);
    }

    @Override
    public Value getObjectValue(final String flagKey, final Value defaultValue) {
        return getObjectValue(flagKey, defaultValue, currentContext());
    }

    @Override
    public Value getObjectValue(final String flagKey, final Value defaultValue,
            final EvaluationContext context) {
        return client().getObjectValue(flagKey, defaultValue, context);
    }

    private EvaluationContext currentContext() {
        if (evaluationContextFactory == null) {
            return ImmutableContext.EMPTY;
        }
        final EvaluationContext context = evaluationContextFactory.createContext();
        return context == null ? ImmutableContext.EMPTY : context;
    }

    private Client client() {
        return openFeatureAPI.getClient();
    }
}
