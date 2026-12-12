import argparse
import hashlib
import io
import json
import pathlib
import random
import shutil
import zipfile

from datasets import load_dataset
from PIL import Image, ImageOps

ZIP_MAP = {
    "Wheat_Healthy": "wheat_healthy",
    "Wheat_septoria": "wheat_leaf_blight",
    "Wheat_stripe_rust": "wheat_yellow_rust",
    "Corn_Blight": "maize_leaf_blight",
    "Corn_Common_Rust": "maize_common_rust",
    "Corn_Gray_Leaf_Spot": "maize_gray_leaf_spot",
    "Corn_Healthy": "maize_healthy",
    "Jute_Cescospora Leaf Spot": "jute_cercospora_leaf_spot",
    "Jute_Golden Mosaic": "jute_golden_mosaic",
    "Jute_Healthy Leaf": "jute_healthy",
    "Rice_Bacterialblight": "rice_bacterial_leaf_blight",
    "Rice_Blast": "rice_blast",
    "Rice_Brownspot": "rice_brown_spot",
}

HF_SOURCES = [
    {
        "name": "rice_bd",
        "id": "Project-AgML/rice_leaf_disease_classification_bd",
        "config": None,
        "split": "train",
        "order": 10,
        "cap": 500,
        "buffer_size": 1000,
        "mapping": {
            "bacterial_leaf_blight": "rice_bacterial_leaf_blight",
            "brown_spot": "rice_brown_spot",
            "healthy": "rice_healthy",
            "leaf_blast": "rice_blast",
        },
    },
    {
        "name": "corn_agml",
        "id": "Project-AgML/corn_maize_leaf_disease",
        "config": None,
        "split": "train",
        "order": 20,
        "cap": 200,
        "buffer_size": 2000,
        "mapping": {
            "Blight": "maize_leaf_blight",
            "Common_Rust": "maize_common_rust",
            "Gray_Leaf_Spot": "maize_gray_leaf_spot",
            "Healthy": "maize_healthy",
        },
    },
    {
        "name": "jute_agml",
        "id": "Project-AgML/jute_disease_classification",
        "config": None,
        "split": "train",
        "order": 20,
        "cap": 200,
        "caps": {"jute_stem_rot": 500},
        "buffer_size": 1000,
        "mapping": {
            "Fresh": "jute_healthy",
            "Mosaic": "jute_golden_mosaic",
            "Stem Soft Rot": "jute_stem_rot",
        },
    },
    {
        "name": "potato",
        "id": "Project-AgML/potato_leaf_blight",
        "config": None,
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 3000,
        "mapping": {
            "earlyblt": "potato_early_blight",
            "healthy": "potato_healthy",
            "lateblt": "potato_late_blight",
        },
    },
    {
        "name": "tomato",
        "id": "Project-AgML/tomato_leaf_disease",
        "config": None,
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 2000,
        "mapping": {
            "Early Blight": "tomato_early_blight",
            "Healthy": "tomato_healthy",
            "Late Blight": "tomato_late_blight",
        },
    },
    {
        "name": "banana",
        "id": "Project-AgML/banana_disease_classification_tanzania",
        "config": None,
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 2000,
        "mapping": {
            "black_sigatoka": "banana_sigatoka",
            "healthy": "banana_healthy",
        },
    },
    {
        "name": "banana_small",
        "id": "Project-AgML/banana_leaf_disease_classification",
        "config": None,
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 500,
        "mapping": {
            "healthy": "banana_healthy",
            "segatoka": "banana_sigatoka",
        },
    },
    {
        "name": "mango",
        "id": "Project-AgML/mango_leaf_disease_classification",
        "config": None,
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 1000,
        "mapping": {
            "Anthracnose": "mango_anthracnose",
            "Healthy": "mango_healthy",
        },
    },
    {
        "name": "chili",
        "id": "Project-AgML/COLD_chili_leaf_disease_classification",
        "config": "raw",
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 1000,
        "mapping": {
            "cercospora": "chili_cercospora_leaf_spot",
            "healthy": "chili_healthy",
            "powdery mildew": "chili_powdery_mildew",
        },
    },
    {
        "name": "brinjal",
        "id": "Project-AgML/eggplant_disease_classification",
        "config": "raw",
        "split": "train",
        "order": 40,
        "cap": 500,
        "buffer_size": 1000,
        "mapping": {
            "Healthy Leaf": "brinjal_healthy",
            "Leaf Spot Disease": "brinjal_leaf_spot",
            "Mosaic Virus Disease": "brinjal_mosaic_virus",
            "White Mold Disease": "brinjal_white_mold",
            "Wilt Disease": "brinjal_wilt",
        },
    },
]


