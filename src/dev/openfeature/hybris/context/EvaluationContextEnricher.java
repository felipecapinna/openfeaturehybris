package dev.openfeature.hybris.context;

/**
 * Optional SPI to append or override attributes after the default Commerce context is built.
 * Register ordered Spring beans and inject them into {@link CommerceEvaluationContextFactory}.
 */
public interface EvaluationContextEnricher {

    /**
     * Mutate {@code builder} with additional attributes (site/store from typed services, etc.).
     */
    void enrich(EvaluationContextBuilder builder);
}
