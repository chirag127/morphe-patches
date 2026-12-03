"""Check the built bundle, not source declarations, for the Chrome integration."""
import json
from pathlib import Path
from zipfile import ZipFile


def verify(root: Path) -> None:
    expected = {
        "Chrome customization": True,
        "Android autofill": False,
        "MicroG sign-in": False,
        "Separate Chrome Morphe installation": False,
    }
    catalog = json.loads((root / "patches-list.json").read_text(encoding="utf-8"))
    chrome = [p for p in catalog["patches"] if any(
        c["packageName"] == "com.android.chrome"
        for c in p.get("compatiblePackages") or []
    )]
    if len(chrome) != 4 or {p["name"] for p in chrome} != set(expected):
        raise ValueError(f"Expected exactly four public Chrome patches, got {[p['name'] for p in chrome]}")
    for patch in chrome:
        if patch["default"] is not expected[patch["name"]]:
            raise ValueError(f"Unexpected default for {patch['name']}")
        compatible = patch["compatiblePackages"]
        if len(compatible) != 1:
            raise ValueError(f"Unexpected compatible packages for {patch['name']}")
        targets = compatible[0]["targets"]
        if len(targets) != 1 or targets[0]["version"] != "153.0.8010.53" or targets[0]["versionCodes"] != {"ARM64_V8A": 801005304}:
            raise ValueError(f"Exact Chrome target was lost for {patch['name']}")
    bundles = [p for p in (root / "patches/build/libs").glob("*.mpp")
               if "sources" not in p.name and "javadoc" not in p.name]
    if len(bundles) != 1:
        raise ValueError(f"Expected one built bundle, found {len(bundles)}")
    with ZipFile(bundles[0]) as bundle:
        for path in ("extensions/chrome.mpe", "META-INF/licenses/chrome-morphe-MIT.txt",
                     "META-INF/licenses/chrome-morphe-NOTICE.txt",
                     "chrome/dns-ad-cleanup.user.js"):
            if not bundle.read(path):
                raise ValueError(f"Empty bundle entry: {path}")
        bundled = bundle.read("chrome/dns-ad-cleanup.user.js").decode("utf-8").replace("\r\n", "\n")
        source = (root / "chrome/dns-ad-cleanup.user.js").read_text(encoding="utf-8")
        if bundled != source:
            raise ValueError("Bundled cleanup differs from the tested source")
    print(f"PASS: four exact-target Chrome patches, defaults, runtime and licenses in {bundles[0].name}")


if __name__ == "__main__":
    verify(Path(__file__).resolve().parents[2])
