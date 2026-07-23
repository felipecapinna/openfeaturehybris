package dev.openfeature.hybris.setup;

import dev.openfeature.sdk.OpenFeatureAPI;

/**
 * Exposes the OpenFeature singleton to Spring without constructing a second instance.
 */
public final class OpenFeatureAPIFactory {

    private OpenFeatureAPIFactory() {
        // factory
    }

    public static OpenFeatureAPI getInstance() {
        return OpenFeatureAPI.getInstance();
    }
}
