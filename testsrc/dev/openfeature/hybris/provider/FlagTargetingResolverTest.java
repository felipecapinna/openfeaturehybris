package dev.openfeature.hybris.provider;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.configuration.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import de.hybris.bootstrap.annotations.UnitTest;

import dev.openfeature.hybris.context.EvaluationContextBuilder;
import dev.openfeature.hybris.context.EvaluationContextKeys;
import dev.openfeature.hybris.provider.FlagTargetingResolver.ResolvedFlagValue;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.Value;

@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class FlagTargetingResolverTest {

    private static final String PREFIX = "openfeature.flag.";
    private static final String FLAG = "checkout.v2";
    private static final String GLOBAL = PREFIX + FLAG;

    @Mock
    private Configuration configuration;

    private FlagTargetingResolver resolver;

    @Before
    public void setUp() {
        resolver = new FlagTargetingResolver();
    }

    @Test
    public void emptyContextReturnsGlobal() {
        stubProperty(GLOBAL, "false");

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ImmutableContext.EMPTY);

        assertTrue(resolved.isPresent());
        assertEquals("false", resolved.getRaw());
        assertFalse(resolved.isTargetingMatch());
    }

    @Test
    public void nullContextReturnsGlobal() {
        stubProperty(GLOBAL, "true");

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, null);

        assertEquals("true", resolved.getRaw());
        assertFalse(resolved.isTargetingMatch());
    }

    @Test
    public void missingFlagReturnsNotFound() {
        when(configuration.containsKey(GLOBAL)).thenReturn(false);

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ImmutableContext.EMPTY);

        assertFalse(resolved.isPresent());
        assertNull(resolved.getRaw());
    }

    @Test
    public void siteOverrideWinsOverGlobal() {
        stubProperty(GLOBAL, "false");
        stubProperty(GLOBAL + ".when.site.electronics", "true");

        final EvaluationContext ctx = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.SITE, "electronics")
                .build();

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("true", resolved.getRaw());
        assertTrue(resolved.isTargetingMatch());
    }

    @Test
    public void userTakesPrecedenceOverSite() {
        stubProperty(GLOBAL, "false");
        stubProperty(GLOBAL + ".when.site.electronics", "true");
        stubProperty(GLOBAL + ".when.user.vip@example.com", "false");

        final EvaluationContext ctx = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.USER, "vip@example.com")
                .put(EvaluationContextKeys.SITE, "electronics")
                .build();

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("false", resolved.getRaw());
        assertTrue(resolved.isTargetingMatch());
    }

    @Test
    public void targetingKeyUsedWhenUserAbsent() {
        stubProperty(GLOBAL, "false");
        stubProperty(GLOBAL + ".when.user.session-1", "true");

        final EvaluationContext ctx = new ImmutableContext("session-1");

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("true", resolved.getRaw());
        assertTrue(resolved.isTargetingMatch());
    }

    @Test
    public void groupMatchIsDeterministicBySortedUid() {
        stubProperty(GLOBAL, "false");
        stubProperty(GLOBAL + ".when.group.alpha", "from-alpha");
        stubProperty(GLOBAL + ".when.group.zeta", "from-zeta");

        final EvaluationContext ctx = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.USER_GROUPS, Arrays.asList("zeta", "alpha"))
                .build();

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("from-alpha", resolved.getRaw());
        assertTrue(resolved.isTargetingMatch());
    }

    @Test
    public void storeAndChannelAndAnonymousOverrides() {
        stubProperty(GLOBAL, "default");
        stubProperty(GLOBAL + ".when.store.uk", "store-uk");
        stubProperty(GLOBAL + ".when.channel.MOBILEAPP", "mobile");
        stubProperty(GLOBAL + ".when.anonymous.true", "guest");

        assertEquals("store-uk", resolver.resolve(configuration, PREFIX, FLAG,
                new EvaluationContextBuilder().put(EvaluationContextKeys.STORE, "uk").build()).getRaw());

        assertEquals("mobile", resolver.resolve(configuration, PREFIX, FLAG,
                new EvaluationContextBuilder().put(EvaluationContextKeys.CHANNEL, "MOBILEAPP").build()).getRaw());

        assertEquals("guest", resolver.resolve(configuration, PREFIX, FLAG,
                new EvaluationContextBuilder().put(EvaluationContextKeys.ANONYMOUS, true).build()).getRaw());
    }

    @Test
    public void noMatchingOverrideFallsBackToGlobal() {
        stubProperty(GLOBAL, "global");
        stubProperty(GLOBAL + ".when.site.electronics", "site");

        final EvaluationContext ctx = new EvaluationContextBuilder()
                .put(EvaluationContextKeys.SITE, "apparel")
                .build();

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("global", resolved.getRaw());
        assertFalse(resolved.isTargetingMatch());
    }

    @Test
    public void singleStringUserGroupsSupported() {
        stubProperty(GLOBAL, "false");
        stubProperty(GLOBAL + ".when.group.vipcustomers", "true");

        final Map<String, Value> attrs = new HashMap<>();
        attrs.put(EvaluationContextKeys.USER_GROUPS, new Value("vipcustomers"));
        final EvaluationContext ctx = new ImmutableContext(attrs);

        final ResolvedFlagValue resolved = resolver.resolve(configuration, PREFIX, FLAG, ctx);

        assertEquals("true", resolved.getRaw());
        assertTrue(resolved.isTargetingMatch());
    }

    private void stubProperty(final String key, final String value) {
        when(configuration.containsKey(key)).thenReturn(true);
        when(configuration.getString(key)).thenReturn(value);
    }
}
