package dev.openfeature.hybris.context;

import de.hybris.platform.core.model.security.PrincipalGroupModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;

import dev.openfeature.sdk.EvaluationContext;

/**
 * Default {@link CommerceEvaluationContextFactory} using servicelayer {@link UserService} and
 * {@link SessionService}. Site/store/currency/etc. are read as session attribute values (strings
 * or models exposing {@code getUid}/{@code getIsocode}) so this extension stays free of
 * commerce-extension type dependencies.
 */
public class DefaultCommerceEvaluationContextFactory implements CommerceEvaluationContextFactory {

    private static final Logger LOG = Logger.getLogger(DefaultCommerceEvaluationContextFactory.class);

    public static final String DEFAULT_SITE_ATTR = "currentSite";
    public static final String DEFAULT_STORE_ATTR = "currentBaseStore";
    public static final String DEFAULT_CURRENCY_ATTR = "currentCurrency";
    public static final String DEFAULT_LANGUAGE_ATTR = "language";
    public static final String DEFAULT_CHANNEL_ATTR = "channel";
    public static final String DEFAULT_COUNTRY_ATTR = "country";
    public static final String DEFAULT_REGION_ATTR = "region";

    private UserService userService;
    private SessionService sessionService;
    private List<EvaluationContextEnricher> enrichers = Collections.emptyList();

    private String siteSessionAttribute = DEFAULT_SITE_ATTR;
    private String storeSessionAttribute = DEFAULT_STORE_ATTR;
    private String currencySessionAttribute = DEFAULT_CURRENCY_ATTR;
    private String languageSessionAttribute = DEFAULT_LANGUAGE_ATTR;
    private String channelSessionAttribute = DEFAULT_CHANNEL_ATTR;
    private String countrySessionAttribute = DEFAULT_COUNTRY_ATTR;
    private String regionSessionAttribute = DEFAULT_REGION_ATTR;

    public void setUserService(final UserService userService) {
        this.userService = userService;
    }

    public void setSessionService(final SessionService sessionService) {
        this.sessionService = sessionService;
    }

    public void setEnrichers(final List<EvaluationContextEnricher> enrichers) {
        this.enrichers = enrichers == null ? Collections.emptyList() : enrichers;
    }

    public void setSiteSessionAttribute(final String siteSessionAttribute) {
        this.siteSessionAttribute = siteSessionAttribute;
    }

    public void setStoreSessionAttribute(final String storeSessionAttribute) {
        this.storeSessionAttribute = storeSessionAttribute;
    }

    public void setCurrencySessionAttribute(final String currencySessionAttribute) {
        this.currencySessionAttribute = currencySessionAttribute;
    }

    public void setLanguageSessionAttribute(final String languageSessionAttribute) {
        this.languageSessionAttribute = languageSessionAttribute;
    }

    public void setChannelSessionAttribute(final String channelSessionAttribute) {
        this.channelSessionAttribute = channelSessionAttribute;
    }

    public void setCountrySessionAttribute(final String countrySessionAttribute) {
        this.countrySessionAttribute = countrySessionAttribute;
    }

    public void setRegionSessionAttribute(final String regionSessionAttribute) {
        this.regionSessionAttribute = regionSessionAttribute;
    }

    @Override
    public EvaluationContext createContext() {
        final EvaluationContextBuilder builder = new EvaluationContextBuilder();
        try {
            populateUser(builder);
            populateSessionAttributes(builder);
            for (final EvaluationContextEnricher enricher : enrichers) {
                enricher.enrich(builder);
            }
        } catch (final RuntimeException e) {
            LOG.debug("Failed to build Commerce evaluation context; returning partial context", e);
        }
        return builder.build();
    }

    private void populateUser(final EvaluationContextBuilder builder) {
        if (userService == null) {
            return;
        }
        final UserModel user = userService.getCurrentUser();
        if (user == null) {
            return;
        }
        final boolean anonymous = userService.isAnonymousUser(user);
        builder.put(EvaluationContextKeys.ANONYMOUS, anonymous);

        final String uid = user.getUid();
        if (uid != null && !uid.isEmpty()) {
            builder.put(EvaluationContextKeys.USER, uid);
            builder.targetingKey(anonymous ? resolveAnonymousTargetingKey(uid) : uid);
        } else if (anonymous) {
            builder.targetingKey(resolveAnonymousTargetingKey("anonymous"));
        }

        final List<String> groupUids = collectGroupUids(user);
        if (!groupUids.isEmpty()) {
            builder.put(EvaluationContextKeys.USER_GROUPS, groupUids);
        }
    }

    private String resolveAnonymousTargetingKey(final String fallback) {
        if (sessionService != null) {
            try {
                final String sessionId = sessionService.getCurrentSession().getSessionId();
                if (sessionId != null && !sessionId.isEmpty()) {
                    return sessionId;
                }
            } catch (final RuntimeException e) {
                LOG.debug("Could not read session id for anonymous targeting key", e);
            }
        }
        return fallback;
    }

    private List<String> collectGroupUids(final UserModel user) {
        final Set<PrincipalGroupModel> groups = user.getGroups();
        if (groups == null || groups.isEmpty()) {
            return Collections.emptyList();
        }
        final List<String> uids = new ArrayList<>(groups.size());
        for (final PrincipalGroupModel group : groups) {
            if (group != null && group.getUid() != null && !group.getUid().isEmpty()) {
                uids.add(group.getUid());
            }
        }
        Collections.sort(uids);
        return uids;
    }

    private void populateSessionAttributes(final EvaluationContextBuilder builder) {
        if (sessionService == null) {
            return;
        }
        putSessionString(builder, EvaluationContextKeys.SITE, siteSessionAttribute);
        putSessionString(builder, EvaluationContextKeys.STORE, storeSessionAttribute);
        putSessionString(builder, EvaluationContextKeys.CURRENCY, currencySessionAttribute);
        putSessionString(builder, EvaluationContextKeys.LANGUAGE, languageSessionAttribute);
        putSessionString(builder, EvaluationContextKeys.CHANNEL, channelSessionAttribute);
        putSessionString(builder, EvaluationContextKeys.COUNTRY, countrySessionAttribute);
        putSessionString(builder, EvaluationContextKeys.REGION, regionSessionAttribute);
    }

    private void putSessionString(final EvaluationContextBuilder builder, final String contextKey,
            final String sessionAttribute) {
        if (sessionAttribute == null || sessionAttribute.isEmpty()) {
            return;
        }
        final Object value = sessionService.getAttribute(sessionAttribute);
        final String asString = toContextString(value);
        if (asString != null && !asString.isEmpty()) {
            builder.put(contextKey, asString);
        }
    }

    /**
     * Converts session values to strings without depending on commerce model types.
     */
    static String toContextString(final Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof CharSequence) {
            return value.toString();
        }
        if (value instanceof Enum) {
            return ((Enum<?>) value).name();
        }
        final String uid = invokeStringGetter(value, "getUid");
        if (uid != null) {
            return uid;
        }
        final String isocode = invokeStringGetter(value, "getIsocode");
        if (isocode != null) {
            return isocode;
        }
        if (value instanceof Boolean || value instanceof Number || value instanceof Character) {
            return value.toString();
        }
        return null;
    }

    private static String invokeStringGetter(final Object target, final String methodName) {
        try {
            final Method method = target.getClass().getMethod(methodName);
            final Object result = method.invoke(target);
            return result == null ? null : result.toString();
        } catch (final ReflectiveOperationException e) {
            return null;
        }
    }
}
