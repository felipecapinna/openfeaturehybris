# Roadmap

Evolution steps for **openfeaturehybris**, ordered by value. v1 (`0.1.0`) is config-backed flags, a thin service facade, and a clean provider swap path.

See [README.md](README.md) for current install and usage. Community packaging progress (releases, public CI hygiene, docs) is tracked here and in [CHANGELOG.md](CHANGELOG.md).

## Near-term (still config-only, raise quality)

1. **Evaluation context** — ~~Use site, user, base store, currency, or session attributes so the same flag can differ by channel/persona (context is accepted but ignored in v1).~~ **Done:** session/user context factory + `.when.<dimension>.<value>` property overrides with precedence.
2. **JSON object flags** — ~~Parse structured `Value`s instead of opaque strings in `HybrisConfigFeatureProvider`.~~ **Done:** JSON config strings parse to OpenFeature `Value` (structures/lists/primitives); `OpenFeatureService.getObjectValue` facade.
3. **Hooks / telemetry** — OpenFeature hooks for logging, metrics, or audit of evaluations (who, which flag, reason, default-vs-resolved).
4. **Broader tests** — Service-layer unit tests, type-mismatch/double/string coverage, and a thin integration test against `ConfigurationService`.
5. **HAC / Backoffice UX** — List flags under `openfeature.flag.*`, show current values, maybe a “preview evaluation” with sample context.

## Mid-term (Commerce-native targeting)

6. **Type system for flags** — Optional item types (e.g. `FeatureFlag`, rules, variants) instead of only properties, with sync/cache and Backoffice editors.
7. **Targeting rules** — Percentage rollout, allow/deny lists, CMS/site filters — still vendor-neutral, implemented as a Hybris provider.
8. **OCC / storefront helpers** — Optional thin adapters (not required by core) so storefront/OCC can resolve flags with request context.
9. **Multi-provider / failover** — Primary remote provider + config fallback for local/dev and outages.

## Longer-term (ecosystem)

10. **Remote providers** — Documented Spring overrides + deps for flagd, LaunchDarkly, Unleash, Split, etc. (architecture already anticipates this).
11. **Event / cache invalidation** — Hot reload when HAC config or flag items change, without restart.
12. **Contribution packaging** — ~~Versioned releases, CI that runs unit tests outside a full platform where possible, sample extension usage, and an OpenFeature contrib path if community adoption is a goal.~~ **Partially done:** `0.1.0` metadata, public hygiene CI, community docs, and discoverability files. Still open: sample extension, platform-independent unit harness, OpenFeature ecosystem listing.

## Suggested next move

Highest leverage next: **hooks / telemetry**, then richer targeting (percentage / allowlists) before item types or third-party providers.
