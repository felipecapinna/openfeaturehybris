# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- JSON object flag evaluation: config strings parse to structured OpenFeature `Value`
  (objects, arrays, nested structures, primitives) via Jackson on the platform classpath
- `OpenFeatureService.getObjectValue` overloads (session context and explicit context)
- Unit tests for JSON conversion, object provider evaluation, and service object facade

## [0.1.0] - 2026-07-23

### Added

- Drop-in SAP Commerce Cloud (Hybris) extension that wires the OpenFeature Java SDK
- Config-backed `HybrisConfigFeatureProvider` reading flags from `project.properties`,
  `local.properties`, and HAC → Configuration
- Context-aware `.when.<dimension>.<value>` overrides with precedence:
  `user`, `group`, `store`, `site`, `channel`, `currency`, `language`, `country`,
  `region`, `anonymous`
- `CommerceEvaluationContextFactory` and optional `EvaluationContextEnricher` SPI
- `OpenFeatureService` facade for boolean, string, integer, and double evaluations
- Spring beans for provider registration and provider-swap path
- Unit tests for targeting resolution, context factory, provider, and service

[0.1.0]: https://github.com/felipecapinna/openfeaturehybris/releases/tag/v0.1.0
