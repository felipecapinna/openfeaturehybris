package dev.openfeature.hybris.context;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.session.Session;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.Value;

@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class DefaultCommerceEvaluationContextFactoryTest {

    @Mock
    private UserService userService;

    @Mock
    private SessionService sessionService;

    @Mock
    private Session session;

    @Mock
    private UserModel user;

    private DefaultCommerceEvaluationContextFactory factory;

    @Before
    public void setUp() {
        factory = new DefaultCommerceEvaluationContextFactory();
        factory.setUserService(userService);
        factory.setSessionService(sessionService);
    }

    @Test
    public void anonymousUserPopulatesFlagsAndSessionTargetingKey() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.isAnonymousUser(user)).thenReturn(true);
        when(user.getUid()).thenReturn("anonymous");
        when(user.getGroups()).thenReturn(Collections.emptySet());
        when(sessionService.getCurrentSession()).thenReturn(session);
        when(session.getSessionId()).thenReturn("sess-123");

        final EvaluationContext ctx = factory.createContext();

        assertEquals("sess-123", ctx.getTargetingKey());
        assertEquals("anonymous", ctx.getValue(EvaluationContextKeys.USER).asString());
        assertTrue(ctx.getValue(EvaluationContextKeys.ANONYMOUS).asBoolean());
    }

    @Test
    public void loggedInUserIncludesSortedGroups() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.isAnonymousUser(user)).thenReturn(false);
        when(user.getUid()).thenReturn("customer@example.com");
        // Avoid mocking PrincipalGroupModel#getUid (often final in Hybris models).
        doReturn(new HashSet<>(Arrays.asList(new GroupLike("zeta"), new GroupLike("alpha")))).when(user)
                .getGroups();

        final EvaluationContext ctx = factory.createContext();

        assertEquals("customer@example.com", ctx.getTargetingKey());
        assertEquals("customer@example.com", ctx.getValue(EvaluationContextKeys.USER).asString());
        assertFalse(ctx.getValue(EvaluationContextKeys.ANONYMOUS).asBoolean());

        final List<String> groups = ctx.getValue(EvaluationContextKeys.USER_GROUPS).asList().stream()
                .map(Value::asString)
                .collect(Collectors.toList());
        assertEquals(Arrays.asList("alpha", "zeta"), groups);
    }

    @Test
    public void sessionAttributesMappedToContextKeys() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.isAnonymousUser(user)).thenReturn(false);
        when(user.getUid()).thenReturn("u1");
        when(user.getGroups()).thenReturn(Collections.emptySet());

        when(sessionService.getAttribute("currentSite")).thenReturn("electronics");
        when(sessionService.getAttribute("currentBaseStore")).thenReturn("uk");
        when(sessionService.getAttribute("channel")).thenReturn("WEB");

        final Object currency = mock(Object.class);
        // no getUid/getIsocode — ignored
        when(sessionService.getAttribute("currentCurrency")).thenReturn(currency);

        final EvaluationContext ctx = factory.createContext();

        assertEquals("electronics", ctx.getValue(EvaluationContextKeys.SITE).asString());
        assertEquals("uk", ctx.getValue(EvaluationContextKeys.STORE).asString());
        assertEquals("WEB", ctx.getValue(EvaluationContextKeys.CHANNEL).asString());
        assertNull(ctx.getValue(EvaluationContextKeys.CURRENCY));
    }

    @Test
    public void modelUidExtractedViaReflection() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.isAnonymousUser(user)).thenReturn(false);
        when(user.getUid()).thenReturn("u1");
        when(user.getGroups()).thenReturn(Collections.emptySet());

        final SiteLike site = new SiteLike("apparel-uk");
        when(sessionService.getAttribute("currentSite")).thenReturn(site);

        final EvaluationContext ctx = factory.createContext();

        assertEquals("apparel-uk", ctx.getValue(EvaluationContextKeys.SITE).asString());
    }

    @Test
    public void enrichersRunAfterDefaults() {
        when(userService.getCurrentUser()).thenReturn(user);
        when(userService.isAnonymousUser(user)).thenReturn(false);
        when(user.getUid()).thenReturn("u1");
        when(user.getGroups()).thenReturn(Collections.emptySet());

        final AtomicBoolean called = new AtomicBoolean(false);
        factory.setEnrichers(Collections.singletonList(builder -> {
            called.set(true);
            builder.put(EvaluationContextKeys.REGION, "CA");
        }));

        final EvaluationContext ctx = factory.createContext();

        assertTrue(called.get());
        assertEquals("CA", ctx.getValue(EvaluationContextKeys.REGION).asString());
    }

    @Test
    public void toContextStringSupportsIsocode() {
        final CurrencyLike currency = new CurrencyLike("USD");
        assertEquals("USD", DefaultCommerceEvaluationContextFactory.toContextString(currency));
        assertEquals("WEB", DefaultCommerceEvaluationContextFactory.toContextString(Channel.WEB));
        assertNull(DefaultCommerceEvaluationContextFactory.toContextString(new Object()));
    }

    public static final class GroupLike {
        private final String uid;

        public GroupLike(final String uid) {
            this.uid = uid;
        }

        public String getUid() {
            return uid;
        }
    }

    public static final class SiteLike {
        private final String uid;

        public SiteLike(final String uid) {
            this.uid = uid;
        }

        public String getUid() {
            return uid;
        }
    }

    public static final class CurrencyLike {
        private final String isocode;

        public CurrencyLike(final String isocode) {
            this.isocode = isocode;
        }

        public String getIsocode() {
            return isocode;
        }
    }

    private enum Channel {
        WEB
    }
}
