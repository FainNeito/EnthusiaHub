"""Fail closed before retaining a release artifact. Standard library only."""
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
from zipfile import ZipFile

PACKAGE = "net/badgersmc/enthusiahub/"
REQUIRED = (
    PACKAGE + "EnthusiaHubPlugin.class",
    PACKAGE + "module/modules/hotbar/HotbarManager.class",
    PACKAGE + "module/modules/hotbar/PvPSwordModule.class",
    PACKAGE + "module/modules/hotbar/items/PvPSwordItem.class",
    "config.yml", "messages.yml", "plugin.yml",
)


def check_revision(reviewed, checked_out, event_sha, branch, remote, pulls):
    if not re.fullmatch(r"[0-9a-f]{40}", reviewed):
        raise ValueError("Enter the full lowercase 40-character reviewed merge SHA")
    if branch != "refs/heads/master" or not (reviewed == checked_out == event_sha == remote):
        raise ValueError("Only the exact reviewed, current master commit may be released")
    if not any(p.get("merge_commit_sha") == reviewed and p.get("merged_at")
               and p["base"]["ref"] == "master"
               and p["base"]["repo"]["full_name"] == os.environ["GITHUB_REPOSITORY"]
               for p in pulls):
        raise ValueError("No corresponding merged pull request on this repository's master branch")


def check_jar(folder, version):
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9]+(?:[.-][A-Za-z0-9]+)*)?", version):
        raise ValueError("Expected a version like 3.7.4 or 3.7.4-rc.1")
    jar = folder / f"EnthusiaHub-{version}.jar"
    if list(folder.glob("*.jar")) != [jar] or not jar.is_file() or jar.is_symlink():
        raise ValueError("Expected exactly one newly built Hub JAR with the requested version")
    with ZipFile(jar) as archive:
        if archive.testzip() or any(archive.namelist().count(name) != 1 for name in REQUIRED):
            raise ValueError("Missing, duplicate or invalid Hub component")
        metadata = archive.read("plugin.yml").decode("utf-8-sig")
        for key, value in (("name", "EnthusiaHub"), ("version", version),
                           ("main", "net.badgersmc.enthusiahub.EnthusiaHubPlugin")):
            values = re.findall(rf"^{key}:[ \t]*([^\r\n]+)", metadata, re.MULTILINE)
            if len(values) != 1 or values[0].strip().strip("'\"") != value:
                raise ValueError(f"Unexpected plugin {key}")
    return jar


def main():
    reviewed = os.environ["REVIEWED_SHA"]
    checked_out = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    check_revision(reviewed, checked_out, os.environ["GITHUB_SHA"], os.environ["GITHUB_REF"],
                   os.environ["MASTER_SHA"], json.loads(os.environ["MERGED_PULLS"]))
    jar = check_jar(Path("build/libs"), os.environ["RELEASE_VERSION"])
    out = Path("build/release")
    out.mkdir(exist_ok=False)
    shutil.copyfile(jar, out / jar.name)
    (out / "SOURCE").write_bytes((reviewed + "\n").encode("ascii"))
    sums = "".join(f"{sha256(file.read_bytes()).hexdigest()}  {file.name}\n"
                   for file in (out / jar.name, out / "SOURCE"))
    (out / "SHA256SUMS").write_bytes(sums.encode("ascii"))
    print(sums)


if __name__ == "__main__":
    main()