def parse_args():
    parser = argparse.ArgumentParser(description="Build a balanced crop disease training set.")
    parser.add_argument("--out_dir", required=True)
    parser.add_argument("--zip_path", required=True)
    parser.add_argument("--cap", type=int, default=500)
    parser.add_argument("--val_ratio", type=float, default=0.15)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--clean", action="store_true")
    parser.add_argument("--resume", action="store_true")
    parser.add_argument("--skip_zip", action="store_true")
    parser.add_argument("--only", default=None)
    return parser.parse_args()


def target_cap(source, target, global_cap):
    cap = source.get("caps", {}).get(target, source.get("cap", global_cap))
    return min(global_cap, cap)


def save_image(source, target, out_dir, prefix, seen, counts, cap):
    current = counts.get(target, 0)
    if current >= cap:
        return False
    try:
        if isinstance(source, Image.Image):
            image = source
        else:
            image = Image.open(io.BytesIO(source))
            image.draft("RGB", (512, 512))
        image = ImageOps.exif_transpose(image).convert("RGB")
    except Exception:
        return False
    image.thumbnail((512, 512), Image.LANCZOS)
    buffer = io.BytesIO()
    image.save(buffer, format="JPEG", quality=90)
    data = buffer.getvalue()
    digest = hashlib.md5(data).hexdigest()
    if digest in seen:
        return False
    seen.add(digest)
    path = out_dir / target / f"{prefix}_{current:05d}.jpg"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)
    counts[target] = current + 1
    return True


def process_hf(source, all_dir, counts, seen, global_cap, seed, saved_total):
    targets = set(source["mapping"].values())
    if all(
        counts.get(target, 0) >= target_cap(source, target, global_cap)
        for target in targets
    ):
        print(f"source {source['name']}: already full, skipping")
        return
    dataset = load_dataset(
        source["id"],
        source.get("config"),
        split=source.get("split", "train"),
        streaming=True,
    )
    dataset = dataset.shuffle(seed=seed, buffer_size=source.get("buffer_size", 1000))
    label_feature = dataset.features.get("label")
    source_counts = {target: 0 for target in targets}
    print(f"source {source['name']}: {source['id']}")
    for row in dataset:
        if all(
            source_counts[target] >= target_cap(source, target, global_cap)
            or counts.get(target, 0) >= global_cap
            for target in targets
        ):
            break
        raw_label = row["label"]
        if hasattr(label_feature, "int2str"):
            label = label_feature.int2str(raw_label)
        else:
            label = str(raw_label)
        target = source["mapping"].get(label)
        if target is None:
            continue
        if source_counts[target] >= target_cap(source, target, global_cap):
            continue
        image = row["image"]
        if isinstance(image, dict):
            image = image.get("bytes")
            if image is None:
                continue
        if save_image(image, target, all_dir, source["name"], seen, counts, global_cap):
            source_counts[target] += 1
            saved_total[0] += 1
            if saved_total[0] % 200 == 0:
                print(f"  saved {saved_total[0]} images")
    print(f"source {source['name']} counts: {source_counts}")


