import concurrent.futures
import io
import random
import urllib.request
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path("/tmp/opencode/data/nonplant")
TARGET = 1500
WORKERS = 8
URL = "https://picsum.photos/seed/cropdoc{seed}/512/512"


def green_fraction(img):
    hsv = np.asarray(img.convert("HSV"), dtype=np.float32)
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    green = (h >= 45) & (h <= 140) & (s >= 45) & (v >= 30)
    return float(green.mean())


def fetch(seed):
    try:
        req = urllib.request.Request(
            URL.format(seed=seed), headers={"User-Agent": "Mozilla/5.0"}
        )
        with urllib.request.urlopen(req, timeout=25) as response:
            data = response.read()
        img = Image.open(io.BytesIO(data)).convert("RGB")
        if img.width < 256 or img.height < 256:
            return None
        if green_fraction(img) > 0.35:
            return None
        path = OUT / f"picsum_{seed}.jpg"
        img.save(path, "JPEG", quality=88)
        return path
    except Exception:
        return None


def synthetic():
    colors = [
        (255, 255, 255),
        (0, 0, 0),
        (128, 128, 128),
        (200, 180, 150),
        (90, 60, 40),
        (30, 80, 160),
        (180, 40, 40),
    ]
    for i, color in enumerate(colors):
        Image.new("RGB", (512, 512), color).save(OUT / f"solid_{i}.jpg", quality=88)
    rng = np.random.default_rng(42)
    for i in range(80):
        arr = rng.integers(0, 256, (512, 512, 3), dtype=np.uint8)
        Image.fromarray(arr).save(OUT / f"noise_{i}.jpg", quality=85)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for p in OUT.glob("*.jpg"):
        p.unlink()
    synthetic()
    seeds = list(range(1, 6001))
    random.Random(42).shuffle(seeds)
    accepted = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
        futures = {pool.submit(fetch, seed): seed for seed in seeds[:2500]}
        for future in concurrent.futures.as_completed(futures):
            if future.result() is not None:
                accepted += 1
                if accepted >= TARGET:
                    for pending in futures:
                        pending.cancel()
                    break
    print(f"accepted {accepted} non-plant images, total {len(list(OUT.glob('*.jpg')))}")


if __name__ == "__main__":
    main()
