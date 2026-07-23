#!/usr/bin/env bash
# Copyright 2026 Felipe Pinna
# Licensed under the Apache License, Version 2.0
#
# Repository hygiene checks that do not require SAP Commerce binaries.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

ok() {
  echo "OK: $*"
}

echo "== openfeaturehybris public repository checks =="

# Required public files
REQUIRED_FILES=(
  LICENSE
  NOTICE
  README.md
  CHANGELOG.md
  CONTRIBUTING.md
  CODE_OF_CONDUCT.md
  SECURITY.md
  SUPPORT.md
  llms.txt
  ROADMAP.md
  extensioninfo.xml
  external-dependencies.xml
  build.xml
  .gitignore
  .github/workflows/public-checks.yml
  .github/PULL_REQUEST_TEMPLATE.md
  .github/ISSUE_TEMPLATE/bug_report.md
  .github/ISSUE_TEMPLATE/feature_request.md
)

for f in "${REQUIRED_FILES[@]}"; do
  [[ -f "$f" ]] || fail "missing required file: $f"
done
ok "required files present"

# Must not ship local platform path or SAP schema copies
FORBIDDEN_PATHS=(
  platformhome.properties
  extensioninfo.xsd
  resources/items.xsd
)
for f in "${FORBIDDEN_PATHS[@]}"; do
  if [[ -e "$f" ]] && git ls-files --error-unmatch "$f" >/dev/null 2>&1; then
    fail "tracked forbidden path: $f"
  fi
done
# Also fail if XSDs exist on disk in the tree (should be deleted)
[[ ! -f extensioninfo.xsd ]] || fail "extensioninfo.xsd should not exist in the tree"
[[ ! -f resources/items.xsd ]] || fail "resources/items.xsd should not exist in the tree"
ok "forbidden proprietary / local path artifacts absent"

# .gitignore must cover platformhome.properties
grep -q '^platformhome.properties$' .gitignore \
  || fail ".gitignore must ignore platformhome.properties"
ok ".gitignore covers platformhome.properties"

# LICENSE copyright filled in
grep -q 'Copyright 2026 Felipe Pinna' LICENSE \
  || fail "LICENSE must contain filled copyright for Felipe Pinna"
! grep -q '\[yyyy\]' LICENSE || fail "LICENSE still contains placeholder [yyyy]"
ok "LICENSE copyright filled"

# Version alignment
EXT_VERSION="$(python3 - <<'PY'
import xml.etree.ElementTree as ET
root = ET.parse("extensioninfo.xml").getroot()
ext = root.find("extension")
print(ext.get("version") if ext is not None else "")
PY
)"
DEP_VERSION="$(python3 - <<'PY'
import xml.etree.ElementTree as ET
ns = {"m": "http://maven.apache.org/POM/4.0.0"}
root = ET.parse("external-dependencies.xml").getroot()
# Handle default Maven namespace
ver = root.find("m:version", ns)
if ver is None:
    ver = root.find("version")
print(ver.text.strip() if ver is not None and ver.text else "")
PY
)"
[[ "$EXT_VERSION" == "0.1.0" ]] || fail "extensioninfo.xml version expected 0.1.0, got: $EXT_VERSION"
[[ "$DEP_VERSION" == "0.1.0" ]] || fail "external-dependencies.xml version expected 0.1.0, got: $DEP_VERSION"
! grep -q 'SNAPSHOT' external-dependencies.xml || fail "release version must not be SNAPSHOT"
ok "versions aligned at 0.1.0"

# build.xml must be project-authored (no SAP SE copyright block)
! grep -q 'SAP SE or an SAP affiliate company' build.xml \
  || fail "build.xml still contains SAP SE copyright boilerplate"
grep -q 'Copyright 2026 Felipe Pinna' build.xml \
  || fail "build.xml must carry project copyright"
ok "build.xml is project-authored"

# Schema location references to removed XSDs should be gone
if grep -R -n 'extensioninfo.xsd\|items.xsd' --include='*.xml' . >/dev/null 2>&1; then
  fail "XML still references removed XSD files"
fi
ok "no XML references to removed XSDs"

# Secret / private path heuristics on tracked files
if git grep -I -nE \
  'BEGIN (RSA |OPENSSH |EC )?PRIVATE KEY|password\s*=\s*[^#\s]|api[_-]?key\s*=\s*[^#\s]|felipe\.pinna\.ext@bayer\.com|/Users/felipepinna/Projects/gc-commerce-cloud' \
  -- . ':(exclude)scripts/verify-public-repo.sh' >/dev/null 2>&1; then
  git grep -I -nE \
    'BEGIN (RSA |OPENSSH |EC )?PRIVATE KEY|password\s*=\s*[^#\s]|api[_-]?key\s*=\s*[^#\s]|felipe\.pinna\.ext@bayer\.com|/Users/felipepinna/Projects/gc-commerce-cloud' \
    -- . ':(exclude)scripts/verify-public-repo.sh' || true
  fail "possible secret or private employer/path reference in tracked files"
fi
ok "no obvious secrets or private employer paths in tracked files"

# XML well-formedness (extension / spring / items / deps)
XML_FILES=(
  extensioninfo.xml
  external-dependencies.xml
  resources/openfeaturehybris-spring.xml
  resources/openfeaturehybris-items.xml
  build.xml
  buildcallbacks.xml
)
for f in "${XML_FILES[@]}"; do
  if command -v xmllint >/dev/null 2>&1; then
    xmllint --noout "$f" || fail "xmllint failed: $f"
  else
    # Minimal fallback: ensure file parses as XML via Python
    python3 - "$f" <<'PY' || fail "XML parse failed: $f"
import sys, xml.etree.ElementTree as ET
ET.parse(sys.argv[1])
PY
  fi
done
ok "XML files parse"

# Markdown files non-empty
for f in README.md CONTRIBUTING.md SECURITY.md CHANGELOG.md CODE_OF_CONDUCT.md SUPPORT.md ROADMAP.md llms.txt; do
  [[ -s "$f" ]] || fail "empty file: $f"
done
ok "markdown / docs non-empty"

# Workflow must not attempt to download SAP Commerce
if grep -R -nE 'hybris.*(download|nexus|maven\.sap)|softwarecenter|commerce-suite' \
  .github/workflows >/dev/null 2>&1; then
  fail "workflow appears to download SAP Commerce artifacts"
fi
ok "workflows do not fetch SAP Commerce"

echo
echo "All public repository checks passed."
echo "Note: Hybris compile/unit tests require a local SAP Commerce platform and are not run here."
