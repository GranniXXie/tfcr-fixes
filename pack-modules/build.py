"""Compile the TFCR2 pack modules offline against the pinned 1.21.1 installation."""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path
import subprocess
import tempfile
import tomllib
import zipfile

HERE = Path(__file__).resolve().parent
MODULES = json.loads((HERE / "modules.json").read_text("utf-8"))
INPUTS = json.loads((HERE / "inputs.json").read_text("utf-8"))


def require(condition, why):
    if not condition:
        raise ValueError(why)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def dependency(roots, name, pin):
    for root in roots:
        path = root / name
        if path.is_file() and sha(path.read_bytes()) == pin:
            return path.resolve()
    raise ValueError(f"Missing or mismatched dependency {name}")


def extract(archive, name, tmp):
    with zipfile.ZipFile(archive) as z:
        matches = [x for x in z.namelist() if x.endswith("/" + name)]
        require(len(matches) == 1, f"Expected one {name} in {archive}")
        file = tmp / name
        file.write_bytes(z.read(matches[0]))
        return file


def classpath(args, tmp):
    libs = [dependency([args.libraries], n, h) for n, h in INPUTS["libraries"].items()]
    mods = {n: dependency(args.mods, n, h) for n, h in INPUTS["mods"].items()}
    nf = next(p for p in libs if p.name.endswith("-universal.jar"))
    # Plain javac does not run NeoForge's access transformers. Only use the two
    # transformed GameRules classes. All runtime libraries stay on the pack version.
    with zipfile.ZipFile(nf) as neo, zipfile.ZipFile(args.merged) as merged:
        entry = b"public net.minecraft.world.level.GameRules$BooleanValue create(ZLjava/util/function/BiConsumer;)"
        require(entry in neo.read("META-INF/accesstransformer.cfg"), "Incompatible GameRules AT")
        for suffix in ("", "$BooleanValue"):
            name = f"net/minecraft/world/level/GameRules{suffix}.class"
            data = merged.read(name)
            require(sha(data) == INPUTS["access"][name], f"Unrecognised moddev class {name}")
            path = tmp / "access" / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    rail = next(p for n, p in mods.items() if n.startswith("simurail-"))
    wrapper = extract(rail, "mixinsquared-neoforge-0.3.9.jar", tmp)
    sodium = next(p for n, p in mods.items() if n.startswith("sodium-neoforge-"))
    sable = next(p for n, p in mods.items() if n.startswith("sable-neoforge-"))
    return [tmp / "access", *libs, *mods.values(),
            extract(sable, "sable-companion-common-1.21.1-1.6.0.jar", tmp),
            extract(nf, "mixinextras-neoforge-0.5.5.jar", tmp),
            extract(wrapper, "MixinSquared-0.3.9.jar", tmp),
            extract(sodium, "net.caffeinemc.sodium-neoforge-0.8.15+mc1.21.1-mod.jar", tmp),
            extract(sodium, "fabric-renderer-api-v1-3.4.1+9125b6dc19.jar", tmp)]


def jar(module, entries):
    # Keep the entry ordering and timestamps of the independently tested builds.
    names = sorted(entries)
    parents = sorted({p.as_posix() + "/" for n in names for p in Path(n).parents if p != Path(".")})
    if module in ("wok", "expeditions"):
        names = parents + names
    if module in ("trails", "whistle"):
        names = sorted(parents + names)
    if module == "jei-cache":
        names.sort(key=lambda n: n.endswith(".class"))
    stamp = (2026, 12, 29, 0, 0, 0) if module == "leaf" else (1980, 1, 1, 0, 0, 0)
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w") as out:
        for name in names:
            stored = module in ("leaf", "snowguard", "wok") or (module == "expeditions" and name.endswith("/"))
            out.writestr(zipfile.ZipInfo(name, stamp), entries.get(name, b""),
                         compress_type=zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED)
    return output.getvalue()


def build(module, args, libs, tmp):
    source = (HERE.parent if module == "expeditions" else HERE) / module / "src" / "main"
    resources = source / "resources"
    if module == "expeditions":
        # A global version replacement once turned FTB 2101.1.42 into 2101.1.52.
        meta = tomllib.loads((resources / "META-INF/neoforge.mods.toml").read_text("utf-8"))
        quest, = (row for row in meta["dependencies"]["tfcr_expeditions"] if row["modId"] == "ftbquests")
        require(quest["versionRange"] == "[2101.1.42,2102)" and
                "ftb-quests-neoforge-2101.1.42.jar" in INPUTS["mods"], "Check the pinned FTB Quests version")
    classes = tmp / module
    src = sorted((source / "java").rglob("*.java"))
    require(src and resources.is_dir(), f"Incomplete module {module}")
    subprocess.run([args.javac, "-J-XX:ActiveProcessorCount=1", "-J-XX:TieredStopAtLevel=1", "-J-Xmx384m",
                    "-J-XX:-UsePerfData", "-proc:none", "--release", "21", "-encoding", "UTF-8",
                    "-classpath", os.pathsep.join(map(str, libs)), "-d", classes, *src], check=True)
    files = {p.relative_to(root).as_posix(): p.read_bytes()
             for root in (classes, resources) for p in root.rglob("*") if p.is_file()}
    binary = jar(module, files)
    target = args.out / MODULES[module]["filename"]
    with target.open("xb") as out:
        out.write(binary)
    print(sha(binary), target.name, flush=True)
    if args.check:
        require(sha(binary) == MODULES[module]["sha256"], f"Output differs for {module}")
    return target


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--libraries", required=True, type=Path)
    cli.add_argument("--mods", required=True, type=Path, action="append", help="May be repeated")
    cli.add_argument("--merged", required=True, type=Path, help="Local ModDev merged compile artifact")
    cli.add_argument("--out", required=True, type=Path, help="New directory")
    cli.add_argument("--javac", default="javac")
    cli.add_argument("--check", action="store_true", help="Require the release hashes")
    args = cli.parse_args()
    with tempfile.TemporaryDirectory() as name:
        tmp = Path(name)
        cp = classpath(args, tmp)
        args.out.mkdir(parents=True, exist_ok=False)
        cp.append(build("expeditions", args, cp, tmp))
        for module in MODULES:
            if module != "expeditions":
                build(module, args, cp, tmp)


if __name__ == "__main__":
    main()
