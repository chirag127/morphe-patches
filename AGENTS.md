# Agent instructions

Repository knowledge is maintained in centralized workspace OKF (`C:/ws/`C:/ws/okf/projects/morphe-patches.md`projects/morphe-patches.md`).
Read the repository README and relevant sources before changing code. Keep documentation local to this repository. Registration in the workspace does not require building or executing patches.

All Android targets belong to this one repository and workspace submodule. Chrome
cosmetic additions live in `chrome/`; run its browser tests with `npm test` there.
Read `docs/chrome-research.md` before changing Chrome integration. A userscript
test does not establish APK compatibility, native sign-in, or sync parity. Keep
native hooks exact-version checked and reject unsupported targets explicitly.
