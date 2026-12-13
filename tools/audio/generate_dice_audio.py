"""Original synthetic dice clatter candidates. Standard library only.
Run: python generate_dice_audio.py OUTPUT_DIRECTORY
No recorded samples, external inputs, or network access.
"""
import hashlib
import json
import math
import pathlib
import random
import struct
import sys
import wave

RATE = 22050
VARIANTS = {
    "single": (0.42, (0.015, 0.105, 0.195, 0.265)),
    "small": (0.48, (0.012, 0.043, 0.092, 0.143, 0.194, 0.26, 0.33)),
    "large": (0.56, (0.011, 0.029, 0.058, 0.081, 0.112, 0.151, 0.192, 0.23, 0.29, 0.36, 0.41)),
}

def render(duration, impacts, seed):
    rng = random.Random(seed)
    samples = [0.0] * round(duration * RATE)
    for index, onset in enumerate(impacts):
        start = round(onset * RATE)
        strength = (1 - 0.65 * index / len(impacts)) * rng.uniform(0.75, 1.0)
        pitch = rng.uniform(680, 1450)
        previous_noise = 0.0
        for j in range(min(round(0.12 * RATE), len(samples) - start)):
            t = j / RATE
            noise = rng.uniform(-1, 1)
            transient = (noise - previous_noise) * math.exp(-t * 170)
            previous_noise = noise
            resonance = (0.52 * math.sin(2 * math.pi * pitch * t)
                + 0.28 * math.sin(2 * math.pi * pitch * 1.83 * t)
                + 0.2 * math.sin(2 * math.pi * 220 * t)) * math.exp(-t * 65)
            attack = min(1.0, t / 0.0015)
            samples[start + j] += strength * attack * (0.35 * transient + resonance)
    peak = max(abs(x) for x in samples)
    assert peak > 0
    scale = 0.55 / peak
    return b"".join(struct.pack("<h", round(x * scale * 32767)) for x in samples)

def generate(directory):
    directory.mkdir(parents=True, exist_ok=True)
    manifest = {}
    for index, (name, (duration, impacts)) in enumerate(VARIANTS.items()):
        path = directory / ("dice_" + name + ".wav")
        pcm = render(duration, impacts, 1407 + index)
        with wave.open(str(path), "wb") as out:
            out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
            out.writeframes(pcm)
        manifest[path.name] = {"sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
            "frames": len(pcm) // 2, "rate": RATE, "channels": 1, "bits": 16,
            "duration_ms": round(len(pcm) / 2 / RATE * 1000)}
    (directory / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return manifest

if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Specify output directory")
    print(json.dumps(generate(pathlib.Path(sys.argv[1])), indent=2))
