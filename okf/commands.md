---
type: Reference
description: Build, test and check commands for this repository.
tags: [commands, gradle, node]
generated: {by: claude-code, at: 2026-12-07}
---

# Commands

- `./gradlew :patches:buildAndroid`: builds `patches/build/libs/patches-<version>.mpp`. Needs JDK 21 and `GITHUB_TOKEN` with `read:packages`. Healthy output ends with `BUILD SUCCESSFUL`. [GUESS] not run here.
- `./gradlew test`: no `src/test` exists under `patches/` or `extensions/`, so it runs no tests there (`upstream/` not checked). Not run here.
- `npm install` (root): installs semantic-release tooling only.
- `cd chrome && npm run check`: syntax check of the userscript. Verified 2026-12-07; healthy output prints the `node --check dns-ad-cleanup.user.js` line with no error.
- `cd chrome && npm test`: runs `node --test tests/*.test.js` with Playwright. Healthy output reports `# fail 0`. [GUESS] not run here.
