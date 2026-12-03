"""Bounded native ARM64 capability probe; never installs Chrome or uses accounts.

A successful probe means the environment was measured, not APK acceptance.
Only public-repository standard GitHub runners are selected by the workflow.
"""
import argparse
import json
import os
import platform
import shutil
import subprocess
import time
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    result = {
        "host_os": platform.system(),
        "host_arch": platform.machine(),
        "target": "Chrome 153.0.8010.53 / 801005304 / arm64-v8a",
        "apk_acceptance": "not_run",
        "status": "blocked",
        "checks": {},
    }

    def run(name, command, timeout=60, stdin=None):
        try:
            proc = subprocess.run(command, input=stdin, text=True,
                                  stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                  timeout=timeout, check=False)
            output, code = proc.stdout, proc.returncode
        except subprocess.TimeoutExpired as error:
            output = error.stdout or b""
            if isinstance(output, bytes):
                output = output.decode(errors="replace")
            output += "\nBOUNDED TIMEOUT\n"
            code = 124
        except OSError as error:
            output, code = str(error), 127
        (args.out / (name + ".txt")).write_text(output, encoding="utf-8")
        result["checks"][name] = {"exit_code": code, "command": command}
        return code, output

    def finish(reason):
        result["reason"] = reason
        (args.out / "result.json").write_text(json.dumps(result, indent=2) + "\n",
                                               encoding="utf-8")
        summary = (f"### ARM64 capability: {result['status']}\n"
                   f"Host: {result['host_os']} / {result['host_arch']}\n\n"
                   f"{reason}\n\nChrome APK acceptance: **not run**.\n")
        print(summary)
        if os.environ.get("GITHUB_STEP_SUMMARY"):
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as stream:
                stream.write(summary)

    if platform.machine().lower() not in ("arm64", "aarch64"):
        finish("Runner is not native ARM64; refusing an ABI substitution.")
        return

    if platform.system() == "Linux":
        run("cpu", ["lscpu"])
        result["kvm_device_exists"] = Path("/dev/kvm").exists()
        try:
            import fcntl
            with open("/dev/kvm", "rb+", buffering=0) as kvm:
                result["kvm_api_version"] = fcntl.ioctl(kvm.fileno(), 0xAE00, 0)
                vm = fcntl.ioctl(kvm.fileno(), 0xAE01, 0)
                os.close(vm)
                result["kvm_create_vm"] = True
        except (OSError, ValueError) as error:
            result["kvm_error"] = str(error)
            finish("Native ARM64 KVM VM creation is unavailable on this runner.")
            return
        result["status"] = "kvm_available"
        finish("KVM VM creation succeeded; an ARM64 Android runtime still needs validation.")
        return

    sdk = Path(os.environ.get("ANDROID_HOME") or
               os.environ.get("ANDROID_SDK_ROOT") or
               str(Path.home() / "Library/Android/sdk"))
    emulator = sdk / "emulator/emulator"
    adb = sdk / "platform-tools/adb"
    sdkmanager = shutil.which("sdkmanager") or str(sdk / "cmdline-tools/latest/bin/sdkmanager")
    avdmanager = shutil.which("avdmanager") or str(sdk / "cmdline-tools/latest/bin/avdmanager")
    run("hypervisor", ["sysctl", "kern.hv_support"])
    run("emulator-version", [str(emulator), "-version"])
    code, _ = run("acceleration", [str(emulator), "-accel-check"])
    if code:
        finish("Android Emulator acceleration check failed; ARM64 Android boot is blocked.")
        return

    image = "system-images;android-35;google_apis;arm64-v8a"
    code, _ = run("install-image", [sdkmanager, image], timeout=360, stdin="y\n" * 20)
    if code:
        finish("ARM64 system-image installation failed; see install-image.txt.")
        return
    name = "chrome-hosted-arm64"
    code, _ = run("create-avd", [avdmanager, "create", "avd", "--force",
                                 "--name", name, "--package", image], stdin="no\n")
    if code:
        finish("ARM64 AVD creation failed.")
        return
    with (args.out / "emulator-boot.txt").open("w", encoding="utf-8") as log:
        proc = subprocess.Popen([str(emulator), "-avd", name, "-port", "5554",
                                 "-no-window", "-no-audio", "-no-snapshot",
                                 "-gpu", "swiftshader_indirect", "-accel", "on"],
                                stdout=log, stderr=subprocess.STDOUT)
        try:
            deadline = time.monotonic() + 180
            while proc.poll() is None and time.monotonic() < deadline:
                code, boot = run("boot-completed", [str(adb), "-s", "emulator-5554",
                                                     "shell", "getprop", "sys.boot_completed"],
                                 timeout=10)
                if code == 0 and boot.strip() == "1":
                    _, abi = run("guest-abi", [str(adb), "-s", "emulator-5554",
                                                "shell", "getprop", "ro.product.cpu.abi"])
                    if abi.strip() == "arm64-v8a":
                        result["status"] = "arm64_android_booted"
                        finish("Native ARM64 Android booted. Exact Chrome APK acceptance is a separate step.")
                    else:
                        finish("Unexpected guest ABI; refusing Chrome acceptance.")
                    return
                time.sleep(5)
            finish("ARM64 Android did not boot within 180 seconds or the emulator exited.")
        finally:
            if proc.poll() is None:
                proc.terminate()
                try:
                    proc.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    proc.kill()
                    proc.wait(timeout=10)


if __name__ == "__main__":
    main()
