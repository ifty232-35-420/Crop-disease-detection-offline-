import json
import os
import shutil
from pathlib import Path

SRC = Path("/tmp/opencode/data/crop7/disease")
OUT = Path("/tmp/opencode/data/crop7/hierarchical")


def link(src: Path, dst: Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
    if dst.exists():
        return
    try:
        os.link(src, dst)
    except OSError:
        shutil.copy2(src, dst)


def main():
    if not SRC.exists():
        raise SystemExit(f"missing disease dataset: {SRC}")
    if OUT.exists():
        shutil.rmtree(OUT)
    labels = sorted(p.name for p in (SRC / "train").iterdir() if p.is_dir())
    crops = sorted({label.split("_", 1)[0] for label in labels})
    counts = {"crop": {}, "per_crop": {}}
    for split in ("train", "val", "test"):
        counts["crop"][split] = {}
        for label in labels:
            crop = label.split("_", 1)[0]
            items = sorted((SRC / split / label).glob("*.jpg"))
            counts["crop"][split][crop] = counts["crop"][split].get(crop, 0) + len(items)
            counts["per_crop"].setdefault(crop, {}).setdefault(split, {})[label] = len(items)
            for src in items:
                link(src, OUT / "crop" / split / crop / f"{label}__{src.name}")
                link(src, OUT / "per_crop" / crop / split / label / src.name)
    (OUT / "manifest.json").write_text(json.dumps(counts, indent=2))
    print(json.dumps(counts, indent=2))


if __name__ == "__main__":
    main()
