# Chrome testing on free hosted ARM64 runners

## Result

Tested December 3, 2026 in the public `chirag127/morphe-patches` repository.
The bounded capability probe completed on both standard GitHub-hosted ARM64
runners, but **neither provided a working Android runtime**. Chrome APK
acceptance remains blocked. No APK was uploaded or installed, and no Google
account, sign-in, or sync test was performed.

- [Probe run 47060158500](https://github.com/chirag127/morphe-patches/actions/runs/47060158500)
- Tested source: commit `762e620`
- Exact intended target: **Chrome 153.0.8010.53 / version code 801005304 / arm64-v8a**

| Standard runner | Observed result | Acceptance consequence |
| --- | --- | --- |
| `ubuntu-24.04-arm` | Host reported Linux / `aarch64`. `/dev/kvm` did not exist; opening it failed with `ENOENT`. | Native ARM64 KVM VM creation was unavailable. No Android guest was launched. |
| `macos-15` | Host reported Darwin / `arm64`. Emulator 37.3.10 passed `-accel-check`. The API 35 Google APIs ARM64 image installed and its AVD was created, but actual startup reported `HVF error: HV_UNSUPPORTED` and `failed to initialize HVF: Invalid argument`. | The emulator exited before Android boot completed. The acceleration check alone was insufficient. |

The Actions jobs are green because the **measurement completed successfully**.
Both uploaded `result.json` files explicitly record `status: blocked` and
`apk_acceptance: not_run`. A green capability probe is not an APK acceptance
result. These measurements establish the limitation of the tested runner
configurations, not the impossibility of every hosted ARM64 execution method.

## Workflow and evidence

The manually dispatched workflow is
[`chrome-hosted-probe.yml`](../.github/workflows/chrome-hosted-probe.yml); its
standard-library implementation is
[`hosted_probe.py`](../chrome/android/hosted_probe.py).

```sh
gh workflow run chrome-hosted-probe.yml --ref main
# Use the run ID returned by the dispatch command:
gh run watch RUN_ID --compact --exit-status --interval 30
gh run download RUN_ID --dir hosted-evidence
```

The workflow selects only the two standard runner labels above and skips private
repositories. GitHub documents standard hosted runners as free and unlimited
for public repositories. No larger runner, paid service, billing configuration,
account credential, or self-hosted machine is required. Each job has a
15-minute limit; system-image installation has a six-minute limit and Android
boot has a three-minute limit. The emulator is terminated after measurement.

Artifacts `chrome-hosted-ubuntu-24.04-arm` and `chrome-hosted-macos-15` retain
the structured result and individual command logs for 14 days. The macOS
artifact includes `acceleration.txt`, `install-image.txt`, `create-avd.txt`,
and `emulator-boot.txt`; Linux includes `cpu.txt`. This document preserves the
principal findings after artifact expiration.

The [committed evidence](../chrome/android/evidence/2026-12-03-hosted/)
preserves both structured results and the macOS hypervisor error after the
Actions artifacts expire. Neither result contains an APK acceptance pass.

## Official documentation reviewed

- [GitHub-hosted runners reference](https://docs.github.com/en/actions/reference/runners/github-hosted-runners):
  standard public-repository runner pricing, ARM64 labels, and the documented
  lack of nested virtualization on ARM64 macOS runners.
- [macOS 15 ARM64 runner image inventory](https://github.com/actions/runner-images/blob/main/images/macos/macos-15-arm64-Readme.md):
  Android SDK tools and emulator availability. Installed tools do not imply
  that the underlying hypervisor can create an Android VM.
- [Android Emulator hardware acceleration](https://developer.android.com/studio/run/emulator-acceleration):
  host hypervisor requirements and emulator acceleration checks. The actual
  startup probe is necessary to verify those requirements on a hosted VM.

## Remaining exact-APK acceptance

A supported ARM64 Android device or a hosted runtime that demonstrably boots
ARM64 Android is still needed to install the exact stock and patched APKs,
exercise navigation and the integrated cleanup, and compare crashes against
the stock control. The existing Windows translation failures are recorded in
[the Android acceptance report](chrome-android-acceptance.md).

Software-only emulation and other hosted providers were not validated in this
probe. An x86 Chrome build, desktop Chromium, or WebView test cannot substitute
for acceptance of this exact ARM64 Chrome target. Account testing remains
outside this testing lane.

## Hire me

I am Chirag Singhal, a software engineer at TCS in India. I build free, open APIs, MCP servers and browser extensions at [oriz.in](https://oriz.in). I am available for hire.

- Email: <chirag@oriz.in>
- Resume: [me.oriz.in/resume](https://me.oriz.in/resume)
- Portfolio: [me.oriz.in](https://me.oriz.in)
- LinkedIn: [linkedin.com/in/chirag127](https://www.linkedin.com/in/chirag127/)
- GitHub: [github.com/chirag127](https://github.com/chirag127)

<details>
<summary>More links</summary>

- Open source work: [me.oriz.in/work/open-source](https://me.oriz.in/work/open-source)
- npm packages: [npmjs.com/~chirag127](https://www.npmjs.com/~chirag127)
- X: [x.com/singhal127](https://x.com/singhal127)
- YouTube: [youtube.com/@ChiragSinghal127](https://www.youtube.com/@ChiragSinghal127)
- Sponsor my work: [GitHub Sponsors](https://github.com/sponsors/chirag127) or [Buy me a coffee](https://buymeacoffee.com/chirag127)

</details>
