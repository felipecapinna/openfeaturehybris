package dev.openfeature.hybris.service.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.hybris.bootstrap.annotations.UnitTest;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import dev.openfeature.hybris.context.CommerceEvaluationContextFactory;
import dev.openfeature.hybris.context.EvaluationContextBuilder;
import dev.openfeature.hybris.context.EvaluationContextKeys;
import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.OpenFeatureAPI;
import dev.openfeature.sdk.Value;

@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class DefaultOpenFeatureServiceTest {

    @Mock
    private OpenFeatureAPI openFeatureAPI;

    @Mock
    private Client client;

    @Mock
    private CommerceEvaluationContextFactory evaluationContextFactory;

    private DefaultOpenFeatureService service;

    @Before
    public void setUp() {
        service = new DefaultOpenFeatureService();
        service.setOpenFeatureAPI(openFeatureAPI);
        service.setEvaluationContextFactory(evaluationContextFactory);
        when(openFeatureAPI.getClient()).thenReturn(client);
    }

    @Test
    public void noArgUsesFactoryContext() {
        final EvaluationContext sessionContext = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.SITE, "electronics")
                .build();
        when(evaluationContextFactory.createContext()).thenReturn(sessionContext);
        when(client.getBooleanValue(eq("checkout.v2"), eq(false), eq(sessionContext))).thenReturn(true);

        assertTrue(service.getBooleanValue("checkout.v2", false));

        verify(evaluationContextFactory).createContext();
        verify(client).getBooleanValue("checkout.v2", false, sessionContext);
    }

    @Test
    public void explicitContextBypassesFactory() {
        final EvaluationContext explicit = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.USER, "custom")
                .build();
        when(client.getBooleanValue(eq("checkout.v2"), eq(false), eq(explicit))).thenReturn(true);

        assertTrue(service.getBooleanValue("checkout.v2", false, explicit));

        verify(client).getBooleanValue("checkout.v2", false, explicit);
        verify(evaluationContextFactory, org.mockito.Mockito.never()).createContext();
    }

    @Test
    public void nullFactoryFallsBackToEmptyContext() {
        service.setEvaluationContextFactory(null);
        when(client.getStringValue(eq("banner"), eq("x"), any(EvaluationContext.class))).thenReturn("ok");

        service.getStringValue("banner", "x");

        verify(client).getStringValue(eq("banner"), eq("x"), eq(ImmutableContext.EMPTY));
    }

    @Test
    public void objectNoArgUsesFactoryContext() {
        final EvaluationContext sessionContext = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.SITE, "electronics")
                .build();
        final Value defaultValue = new Value();
        final Value resolved = new Value("promo");
        when(evaluationContextFactory.createContext()).thenReturn(sessionContext);
        when(client.getObjectValue(eq("promo.config"), eq(defaultValue), eq(sessionContext))).thenReturn(resolved);

        assertEquals(resolved, service.getObjectValue("promo.config", defaultValue));

        verify(evaluationContextFactory).createContext();
        verify(client).getObjectValue("promo.config", defaultValue, sessionContext);
    }

    @Test
    public void objectExplicitContextBypassesFactory() {
        final EvaluationContext explicit = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.USER, "custom")
                .build();
        final Value defaultValue = new Value();
        final Value resolved = new Value("ok");
        when(client.getObjectValue(eq("promo.config"), eq(defaultValue), eq(explicit))).thenReturn(resolved);

        assertEquals(resolved, service.getObjectValue("promo.config", defaultValue, explicit));

        verify(client).getObjectValue("promo.config", defaultValue, explicit);
        verify(evaluationContextFactory, org.mockito.Mockito.never()).createContext();
    }
}
