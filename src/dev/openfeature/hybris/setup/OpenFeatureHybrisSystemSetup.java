package dev.openfeature.hybris.setup;

import org.apache.log4j.Logger;

import dev.openfeature.sdk.FeatureProvider;
import dev.openfeature.sdk.OpenFeatureAPI;

/**
 * Registers the configured OpenFeature {@link FeatureProvider} when the Spring
 * context starts. Not a Hybris {@code @SystemSetup} — it must run on every
 * server boot, not only during system init/update.
 */
public class OpenFeatureHybrisSystemSetup {

    private static final Logger LOG = Logger.getLogger(OpenFeatureHybrisSystemSetup.class);

    private FeatureProvider featureProvider;

    public void setFeatureProvider(final FeatureProvider featureProvider) {
        this.featureProvider = featureProvider;
    }

    public void initialize() {
        try {
            OpenFeatureAPI.getInstance().setProviderAndWait(featureProvider);
            LOG.info("OpenFeature provider registered: " + featureProvider.getMetadata().getName());
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to register OpenFeature provider", e);
        }
    }
}
