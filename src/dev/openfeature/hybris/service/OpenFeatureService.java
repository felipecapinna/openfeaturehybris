package dev.openfeature.hybris.service;

import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.Value;

/**
 * Convenience facade over the OpenFeature client for SAP Commerce services.
 * Prefer this bean in application code; swap the underlying provider without
 * changing call sites.
 */
public interface OpenFeatureService {

    boolean getBooleanValue(String flagKey, boolean defaultValue);

    boolean getBooleanValue(String flagKey, boolean defaultValue, EvaluationContext context);

    String getStringValue(String flagKey, String defaultValue);

    String getStringValue(String flagKey, String defaultValue, EvaluationContext context);

    int getIntegerValue(String flagKey, int defaultValue);

    int getIntegerValue(String flagKey, int defaultValue, EvaluationContext context);

    double getDoubleValue(String flagKey, double defaultValue);

    double getDoubleValue(String flagKey, double defaultValue, EvaluationContext context);

    Value getObjectValue(String flagKey, Value defaultValue);

    Value getObjectValue(String flagKey, Value defaultValue, EvaluationContext context);
}
