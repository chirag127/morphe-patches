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
