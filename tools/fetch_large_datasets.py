import argparse
import hashlib
import json
from pathlib import Path

from datasets import load_dataset
from PIL import Image

SOURCES = {
    "potato": [
        {
            "repo": "Project-AgML/potato_leaf_blight",
            "config": None,
            "mapping": {
                "earlyblt": "potato_early_blight",
                "healthy": "potato_healthy",
                "lateblt": "potato_late_blight",
            },
            "cap": 6000,
        }
    ],
    "banana": [
        {
            "repo": "Project-AgML/banana_disease_classification_tanzania",
            "config": None,
            "mapping": {
                "black_sigatoka": "banana_sigatoka",
                "healthy": "banana_healthy",
            },
            "cap": 5000,
        },
        {
            "repo": "Project-AgML/banana_leaf_disease_classification",
            "config": None,
            "mapping": {
                "segatoka": "banana_sigatoka",
                "healthy": "banana_healthy",
            },
            "cap": 500,
        },
    ],
    "tomato": [
        {
            "repo": "Project-AgML/tomato_leaf_disease",
            "config": None,
            "mapping": {
                "Early Blight": "tomato_early_blight",
                "Healthy": "tomato_healthy",
                "Late Blight": "tomato_late_blight",
            },
            "cap": 3000,
        }
    ],
    "mango": [
        {
            "repo": "Project-AgML/mango_leaf_disease_classification",
            "config": None,
            "mapping": {
                "Anthracnose": "mango_anthracnose",
                "Healthy": "mango_healthy",
            },
            "cap": 1000,
        }
    ],
    "chili": [
        {
            "repo": "Project-AgML/COLD_chili_leaf_disease_classification",
            "config": "augmented",
            "mapping": {
                "cercospora": "chili_cercospora_leaf_spot",
                "healthy": "chili_healthy",
                "powdery mildew": "chili_powdery_mildew",
            },
            "cap": 3000,
        }
    ],
    "jute": [
        {
            "repo": "Project-AgML/jute_disease_classification",
            "config": None,
            "mapping": {
                "Fresh": "jute_healthy",
                "Mosaic": "jute_golden_mosaic",
                "Stem Soft Rot": "jute_stem_rot",
            },
            "cap": 1000,
        }
    ],
    "rice": [
        {
            "repo": "Project-AgML/rice_leaf_disease_classification_bd",
            "config": None,
            "mapping": {
                "bacterial_leaf_blight": "rice_bacterial_leaf_blight",
                "brown_spot": "rice_brown_spot",
                "healthy": "rice_healthy",
                "leaf_blast": "rice_blast",
            },
            "cap": 500,
        }
    ],
}


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out_dir", default="/tmp/opencode/data/large")
    parser.add_argument("--crops", default=",".join(SOURCES))
    parser.add_argument("--max_side", type=int, default=512)
    return parser.parse_args()


def load_source(source):
    kwargs = {"split": "train", "streaming": True}
    if source["config"]:
        return load_dataset(source["repo"], source["config"], **kwargs)
    return load_dataset(source["repo"], **kwargs)


def main():
    args = parse_args()
    out_root = Path(args.out_dir)
    crops = [name.strip() for name in args.crops.split(",") if name.strip()]
    summary = {}
    for crop in crops:
        sources = SOURCES[crop]
        crop_root = out_root / crop
        summary[crop] = {}
        for source in sources:
            dataset = load_source(source)
            label_names = dataset.features["label"].names
            counts = {label: 0 for label in source["mapping"].values()}
            seen = {label: set() for label in counts}
            for existing in crop_root.glob("*/*.jpg"):
                counts[existing.parent.name] = counts.get(existing.parent.name, 0) + 1
            total = 0
            for example in dataset:
                source_label = label_names[int(example["label"])]
                target_label = source["mapping"].get(source_label)
                if target_label is None:
                    continue
                if counts[target_label] >= source["cap"]:
                    continue
                image = example["image"]
                if image.mode != "RGB":
                    image = image.convert("RGB")
                image.thumbnail((args.max_side, args.max_side))
                digest = hashlib.sha1(image.tobytes()).hexdigest()
                if digest in seen[target_label]:
                    continue
                seen[target_label].add(digest)
                target_dir = crop_root / target_label
                target_dir.mkdir(parents=True, exist_ok=True)
                filename = f"{source['repo'].split('/')[-1]}__{total:06d}.jpg"
                image.save(target_dir / filename, "JPEG", quality=95)
                counts[target_label] += 1
                total += 1
                if total % 100 == 0:
                    print(f"{crop} {source['repo']} processed={total} counts={counts}", flush=True)
                if all(counts[label] >= source["cap"] for label in counts):
                    break
            summary[crop][source["repo"]] = counts
            print(f"finished {crop} {source['repo']}: {counts}", flush=True)
    print(json.dumps(summary, indent=2), flush=True)


if __name__ == "__main__":
    main()
