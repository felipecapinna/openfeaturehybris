package dev.openfeature.hybris.context;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import de.hybris.bootstrap.annotations.UnitTest;

import dev.openfeature.sdk.EvaluationContext;

@UnitTest
public class EvaluationContextBuilderTest {

    @Test
    public void buildsTargetingKeyAndAttributes() {
        final EvaluationContext ctx = new EvaluationContextBuilder()
                .targetingKey("u1")
                .put(EvaluationContextKeys.SITE, "electronics")
                .put(EvaluationContextKeys.ANONYMOUS, false)
                .put(EvaluationContextKeys.USER_GROUPS, Arrays.asList("vip", "employees"))
                .build();

        assertEquals("u1", ctx.getTargetingKey());
        assertEquals("electronics", ctx.getValue(EvaluationContextKeys.SITE).asString());
        assertFalse(ctx.getValue(EvaluationContextKeys.ANONYMOUS).asBoolean());
        assertEquals(2, ctx.getValue(EvaluationContextKeys.USER_GROUPS).asList().size());
    }

    @Test
    public void putAllAcceptsPlainMap() {
        final Map<String, Object> attrs = new HashMap<>();
        attrs.put(EvaluationContextKeys.STORE, "uk");
        attrs.put(EvaluationContextKeys.USER_GROUPS, Collections.singletonList("customergroup"));

        final EvaluationContext ctx = new EvaluationContextBuilder().putAll(attrs).build();

        assertEquals("uk", ctx.getValue(EvaluationContextKeys.STORE).asString());
        assertEquals("customergroup", ctx.getValue(EvaluationContextKeys.USER_GROUPS).asList().get(0).asString());
    }
}