def process_zip(zip_path, all_dir, test_dir, counts, seen, global_cap, saved_total, test_counts, test_seen):
    archive = zipfile.ZipFile(zip_path)
    for entry in archive.namelist():
        if not entry.startswith("dataset/") or entry.endswith("/"):
            continue
        parts = entry.split("/")
        if len(parts) < 4:
            continue
        split, source_label, filename = parts[1], parts[2], parts[3]
        target = ZIP_MAP.get(source_label)
        if target is None:
            continue
        raw = archive.read(entry)
        if split == "test":
            save_image(raw, target, test_dir, "indian_test", test_seen, test_counts, 10**9)
            continue
        if split not in ("train", "valid"):
            continue
        if save_image(raw, target, all_dir, "indian", seen, counts, global_cap):
            saved_total[0] += 1
            if saved_total[0] % 200 == 0:
                print(f"  saved {saved_total[0]} images")
    print("source indian counts:", {k: v for k, v in counts.items() if k in set(ZIP_MAP.values())})


def scan_existing(directory):
    counts = {}
    seen = set()
    if not directory.exists():
        return counts, seen
    for class_dir in sorted(directory.iterdir()):
        if not class_dir.is_dir():
            continue
        files = list(class_dir.glob("*.jpg"))
        counts[class_dir.name] = len(files)
        for path in files:
            seen.add(hashlib.md5(path.read_bytes()).hexdigest())
    return counts, seen


def split_dataset(all_dir, train_dir, val_dir, seed, val_ratio):
    for class_dir in sorted(all_dir.iterdir()):
        if not class_dir.is_dir():
            continue
        files = sorted(class_dir.glob("*.jpg"))
        random.Random(seed).shuffle(files)
        val_count = max(1, min(len(files) - 1, int(len(files) * val_ratio)))
        val_files = files[:val_count]
        train_files = files[val_count:]
        for path in train_files:
            destination = train_dir / class_dir.name / path.name
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(path, destination)
        for path in val_files:
            destination = val_dir / class_dir.name / path.name
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(path, destination)


def main():
    args = parse_args()
    out_dir = pathlib.Path(args.out_dir)
    if args.clean and out_dir.exists():
        shutil.rmtree(out_dir)
    all_dir = out_dir / "all"
    train_dir = out_dir / "train"
    val_dir = out_dir / "val"
    test_dir = out_dir / "test"
    for directory in (all_dir, train_dir, val_dir, test_dir):
        directory.mkdir(parents=True, exist_ok=True)

    if args.resume:
        counts, seen = scan_existing(all_dir)
        test_counts, test_seen = scan_existing(test_dir)
        for directory in (train_dir, val_dir):
            if directory.exists():
                shutil.rmtree(directory)
            directory.mkdir(parents=True, exist_ok=True)
    else:
        counts = {}
        seen = set()
        test_counts = {}
        test_seen = set()

    only = set(args.only.split(",")) if args.only else None
    selected = [s for s in HF_SOURCES if only is None or s["name"] in only]
    saved_total = [0]

    if args.skip_zip:
        for source in selected:
            process_hf(source, all_dir, counts, seen, args.cap, args.seed, saved_total)
    else:
        for source in selected:
            if source["order"] < 30:
                process_hf(source, all_dir, counts, seen, args.cap, args.seed, saved_total)
        process_zip(
            args.zip_path,
            all_dir,
            test_dir,
            counts,
            seen,
            args.cap,
            saved_total,
            test_counts,
            test_seen,
        )
        for source in selected:
            if source["order"] >= 30:
                process_hf(source, all_dir, counts, seen, args.cap, args.seed, saved_total)

    split_dataset(all_dir, train_dir, val_dir, args.seed, args.val_ratio)

    report = {
        "counts": dict(sorted(counts.items())),
        "total": sum(counts.values()),
        "train_total": sum(len(list((train_dir / name).glob("*.jpg"))) for name in counts),
        "val_total": sum(len(list((val_dir / name).glob("*.jpg"))) for name in counts),
        "test_total": sum(len(list(path.glob("*.jpg"))) for path in test_dir.iterdir() if path.is_dir()),
    }
    (out_dir / "counts.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
