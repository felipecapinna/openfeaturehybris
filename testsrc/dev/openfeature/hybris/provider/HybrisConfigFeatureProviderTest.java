package dev.openfeature.hybris.provider;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;

import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import dev.openfeature.hybris.context.EvaluationContextBuilder;
import dev.openfeature.hybris.context.EvaluationContextKeys;
import dev.openfeature.sdk.ErrorCode;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.ProviderEvaluation;
import dev.openfeature.sdk.Reason;

@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class HybrisConfigFeatureProviderTest {

    private static final String FLAG_KEY = "checkout.v2";
    private static final String PROPERTY_KEY = "openfeature.flag.checkout.v2";
    private static final String SITE_OVERRIDE_KEY = PROPERTY_KEY + ".when.site.electronics";

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    private HybrisConfigFeatureProvider provider;

    @Before
    public void setUp() {
        provider = new HybrisConfigFeatureProvider();
        provider.setConfigurationService(configurationService);
        provider.setFlagPrefix("openfeature.flag.");
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    @Test
    public void booleanPresentReturnsTrue() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(true);
        when(configuration.getString(PROPERTY_KEY)).thenReturn("true");

        final ProviderEvaluation<Boolean> evaluation =
                provider.getBooleanEvaluation(FLAG_KEY, false, new ImmutableContext());

        assertTrue(evaluation.getValue());
        assertNull(evaluation.getErrorCode());
        assertEquals(Reason.STATIC.toString(), evaluation.getReason());
    }

    @Test
    public void booleanMissingReturnsDefault() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(false);

        final ProviderEvaluation<Boolean> evaluation =
                provider.getBooleanEvaluation(FLAG_KEY, true, new ImmutableContext());

        assertTrue(evaluation.getValue());
        assertEquals(ErrorCode.FLAG_NOT_FOUND, evaluation.getErrorCode());
    }

    @Test
    public void booleanInvalidReturnsDefault() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(true);
        when(configuration.getString(PROPERTY_KEY)).thenReturn("maybe");

        final ProviderEvaluation<Boolean> evaluation =
                provider.getBooleanEvaluation(FLAG_KEY, false, new ImmutableContext());

        assertFalse(evaluation.getValue());
        assertEquals(ErrorCode.TYPE_MISMATCH, evaluation.getErrorCode());
    }

    @Test
    public void integerPresentParsesValue() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(true);
        when(configuration.getString(PROPERTY_KEY)).thenReturn("3");

        final ProviderEvaluation<Integer> evaluation =
                provider.getIntegerEvaluation(FLAG_KEY, 0, new ImmutableContext());

        assertEquals(Integer.valueOf(3), evaluation.getValue());
        assertNull(evaluation.getErrorCode());
        assertEquals(Reason.STATIC.toString(), evaluation.getReason());
    }

    @Test
    public void siteOverrideReturnsTargetingMatchReason() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(true);
        when(configuration.getString(PROPERTY_KEY)).thenReturn("false");
        when(configuration.containsKey(SITE_OVERRIDE_KEY)).thenReturn(true);
        when(configuration.getString(SITE_OVERRIDE_KEY)).thenReturn("true");

        final ProviderEvaluation<Boolean> evaluation = provider.getBooleanEvaluation(FLAG_KEY, false,
                new EvaluationContextBuilder().put(EvaluationContextKeys.SITE, "electronics").build());

        assertTrue(evaluation.getValue());
        assertEquals(Reason.TARGETING_MATCH.toString(), evaluation.getReason());
        assertNull(evaluation.getErrorCode());
    }

    @Test
    public void populatedContextWithoutOverrideUsesGlobal() {
        when(configuration.containsKey(PROPERTY_KEY)).thenReturn(true);
        when(configuration.getString(PROPERTY_KEY)).thenReturn("true");
        when(configuration.containsKey(SITE_OVERRIDE_KEY)).thenReturn(false);

        final ProviderEvaluation<Boolean> evaluation = provider.getBooleanEvaluation(FLAG_KEY, false,
                new EvaluationContextBuilder().put(EvaluationContextKeys.SITE, "electronics").build());

        assertTrue(evaluation.getValue());
        assertEquals(Reason.STATIC.toString(), evaluation.getReason());
    }
}
