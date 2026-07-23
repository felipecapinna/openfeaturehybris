package dev.openfeature.hybris.context;

import dev.openfeature.sdk.EvaluationContext;

/**
 * Builds an OpenFeature {@link EvaluationContext} from the current Commerce session / user.
 */
public interface CommerceEvaluationContextFactory {

    /**
     * @return context for the current request/session; never {@code null} (may be empty)
     */
    EvaluationContext createContext();
}
