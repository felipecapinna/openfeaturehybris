# OpenFeature for SAP Commerce Cloud (Hybris)

**openfeaturehybris** is a drop-in custom extension that adds [OpenFeature](https://openfeature.dev)-compatible **feature flags / feature toggles** to [SAP Commerce Cloud](https://www.sap.com/products/crm/e-commerce-platforms.html) (Hybris / CCV2).

It wires the [OpenFeature Java SDK](https://openfeature.dev/docs/reference/sdks/server/java) into the platform and evaluates flags from Hybris configuration (`project.properties`, `local.properties`, HAC → Configuration) with optional session-aware targeting. Application code uses Spring beans and the servicelayer — no storefront, OCC, or customer-specific dependencies.

> **Status:** early `v0.1.0` — config-backed provider only. Suitable for platform extension authors who need vendor-neutral flags inside Commerce. See [ROADMAP.md](ROADMAP.md) for planned work.

## Who is this for?

- SAP Commerce / Hybris **backend** developers working with the servicelayer, Spring, and `ConfigurationService`
- Teams that want OpenFeature call sites now and the option to swap to flagd, LaunchDarkly, Unleash, etc. later

**Not in scope for v1:** Spartacus/OCC adapters, Backoffice flag UI, remote SaaS providers out of the box.

## Features

- Config-backed flags via `openfeature.flag.<key>=...`
- Context overrides: `openfeature.flag.<key>.when.<dimension>.<value>=...`
- Session/user evaluation context (site, store, groups, anonymous, …)
- `OpenFeatureService` facade for boolean / string / int / double / object (JSON)
- Direct access to `OpenFeatureAPI` / OpenFeature `Client`
- Provider swap path without changing application call sites

## Requirements

| Component | Notes |
|-----------|--------|
| SAP Commerce Cloud | Working platform build. **Verified against 2211.43** (CCV2-style layout). Aimed at modern 2211-style platforms. **You must supply your own licensed Commerce install** — this repo does not bundle SAP binaries. |
| Java | Version required by your Commerce release |
| OpenFeature Java SDK | `1.21.0` (resolved via `external-dependencies.xml`) |
| Extension version | `0.1.0` |

## Install

Primary distribution is **source**: clone or copy this extension into your Commerce custom tree.

1. Place the extension under your custom extensions directory:

   ```text
   <HYBRIS_HOME>/bin/custom/openfeaturehybris
   ```

2. Register it in `localextensions.xml`:

   ```xml
   <extension name="openfeaturehybris"/>
   ```

   If your layout does not auto-discover `bin/custom`, set `path` / `autoload` according to your Commerce docs.

3. Build from the platform:

   ```bash
   cd <HYBRIS_HOME>/bin/platform
   . ./setantenv.sh   # or setantenv.bat on Windows
   ant clean all
   ```

   Maven resolves `dev.openfeature:sdk` into the extension `lib/` because `usemaven="true"` and dependencies are declared in [`external-dependencies.xml`](external-dependencies.xml).

4. Restart the server after adding the extension. Use `ant updatesystem` only if your process requires it for new extensions (config-only flag changes usually do not).

### Distribution model

- **Install:** copy/clone into `bin/custom` (typical for Hybris extensions)
- **Releases:** use Git tags such as `v0.1.0` (see [CHANGELOG.md](CHANGELOG.md))
- This extension is **not** published to Maven Central as a consumable JAR; the OpenFeature SDK dependency is.

## Define flags

Default key shape:

```text
openfeature.flag.<flagKey>=<value>
```

Optional **context overrides** (first matching dimension wins):

```text
openfeature.flag.<flagKey>.when.<dimension>.<value>=<value>
```

Dimensions, in precedence order: `user`, `group`, `store`, `site`, `channel`, `currency`, `language`, `country`, `region`, `anonymous`.

Examples in `local.properties` (or HAC → Platform → Configuration):

```properties
openfeature.flag.checkout.v2=false
openfeature.flag.checkout.v2.when.site.electronics=true
openfeature.flag.checkout.v2.when.group.vipcustomers=true
openfeature.flag.checkout.v2.when.store.uk=true
openfeature.flag.banner.text=Welcome
openfeature.flag.retry.count=3
openfeature.flag.timeout.seconds=1.5
openfeature.flag.promo.config={"enabled":true,"discount":10,"labels":["a","b"]}
openfeature.flag.promo.config.when.site.electronics={"enabled":true,"discount":20}
```

Object flags are JSON strings parsed into OpenFeature `Value` (maps, lists, nested structures, or primitives). Prefer HAC → Configuration for complex JSON to avoid `.properties` escaping issues.

Optional: change the prefix with `openfeature.flag.prefix` (see `project.properties`).

## Use in code

### `OpenFeatureService` (recommended)

```java
import java.util.Collections;
import java.util.Map;
import javax.annotation.Resource;
import dev.openfeature.hybris.service.OpenFeatureService;
import dev.openfeature.sdk.Structure;
import dev.openfeature.sdk.Value;

@Resource
private OpenFeatureService openFeatureService;

public void placeOrder() {
    // Uses current session/user context from CommerceEvaluationContextFactory
    if (openFeatureService.getBooleanValue("checkout.v2", false)) {
        // new path
    } else {
        // legacy path
    }

    String banner = openFeatureService.getStringValue("banner.text", "Welcome");
    int retries = openFeatureService.getIntegerValue("retry.count", 3);
    double timeout = openFeatureService.getDoubleValue("timeout.seconds", 1.0);

    Value defaultPromo = new Value(Structure.mapToStructure(Collections.singletonMap("enabled", false)));
    Value promo = openFeatureService.getObjectValue("promo.config", defaultPromo);
    Map<String, Object> promoMap = promo.asStructure().asObjectMap();
}
```

### OpenFeature `Client` directly

```java
import javax.annotation.Resource;
import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.OpenFeatureAPI;

@Resource
private OpenFeatureAPI openFeatureAPI;

public void example() {
    Client client = openFeatureAPI.getClient();
    String banner = client.getStringValue("banner.text", "Welcome");
}
```

### Evaluation context

No-arg service methods build context from the current Commerce session via `commerceEvaluationContextFactory`:

| Attribute | Key | Typical source |
|-----------|-----|----------------|
| Targeting key | OpenFeature `targetingKey` | user UID (or session id when anonymous) |
| User | `user` | current user UID |
| User groups | `userGroups` | current user group UIDs |
| Anonymous | `anonymous` | `UserService.isAnonymousUser` |
| Site | `site` | session `currentSite` (configurable) |
| Store | `store` | session `currentBaseStore` |
| Currency | `currency` | session `currentCurrency` |
| Language | `language` | session `language` |
| Channel | `channel` | session `channel` |
| Country / region | `country` / `region` | session attrs |

Site/store/currency values may be strings or models exposing `getUid()` / `getIsocode()` — no `basecommerce` dependency is required.

Pass an explicit `EvaluationContext` to bypass the factory:

```java
import java.util.Arrays;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.hybris.context.EvaluationContextBuilder;
import dev.openfeature.hybris.context.EvaluationContextKeys;

EvaluationContext ctx = new EvaluationContextBuilder()
        .put(EvaluationContextKeys.SITE, "electronics")
        .put(EvaluationContextKeys.USER_GROUPS, Arrays.asList("vipcustomers"))
        .build();

boolean enabled = openFeatureService.getBooleanValue("checkout.v2", false, ctx);
```

### Register context enrichers

Override `defaultCommerceEvaluationContextFactory` in a project Spring XML and inject enrichers:

```xml
<bean id="defaultCommerceEvaluationContextFactory"
      class="dev.openfeature.hybris.context.DefaultCommerceEvaluationContextFactory"
      parent="...">  <!-- or redefine properties as in openfeaturehybris-spring.xml -->
    <property name="enrichers">
        <list>
            <ref bean="myCustomEvaluationContextEnricher"/>
        </list>
    </property>
</bean>
```

Implement `dev.openfeature.hybris.context.EvaluationContextEnricher` in your extension.

## Architecture

```text
Your extension  →  OpenFeatureService  →  OpenFeature Client
        │                                       ↓
        └── CommerceEvaluationContextFactory   HybrisConfigFeatureProvider
                    (session / user)                    ↓
                                              FlagTargetingResolver
                                                        ↓
                                               ConfigurationService
```

| Outcome | Reason |
|---------|--------|
| Global property hit | `STATIC` |
| `.when.*` override hit | `TARGETING_MATCH` |
| Missing flag | default + `FLAG_NOT_FOUND` |
| Unparsable type | default + `TYPE_MISMATCH` |

## Swap providers later

v1 ships only the Hybris config provider. To use flagd, LaunchDarkly, Unleash, etc.:

1. Add the provider JAR (Maven dependency or `lib/`).
2. Override the Spring wiring — for example point `openFeatureHybrisSystemSetup` at your provider:

```xml
<bean id="defaultOpenFeatureHybrisSystemSetup"
      class="dev.openfeature.hybris.setup.OpenFeatureHybrisSystemSetup"
      init-method="initialize">
    <property name="featureProvider" ref="myRemoteFeatureProvider"/>
</bean>
```

Or replace the `hybrisConfigFeatureProvider` bean with your `FeatureProvider` implementation.

Application call sites that use `openFeatureService` stay unchanged. Targeting rules above apply only to the Hybris config provider; remote providers use their own targeting.

## Testing (local platform)

Unit tests live under `testsrc/` and require a Commerce platform (they use Hybris test annotations). From the **platform** directory after the extension is registered:

```bash
cd <HYBRIS_HOME>/bin/platform
. ./setantenv.sh
ant unittests -Dtestclasses.extensions=openfeaturehybris
# or from the extension directory when platformhome.properties is present:
# ant unittests
```

GitHub-hosted CI cannot run these tests (SAP Commerce is proprietary). Public CI only validates docs, XML, secrets hygiene, and repository layout — see [CONTRIBUTING.md](CONTRIBUTING.md).

## Troubleshooting

| Symptom | Check |
|---------|--------|
| Flag always returns default | Property name and `openfeature.flag.prefix`; HAC / `local.properties` reload |
| Object flag returns default with type mismatch | Valid JSON in the property value; prefer HAC for complex payloads |
| Context override ignored | Dimension spelling and precedence; session attribute names in `project.properties` |
| `openFeatureService` null / not ready | Extension registered; bean depends on `openFeatureHybrisSystemSetup` init |
| SDK classes missing | `usemaven="true"` and `ant clean all` so `lib/` receives `dev.openfeature:sdk` |

## Layout

```text
openfeaturehybris/
  extensioninfo.xml
  project.properties
  external-dependencies.xml
  resources/
    openfeaturehybris-spring.xml
    openfeaturehybris-items.xml
  src/dev/openfeature/hybris/
    context/          # keys, builder, session factory, enricher SPI
    provider/         # HybrisConfigFeatureProvider, FlagTargetingResolver, JsonToValueConverter
    service/OpenFeatureService.java
    service/impl/DefaultOpenFeatureService.java
    setup/OpenFeatureHybrisSystemSetup.java
  testsrc/...
```

**Naming note:** Prefer `OpenFeatureHybrisConstants` in application code. `OpenfeaturehybrisConstants` is the platform-generated constants class.

## Community & security

- Contributing: [CONTRIBUTING.md](CONTRIBUTING.md)
- Code of conduct: [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)
- Security: [SECURITY.md](SECURITY.md)
- Support: [SUPPORT.md](SUPPORT.md)
- Roadmap: [ROADMAP.md](ROADMAP.md)
- Changelog: [CHANGELOG.md](CHANGELOG.md)

## Keywords

OpenFeature, feature flags, feature toggles, SAP Commerce, SAP Commerce Cloud, Hybris, CCV2, Java, Spring, servicelayer, ConfigurationService, HAC, provider swap.

## License

Apache License 2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

SAP, SAP Commerce, SAP Commerce Cloud, and Hybris are trademarks of SAP SE or its affiliates. OpenFeature is a trademark of its respective owners. This project is independent and not affiliated with or endorsed by SAP SE or the OpenFeature project unless listed by them.
