import argparse
import hashlib
import json
import os
import random
import shutil
import zipfile
from pathlib import Path

LARGE_ROOT = Path("/tmp/opencode/data/large")
CURRENT_ROOT = Path("/tmp/opencode/data/crop7/hierarchical/per_crop")
RICE_ZIP = Path("/tmp/opencode/data/indian_crop_diseases.zip")
RICE_ZIP_ROOT = Path("/tmp/opencode/data/rice_zip")
OUT_ROOT = Path("/tmp/opencode/data/crop7/hierarchical_large")

LARGE_ONLY_CROPS = ["potato", "banana", "tomato", "mango", "chili"]
CURRENT_ONLY_CROPS = ["jute"]

RICE_ZIP_MAP = {
    "Rice_Bacterialblight": "rice_bacterial_leaf_blight",
    "Rice_Blast": "rice_blast",
    "Rice_Brownspot": "rice_brown_spot",
}


def link(src: Path, dst: Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
    if dst.exists():
        return
    try:
        os.link(src, dst)
    except OSError:
        shutil.copy2(src, dst)


def split_files(files, seed):
    files = list(files)
    random.Random(seed).shuffle(files)
    n = len(files)
    if n < 3:
        return files, [], []
    n_test = max(1, round(n * 0.1))
    n_val = max(1, round(n * 0.1))
    if n - n_test - n_val < 1:
        n_test = 0
        n_val = 0
    return files[n_test + n_val :], files[n_test : n_test + n_val], files[:n_test]


def file_digest(path: Path):
    digest = hashlib.sha1()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def extract_rice_zip():
    if not RICE_ZIP.exists():
        return
    if RICE_ZIP_ROOT.exists():
        return
    RICE_ZIP_ROOT.mkdir(parents=True)
    with zipfile.ZipFile(RICE_ZIP) as archive:
        for name in archive.namelist():
            if name.startswith("__MACOSX") or name.endswith("/"):
                continue
            parts = name.split("/")
            if len(parts) < 4 or parts[0] != "dataset" or parts[2] not in RICE_ZIP_MAP:
                continue
            target_label = RICE_ZIP_MAP[parts[2]]
            target_dir = RICE_ZIP_ROOT / target_label
            target_dir.mkdir(parents=True, exist_ok=True)
            filename = f"zip__{parts[1]}__{Path(parts[-1]).name}"
            with archive.open(name) as source, (target_dir / filename).open("wb") as target:
                shutil.copyfileobj(source, target)


def collect_flat(crop: str):
    files = {}
    crop_root = LARGE_ROOT / crop
    if crop_root.exists():
        for label_dir in sorted(crop_root.iterdir()):
            if not label_dir.is_dir():
                continue
            files[label_dir.name] = sorted(label_dir.glob("*.jpg"))
    if crop == "rice":
        if RICE_ZIP_ROOT.exists():
            for label_dir in sorted(RICE_ZIP_ROOT.iterdir()):
                if label_dir.is_dir():
                    files.setdefault(label_dir.name, []).extend(
                        sorted(label_dir.glob("*.jpg"))
                    )
        current_root = CURRENT_ROOT / "rice"
        if current_root.exists():
            for split_dir in sorted(current_root.iterdir()):
                if not split_dir.is_dir():
                    continue
                for label_dir in sorted(split_dir.iterdir()):
                    if label_dir.is_dir():
                        files.setdefault(label_dir.name, []).extend(
                            sorted(label_dir.glob("*.jpg"))
                        )
    return files


def write_crop(crop: str, files: dict, counts: dict):
    for label, items in sorted(files.items()):
        train, val, test = split_files(items, seed=42)
        for split, split_items in (("train", train), ("val", val), ("test", test)):
            for index, src in enumerate(split_items):
                dst = OUT_ROOT / "per_crop" / crop / split / label / f"{index:06d}.jpg"
                link(src, dst)
            counts["per_crop"].setdefault(crop, {}).setdefault(split, {})[label] = len(
                split_items
            )
        counts["crop"].setdefault("train", {}).setdefault(crop, 0)
        counts["crop"].setdefault("val", {}).setdefault(crop, 0)
        counts["crop"].setdefault("test", {}).setdefault(crop, 0)
        counts["crop"]["train"][crop] += len(train)
        counts["crop"]["val"][crop] += len(val)
        counts["crop"]["test"][crop] += len(test)


def write_current_crop(crop: str, counts: dict):
    source_root = CURRENT_ROOT / crop
    for split in ("train", "val", "test"):
        split_root = source_root / split
        if not split_root.exists():
            continue
        for label_dir in sorted(split_root.iterdir()):
            if not label_dir.is_dir():
                continue
            items = sorted(label_dir.glob("*.jpg"))
            counts["per_crop"].setdefault(crop, {}).setdefault(split, {})[
                label_dir.name
            ] = len(items)
            counts["crop"].setdefault(split, {}).setdefault(crop, 0)
            counts["crop"][split][crop] += len(items)
            for src in items:
                link(src, OUT_ROOT / "per_crop" / crop / split / label_dir.name / src.name)
                link(
                    src,
                    OUT_ROOT / "crop" / split / crop / f"{label_dir.name}__{src.name}",
                )


def main():
    global OUT_ROOT
    parser = argparse.ArgumentParser()
    parser.add_argument("--out_dir", default=str(OUT_ROOT))
    args = parser.parse_args()
    out_root = Path(args.out_dir)
    if out_root.exists():
        shutil.rmtree(out_root)
    out_root.mkdir(parents=True)

    OUT_ROOT = out_root
    extract_rice_zip()

    counts = {"crop": {}, "per_crop": {}}
    for crop in LARGE_ONLY_CROPS:
        files = collect_flat(crop)
        if not files:
            raise SystemExit(f"missing large data for {crop}")
        write_crop(crop, files, counts)
    for crop in CURRENT_ONLY_CROPS:
        write_current_crop(crop, counts)

    rice_files = collect_flat("rice")
    if not rice_files:
        raise SystemExit("missing rice data")
    deduped = {}
    seen = set()
    for label, items in rice_files.items():
        for src in items:
            digest = file_digest(src)
            if digest in seen:
                continue
            seen.add(digest)
            deduped.setdefault(label, []).append(src)
    write_crop("rice", deduped, counts)

    for crop in sorted((OUT_ROOT / "per_crop").iterdir()):
        if not crop.is_dir():
            continue
        for split in ("train", "val", "test"):
            split_root = crop / split
            if not split_root.exists():
                continue
            for label_dir in sorted(split_root.iterdir()):
                if not label_dir.is_dir():
                    continue
                for src in label_dir.glob("*.jpg"):
                    link(
                        src,
                        OUT_ROOT / "crop" / split / crop.name / f"{label_dir.name}__{src.name}",
                    )

    (OUT_ROOT / "manifest.json").write_text(json.dumps(counts, indent=2))
    print(json.dumps(counts, indent=2))


if __name__ == "__main__":
    main()
