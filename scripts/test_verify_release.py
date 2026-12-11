import os
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
from zipfile import ZipFile

from verify_release import REQUIRED, check_jar, check_revision


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name)
        self.jar = self.folder / "EnthusiaHub-3.7.4.jar"

    def archive(self, missing=None, version="3.7.4"):
        metadata = ("name: EnthusiaHub\r\nversion: " + version +
                    "\r\nmain: net.badgersmc.enthusiahub.EnthusiaHubPlugin\r\n")
        with ZipFile(self.jar, "w") as z:
            for entry in REQUIRED:
                if entry != missing:
                    z.writestr(entry, metadata if entry == "plugin.yml" else b"fixture")

    def test_accepts_only_one_matching_jar(self):
        self.archive()
        self.assertEqual(self.jar, check_jar(self.folder, "3.7.4"))
        (self.folder / "leftover.jar").touch()
        with self.assertRaises(ValueError):
            check_jar(self.folder, "3.7.4")

    def test_rejects_missing_kit_and_wrong_identity(self):
        for entry in REQUIRED:
            self.archive(missing=entry)
            with self.subTest(entry=entry), self.assertRaises(ValueError):
                check_jar(self.folder, "3.7.4")
        self.archive(version="3.7.3")
        with self.assertRaises(ValueError):
            check_jar(self.folder, "3.7.4")

    def test_rejects_unsafe_or_nonmatching_versions(self):
        self.archive()
        for bad in ("", "v3.7.4", "../3.7.4", "3.7.4\n", "--draft", "3.7.5"):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                check_jar(self.folder, bad)

    @patch.dict(os.environ, {"GITHUB_REPOSITORY": "review/EnthusiaHub"})
    def test_refuses_unmerged_wrong_branch_and_moved_head(self):
        sha = "a" * 40
        branch = "refs/heads/master"
        pr = {"merge_commit_sha": sha, "merged_at": "2026-01-01",
              "base": {"ref": "master", "repo": {"full_name": "review/EnthusiaHub"}}}
        valid = [sha, sha, sha, branch, sha, [pr]]
        check_revision(*valid)
        for index, wrong in enumerate(("tag", "b" * 40, "c" * 40, "refs/heads/feature", "d" * 40, [])):
            args = valid.copy()
            args[index] = wrong
            with self.subTest(index=index), self.assertRaises(ValueError):
                check_revision(*args)
        pr["base"]["repo"]["full_name"] = "another/EnthusiaHub"
        with self.assertRaises(ValueError):
            check_revision(*valid)


if __name__ == "__main__":
    unittest.main()
