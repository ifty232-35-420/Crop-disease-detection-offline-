import json
import os
import random
import shutil
from pathlib import Path

SRC = Path("/tmp/opencode/data/crop_dataset/all")
OUT = Path("/tmp/opencode/data/crop7")
NONPLANT = Path("/tmp/opencode/data/nonplant")

DISEASE_LABELS = [
    "banana_healthy",
    "banana_sigatoka",
    "chili_cercospora_leaf_spot",
    "chili_healthy",
    "chili_powdery_mildew",
    "jute_cercospora_leaf_spot",
    "jute_golden_mosaic",
    "jute_healthy",
    "jute_stem_rot",
    "mango_anthracnose",
    "mango_healthy",
    "potato_early_blight",
    "potato_healthy",
    "potato_late_blight",
    "rice_bacterial_leaf_blight",
    "rice_blast",
    "rice_brown_spot",
    "rice_healthy",
    "tomato_early_blight",
    "tomato_healthy",
    "tomato_late_blight",
]

OTHER_LABELS = [
    p.name
    for p in sorted(SRC.iterdir())
    if p.is_dir() and p.name not in DISEASE_LABELS
]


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


def main():
    if not SRC.exists():
        raise SystemExit(f"missing source dataset: {SRC}")
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)

    counts = {}
    for label in DISEASE_LABELS:
        files = sorted((SRC / label).glob("*.jpg"))
        train, val, test = split_files(files, seed=42)
        for split, items in (("train", train), ("val", val), ("test", test)):
            for src in items:
                link(src, OUT / "disease" / split / label / src.name)
                link(src, OUT / "detector" / split / "crop" / f"{label}__{src.name}")
        counts[label] = {"train": len(train), "val": len(val), "test": len(test)}

    other_files = []
    for label in OTHER_LABELS:
        other_files.extend((label, src) for src in sorted((SRC / label).glob("*.jpg")))
    train, val, test = split_files(other_files, seed=43)
    for split, items in (("train", train), ("val", val), ("test", test)):
        for label, src in items:
            link(src, OUT / "detector" / split / "not_crop" / f"other__{label}__{src.name}")

    nonplant_files = sorted(NONPLANT.glob("*.jpg")) if NONPLANT.exists() else []
    train, val, test = split_files(nonplant_files, seed=44)
    for split, items in (("train", train), ("val", val), ("test", test)):
        for src in items:
            link(src, OUT / "detector" / split / "not_crop" / f"nonplant__{src.name}")

    (OUT / "disease_labels.txt").write_text("\n".join(DISEASE_LABELS) + "\n")
    (OUT / "detector_labels.txt").write_text("not_crop\ncrop\n")
    manifest = {
        "disease_classes": counts,
        "other_crop_labels": OTHER_LABELS,
        "nonplant_total": len(nonplant_files),
        "detector": {},
    }
    for split in ("train", "val", "test"):
        manifest["detector"][split] = {
            "crop": len(list((OUT / "detector" / split / "crop").glob("*.jpg"))),
            "not_crop": len(list((OUT / "detector" / split / "not_crop").glob("*.jpg"))),
        }
    (OUT / "manifest.json").write_text(json.dumps(manifest, indent=2))
    print(json.dumps(manifest, indent=2))


if __name__ == "__main__":
    main()
