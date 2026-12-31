"""Resolve kWoW versions and check release files. Only 'availability' accesses NuGet.org."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile


ROOT = Path(__file__).resolve().parents[1]
PROPS = ET.parse(ROOT / "Directory.Build.props")
# Keep the two independent packages first for uploads. The other six depend on them.
PACKAGES = {
    "WowUI.Kotlin": "WowUI.Kotlin",
    "WowUI.Shadcn": "shadcn",
    "WowUI.Kotlin.Hosting": "WowUI.Kotlin.Hosting",
    "WowUI.Kotlin.Icons": "WowUI.Kotlin.Icons",
    "WowUI.Kotlin.Localization": "WowUI.Kotlin.Localization",
    "WowUI.Kotlin.Router": "WowUI.Kotlin.Router",
    "WowUI.Kotlin.AntDesign": "WowUI.Kotlin.AntDesign",
    "WowUI.Kotlin.Shadcn": "shadcn.kwow",
}
NUMBER = r"(?:0|[1-9][0-9]*)"
VERSION = re.compile(rf"{NUMBER}\.{NUMBER}\.{NUMBER}(?:-([a-z0-9-]+(?:\.[a-z0-9-]+)*))?")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def resolve_version(value=None, tag=None):
    if tag is not None:
        require(tag.startswith("v"), "Release tags must start with v")
        value = tag[1:]
    if value is None:
        prefix = PROPS.findtext(".//VersionPrefix")
        suffix = PROPS.findtext(".//VersionSuffix")
        value = f"{prefix}-{suffix}" if suffix else prefix
    match = VERSION.fullmatch(value)
    require(match and len(value) <= 64, "Expected a canonical version such as 0.1.0 or 0.1.0-preview.1")
    for part in (match[1] or "").split("."):
        require(not (part.isdigit() and len(part) > 1 and part.startswith("0")),
                "Numeric prerelease components cannot have leading zeroes")
    if tag is not None:
        require(not re.match(r"dev(?:[.-]|$)", match[1] or ""), "Development versions cannot be released")
    return value


def revision():
    if not (ROOT / ".git").exists():
        require(not os.environ.get("GITHUB_ACTIONS"), "CI requires a Git checkout")
        return None
    return subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()


def check_availability(version):
    """Check all IDs before the first upload. A missing ID does not imply prefix ownership."""
    collisions = []
    for name in PACKAGES:
        url = f"https://api.nuget.org/v3-flatcontainer/{name.lower()}/index.json"
        result = subprocess.check_output([
            "curl", "--silent", "--show-error", "--retry", "2", "--max-time", "30",
            "--write-out", "\n%{http_code}", url
        ], text=True)
        body, status = result.rsplit("\n", 1)
        if status == "404":
            print(f"{name}: no versions found")
            continue
        require(status == "200", f"NuGet.org returned HTTP {status} for {name}")
        versions = json.loads(body)["versions"]
        require(isinstance(versions, list), f"Invalid NuGet.org response for {name}")
        if version in versions:
            collisions.append(name)
        print(f"{name}: {len(versions)} known versions")
    require(not collisions, f"Version {version} is already published for {', '.join(collisions)}")


def expected_dependencies(package, dotkt, version):
    project = ROOT / "src" / PACKAGES[package]
    xml = ET.parse(project / (project.name + ".csproj"))
    require(xml.findtext(".//PackageId") == package, f"PackageId mismatch in {project.name}")
    deps = {}
    for ref in xml.findall(".//PackageReference"):
        if package == "WowUI.Shadcn" and ref.get("Include") == "DotKt.Stdlib":
            require(ref.get("Version") == dotkt, "The shadcn runtime must match global.json's DotKt SDK")
            continue
        require(ref.get("Version") == "$(WowUIVersion)", f"Unexpected reference in {project.name}")
        deps[ref.get("Include")] = PROPS.findtext(".//WowUIVersion")
    deps["DotKt.Stdlib"] = dotkt
    if package not in ("WowUI.Kotlin", "WowUI.Shadcn"):
        deps["WowUI.Kotlin"] = version
    if package == "WowUI.Kotlin.Shadcn":
        deps["WowUI.Shadcn"] = version
    return deps


def check_archive(path, package, version, commit, dotkt):
    project = ROOT / "src" / PACKAGES[package]
    framework = PROPS.findtext(".//TargetFramework")
    website = PROPS.findtext(".//PackageProjectUrl")
    dependencies = expected_dependencies(package, dotkt, version)
    files = {
        "README.md": project / "README.md",
        "LICENSE": ROOT / "LICENSE",
        "kwow.png": ROOT / "packaging/kwow.png",
    }
    assemblies = [project.name + ".dll"]
    if package == "WowUI.Kotlin":
        target = "buildTransitive/WowUI.Kotlin.targets"
        files[target] = project / target
    if package == "WowUI.Shadcn":
        files["SHADCN-LICENSE.txt"] = project / "SHADCN-LICENSE.txt"
        assemblies.append("shadcn.impl.dll")
    if package == "WowUI.Kotlin.AntDesign":
        assemblies.append("WowUI.Kotlin.AntDesign.Interop.dll")

    with zipfile.ZipFile(path) as archive:
        names = archive.namelist()
        require(len(names) == len(set(names)), f"Duplicate ZIP entry in {package}")
        nuspec = package + ".nuspec"
        allowed = set(files) | {nuspec, "_rels/.rels", "[Content_Types].xml"}
        for dll in assemblies:
            entry = f"lib/{framework}/{dll}"
            allowed.add(entry)
            require(entry in names, f"Missing assembly in {package}: {entry}")
            blob = archive.read(entry)
            info = version + ("+" + commit if commit else "")
            require(info.encode() in blob, f"Rebuild {dll} with version {info}")
        for entry in names:
            require(entry in allowed or re.fullmatch(r"package/services/metadata/core-properties/[a-zA-Z0-9]+\.psmdcp", entry),
                    f"Unexpected package content in {package}: {entry}")
        for entry, source in files.items():
            require(archive.read(entry) == source.read_bytes(), f"Stale {entry} in {package}")
        meta = ET.fromstring(archive.read(nuspec)).find("{*}metadata")
        fields = {
            "id": package, "version": version, "authors": PROPS.findtext(".//Authors"),
            "license": "Apache-2.0", "readme": "README.md", "icon": "kwow.png",
            "projectUrl": website, "releaseNotes": (ROOT / "packaging/RELEASE_NOTES.md").read_text().strip(),
        }
        for key, value in fields.items():
            require(meta.findtext("{*}" + key) == value, f"Unexpected {key} in {package}")
        for key in ("title", "description", "tags", "copyright"):
            require(meta.findtext("{*}" + key, "").strip(), f"Missing {key} in {package}")
        repo = meta.find("{*}repository")
        require(repo is not None and repo.get("type") == "git" and repo.get("url") == website + ".git",
                f"Incorrect repository in {package}")
        if commit:
            require(repo.get("commit") == commit, f"{package} was not built at {commit}")
        groups = meta.findall("{*}dependencies/{*}group")
        require(len(groups) == 1 and groups[0].get("targetFramework") == framework, f"Unexpected TFM in {package}")
        actual = {d.get("id"): d.get("version") for d in groups[0].findall("{*}dependency")}
        require(actual == dependencies, f"Unexpected dependencies in {package}: {actual}, expected {dependencies}")


def verify(directory, version, write):
    commit = revision()
    dotkt = json.loads((ROOT / "global.json").read_text())["msbuild-sdks"]["DotKt.Sdk"]
    expected = {f"{name}.{version}.nupkg" for name in PACKAGES}
    found = {p.name for p in directory.iterdir() if p.suffix.lower() in (".nupkg", ".snupkg")}
    require(expected == found, f"Package set mismatch. Missing {sorted(expected - found)}, extra {sorted(found - expected)}")
    rows = []
    for name in PACKAGES:
        path = directory / f"{name}.{version}.nupkg"
        require(path.is_file() and not path.is_symlink(), f"Not a regular package: {path}")
        check_archive(path, name, version, commit, dotkt)
        rows.append(f"{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}\n")
    sums = directory / "SHA256SUMS"
    require(not sums.is_symlink(), f"Refusing to use symlink {sums}")
    content = "".join(rows).encode()
    if write:
        sums.write_bytes(content)
    else:
        require(sums.read_bytes() == content, f"Package checksums do not match {sums}")
    print(f"Verified {len(rows)} NuGet packages, version {version}, revision {commit or 'unavailable'}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    version = commands.add_parser("version")
    source = version.add_mutually_exclusive_group()
    source.add_argument("--tag")
    source.add_argument("--version")
    commands.add_parser("ids")
    commands.add_parser("availability").add_argument("--version", required=True)
    check = commands.add_parser("check")
    check.add_argument("directory", type=Path)
    check.add_argument("--version", required=True)
    check.add_argument("--write-checksums", action="store_true")
    args = parser.parse_args()
    if args.command == "version":
        print(resolve_version(args.version, args.tag))
    elif args.command == "ids":
        print("\n".join(PACKAGES))
    elif args.command == "availability":
        check_availability(resolve_version(args.version))
    else:
        verify(args.directory, resolve_version(args.version), args.write_checksums)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, OSError, KeyError, ET.ParseError, subprocess.CalledProcessError, zipfile.BadZipFile) as exc:
        sys.exit(f"NuGet checks failed: {exc}")
