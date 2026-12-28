---
type: Policy
description: Decisions evident from the repository code and AGENTS.md.
tags: [decisions]
generated: { by: "omp/sap-aic/gpt-6-astra", at: "2026-12-28T09:55:02Z" }
---

# Decisions

- All Android targets stay in this one repository and submodule.
- Native Chrome hooks are pinned to Chrome 153.0.8010.53 / 801005304 / ARM64; unsupported targets are rejected.
- A userscript test does not prove APK compatibility, sign-in or sync parity.
- Upstream bundles are subtreed under `upstream/`, with conflict resolution in our patch layer.
- JDK 21 exactly is required by the Morphe Gradle plugin.
- The 2026-12-10 cleanup removed the old `dev` prerelease branch, its main-to-dev
  backmerge plugin and the dev-to-main PR workflow. semantic-release releases
  from `main` only, and Dependabot targets the default branch.
- Default branch is `main`; keep its history linear. Short-lived PR-topic branches may prepare a PR before it is open. This does not authorize publishing, worktrees, or switching a shared checkout with unrelated work.
- The CI `morphe-cli` jar is pinned to v1.10.0, the last headless CLI release; upstream
  renamed the repo to `morphe-desktop` at v1.11.0.
