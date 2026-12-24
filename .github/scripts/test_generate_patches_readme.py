import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


class GeneratePatchesReadmeTest(unittest.TestCase):
    def test_patch_names_are_text_and_details_are_preserved(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            catalog = root / "catalog.json"
            readme = root / "README.md"
            catalog.write_text(json.dumps({
                "version": "v0.0.1",
                "patches": [
                    {"name": "Android autofill", "description": "First line\nSecond line",
                     "options": [{"title": "Enabled"}],
                     "compatiblePackages": [{"packageName": "invalid.example.app", "name": "Synthetic app",
                                             "targets": [{"version": "1.0"}]}]},
                    {"name": "Universal patch", "description": "Universal description", "compatiblePackages": []},
                ],
            }), encoding="utf-8")
            before = "# Fixture\n\n<!-- PATCHES_START -->\nold\n<!-- PATCHES_END -->\n\nFooter\n"
            readme.write_text(before, encoding="utf-8")
            env = dict(os.environ, PYTHONIOENCODING="utf-8")
            subprocess.run([sys.executable, str(Path(__file__).with_name("generate_patches_readme.py")),
                            "example/patches", "main", str(catalog), str(readme)],
                           check=True, capture_output=True, text=True, encoding="utf-8", env=env)
            result = readme.read_text(encoding="utf-8")
            self.assertIn("| Android autofill | First line<br>Second line |", result)
            self.assertIn("Enabled", result)
            self.assertIn("| Universal patch | Universal description |", result)
            self.assertIn("| 1.0 |", result)
            self.assertNotRegex(result, r"\[[^\]]+\]\(#[^)]+\)")
            self.assertTrue(result.startswith("# Fixture\n\n<!-- PATCHES_START -->\n"))
            self.assertTrue(result.endswith("<!-- PATCHES_END -->\n\nFooter\n"))


if __name__ == "__main__":
    unittest.main()
