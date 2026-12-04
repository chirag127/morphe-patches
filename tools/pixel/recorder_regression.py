"""Exercise the compiled Recorder patch against an exact APK and incompatible fixtures.

Uses Java/dexlib2 from the supplied Morphe Desktop CLI and Python's standard library.
All APKs, generated classes and logs stay in a new caller-selected output directory.
Fixtures are unsigned patch inputs and must never be installed on a device.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import struct
import subprocess
import zipfile


BASELINE_SHA256 = "04846f5028667422fa175b115737065edee6a134bb25f240a7a35409de0962a0"
PATCH = "Pixel Recorder unlock (Poco F7)"
PACKAGE = "com.google.android.apps.recorder"


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def changed_version_code(data):
    """Change only the typed manifest versionCode attribute, retaining versionName."""
    data = bytearray(data)
    chunk_type, header_size, total_size = struct.unpack_from("<HHI", data)
    if chunk_type != 3 or total_size != len(data):
        raise ValueError("Expected a complete binary XML document")
    offset = header_size
    resources = []
    matches = 0
    while offset < len(data):
        kind, header, size = struct.unpack_from("<HHI", data, offset)
        if size < header or header < 8 or offset + size > len(data):
            raise ValueError("Invalid binary XML chunk")
        if kind == 0x180:  # RES_XML_RESOURCE_MAP_TYPE
            resources = list(struct.unpack_from("<" + "I" * ((size - header) // 4), data, offset + header))
        elif kind == 0x102:  # RES_XML_START_ELEMENT_TYPE
            extension = offset + header
            start, stride, count = struct.unpack_from("<HHH", data, extension + 8)
            if stride < 20 or extension + start + stride * count > offset + size:
                raise ValueError("Invalid attribute table")
            for index in range(count):
                attribute = extension + start + stride * index
                name = struct.unpack_from("<I", data, attribute + 4)[0]
                if name < len(resources) and resources[name] == 0x0101021B:
                    value = struct.unpack_from("<I", data, attribute + 16)[0]
                    if data[attribute + 15] != 0x10 or value != 11007013:
                        raise ValueError("Unexpected baseline versionCode")
                    struct.pack_into("<I", data, attribute + 16, value + 1)
                    matches += 1
        offset += size
    if matches != 1:
        raise ValueError(f"Expected one versionCode attribute, got {matches}")
    return bytes(data)


def changed_version_name(data):
    matches = 0
    for encoding in ("utf-8", "utf-16-le"):
        old = "1.1.289058594".encode(encoding)
        new = "1.1.289058595".encode(encoding)
        count = data.count(old)
        matches += count
        data = data.replace(old, new)
    if matches != 1:
        raise ValueError(f"Expected one versionName string, got {matches}")
    return data


def fixture(original, target, replacements):
    with zipfile.ZipFile(original) as source, zipfile.ZipFile(target, "x") as output:
        for info in source.infolist():
            # Repacking discards the APK signing block; discard v1 signature metadata too.
            if info.filename.upper().startswith("META-INF/"):
                continue
            output.writestr(info, replacements.get(info.filename, source.read(info.filename)))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", default="java")
    parser.add_argument("--javac", default="javac")
    parser.add_argument("--cli", type=Path, required=True)
    parser.add_argument("--bundle", type=Path, required=True)
    parser.add_argument("--original", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    for name in ("cli", "bundle", "original"):
        path = getattr(args, name).resolve(strict=True)
        if not path.is_file():
            parser.error(f"{name} must be a file")
        setattr(args, name, path)
    if digest(args.original) != BASELINE_SHA256:
        parser.error("Original APK does not match the pinned Recorder baseline")
    args.out = args.out.resolve()
    args.out.mkdir(parents=True, exist_ok=False)
    report = {"original_sha256": BASELINE_SHA256, "bundle_sha256": digest(args.bundle),
              "cli_sha256": digest(args.cli), "cases": [], "success": False}

    def run(command, log, timeout=300):
        with (args.out / log).open("wb") as stream:
            return subprocess.run([str(arg) for arg in command], stdout=stream,
                                  stderr=subprocess.STDOUT, timeout=timeout, cwd=args.out).returncode

    def patch_case(name, apk, expected_error=None):
        target = args.out / (name + "-output.apk")
        result = args.out / (name + "-result.json")
        command = [args.java, "-jar", args.cli, "patch", "-p", args.bundle,
                   "--exclusive", "-e", PATCH, "--bytecode-mode", "FULL", "--unsigned",
                   "-o", target, "-r", result, apk]
        # Deliberately bypass CLI version filtering: the patch must enforce its own guard.
        if name in ("version-name", "version-code"):
            command.insert(4, "--force")
        exit_code = run(command, name + ".log")
        payload = json.loads(result.read_text(encoding="utf-8"))
        applied, failed = payload["appliedPatches"], payload["failedPatches"]
        if expected_error is None:
            steps = payload.get("patchingSteps", [])
            passed = (exit_code == 0 and payload.get("success") is not False and target.is_file()
                      and {step["step"] for step in steps} >= {"PATCHING", "REBUILDING"}
                      and all(step.get("success") is True for step in steps)
                      and len(applied) == 1 and not failed
                      and applied[0]["name"] == PATCH)
        else:
            reasons = "\n".join(item.get("reason", "") for item in failed)
            passed = (exit_code != 0 and payload.get("success") is False and not target.exists()
                      and not applied and len(failed) == 1 and expected_error in reasons)
        report["cases"].append({"name": name, "passed": passed, "exit_code": exit_code,
                                "input_sha256": digest(apk), "output_exists": target.exists(),
                                "expected_error": expected_error, "result": result.name})
        if not passed:
            raise AssertionError(f"{name}: unexpected patch outcome; inspect {result}")
        print(f"PASS {name}", flush=True)
        return target

    try:
        source = Path(__file__).with_name("RecorderFixture.java")
        if run([args.javac, "-cp", args.cli, "-d", args.out, source], "javac.log") != 0:
            raise RuntimeError("Fixture compiler failed; inspect javac.log")
        with zipfile.ZipFile(args.original) as apk:
            manifest = apk.read("AndroidManifest.xml")
        fixtures = []
        for name, transform in (("version-name", changed_version_name), ("version-code", changed_version_code)):
            target = args.out / (name + ".apk")
            fixture(args.original, target, {"AndroidManifest.xml": transform(manifest)})
            fixtures.append((name, target, "Recorder requires"))
        for name, reason in (("opcode", "Recorder startup gate changed"),
                             ("reference", "Recorder startup references changed")):
            directory = args.out / (name + "-dex")
            if run([args.java, "-cp", str(args.out) + os.pathsep + str(args.cli),
                    "RecorderFixture", args.original, directory, name], name + "-fixture.log") != 0:
                raise RuntimeError(f"Fixture generation failed: {name}")
            target = args.out / (name + ".apk")
            fixture(args.original, target, {path.name: path.read_bytes() for path in directory.glob("*.dex")})
            fixtures.append((name, target, reason))
        patched = patch_case("baseline", args.original)
        patch_case("already-patched", patched, "Recorder startup references changed")
        for name, target, reason in fixtures:
            patch_case(name, target, reason)
        report["success"] = True
    finally:
        (args.out / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
