---
type: Policy
description: Decisions evident from the repository code and AGENTS.md.
tags: [decisions]
generated: {by: claude-code, at: 2026-12-07}
---

# Decisions

- All Android targets stay in this one repository and submodule.
- Native Chrome hooks are pinned to Chrome 153.0.8010.53 / 801005304 / ARM64; unsupported targets are rejected.
- A userscript test does not prove APK compatibility, sign-in or sync parity.
- Upstream bundles are subtreed under `upstream/`, with conflict resolution in our patch layer.
- JDK 21 exactly is required by the Morphe Gradle plugin.
- One branch only (2026-12-10): `main`. The old `dev` prerelease branch, its main-to-dev
  backmerge plugin and the dev-to-main PR workflow were removed. semantic-release releases
  from `main` only, and Dependabot targets the default branch.
- The CI `morphe-cli` jar is pinned to v1.10.0, the last headless CLI release; upstream
  renamed the repo to `morphe-desktop` at v1.11.0.
