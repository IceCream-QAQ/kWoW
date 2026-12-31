"""No upload or network calls. Pass a verified package directory to test corrupt batches."""

import argparse
from pathlib import Path
import shutil
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import nuget


class VersionTests(unittest.TestCase):
    def test_release_versions(self):
        for version in ("0.1.0-preview.1", "0.1.0-rc.2", "1.0.0", "2.10.31"):
            self.assertEqual(nuget.resolve_version(tag="v" + version), version)
        self.assertEqual(nuget.resolve_version("0.1.0-dev"), "0.1.0-dev")

    def test_reject_non_release_tags(self):
        for tag in ("1.0.0", "v", "v1.0", "v1.2.3.0", "v0.1.0-dev", "v0.1.0-dev.1",
                    "v01.2.3", "v1.2.3+other", "v1.2.3-rc.01", "v1.2.3\nmode=publish",
                    "v1.2.3-", "v1.2.3-../x"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                nuget.resolve_version(tag=tag)

    @patch("nuget.subprocess.check_output")
    def test_first_release_and_duplicate(self, get):
        get.return_value = "not found\n404"
        nuget.check_availability("0.1.0")
        self.assertEqual(get.call_count, 8)
        get.side_effect = ['{"versions":["0.1.0"]}\n200'] + ['{"versions":["0.0.1"]}\n200'] * 7
        with self.assertRaisesRegex(ValueError, "already published for WowUI.Kotlin"):
            nuget.check_availability("0.1.0")

    @patch("nuget.subprocess.check_output", return_value="busy\n503")
    def test_feed_error_is_not_available(self, get):
        with self.assertRaisesRegex(ValueError, "HTTP 503"):
            nuget.check_availability("0.1.0")


class BatchTests(unittest.TestCase):
    directory = None
    version = None

    def setUp(self):
        if self.directory is None:
            self.skipTest("No package directory supplied")
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.batch = Path(temp.name) / "feed"
        self.batch.mkdir()
        for path in list(self.directory.glob("*.nupkg")) + [self.directory / "SHA256SUMS"]:
            shutil.copyfile(path, self.batch / path.name)
        self.core = self.batch / f"WowUI.Kotlin.{self.version}.nupkg"

    def check(self):
        nuget.verify(self.batch, self.version, False)

    def test_complete(self):
        self.check()

    def test_missing(self):
        self.core.unlink()
        with self.assertRaisesRegex(ValueError, "Package set mismatch"):
            self.check()

    def test_stale(self):
        (self.batch / "extra.0.0.1.nupkg").touch()
        with self.assertRaisesRegex(ValueError, "Package set mismatch"):
            self.check()

    def test_bad_checksum(self):
        (self.batch / "SHA256SUMS").write_text("not the original manifest")
        with self.assertRaisesRegex(ValueError, "checksums"):
            self.check()

    def test_changed_archive(self):
        with zipfile.ZipFile(self.core, "a") as archive:
            archive.comment = b"changed after verification"
        with self.assertRaisesRegex(ValueError, "checksums"):
            self.check()

    def test_missing_shadcn_implementation(self):
        package = self.batch / f"WowUI.Shadcn.{self.version}.nupkg"
        with zipfile.ZipFile(package) as archive:
            files = [(name, archive.read(name)) for name in archive.namelist()
                     if not name.endswith("/shadcn.impl.dll")]
        with zipfile.ZipFile(package, "w") as archive:
            for name, content in files:
                archive.writestr(name, content)
        with self.assertRaisesRegex(ValueError, r"Missing assembly in WowUI\.Shadcn: .*/shadcn\.impl\.dll"):
            self.check()

    def test_unexpected_payload(self):
        with zipfile.ZipFile(self.core, "a") as archive:
            archive.writestr("lib/net11.0/unexpected.pdb", b"")
        with self.assertRaisesRegex(ValueError, "Unexpected package content"):
            self.check()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--packages", type=Path, required=True)
    parser.add_argument("--version", required=True)
    args = parser.parse_args()
    BatchTests.directory = args.packages
    BatchTests.version = nuget.resolve_version(args.version)
    unittest.main(argv=[__file__])
