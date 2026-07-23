package dev.openfeature.hybris.context;

/**
 * Standard OpenFeature evaluation-context attribute keys for SAP Commerce scenarios.
 */
public final class EvaluationContextKeys {

    /** Current user UID (also used as OpenFeature targeting key when present). */
    public static final String USER = "user";

    /** List of user-group UIDs. */
    public static final String USER_GROUPS = "userGroups";

    /** Whether the current user is anonymous. */
    public static final String ANONYMOUS = "anonymous";

    /** CMS / base site UID. */
    public static final String SITE = "site";

    /** Base store UID. */
    public static final String STORE = "store";

    /** Currency isocode. */
    public static final String CURRENCY = "currency";

    /** Language isocode. */
    public static final String LANGUAGE = "language";

    /** Touchpoint / sales channel (e.g. WEB, MOBILEAPP). */
    public static final String CHANNEL = "channel";

    /** Market / shipping country isocode. */
    public static final String COUNTRY = "country";

    /** Region / state code. */
    public static final String REGION = "region";

    private EvaluationContextKeys() {
        // utility
    }
}
