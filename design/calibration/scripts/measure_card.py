#!/usr/bin/env python3
"""Measures a glass card of the system: measure_card.py <folder with nt_{plain,yes}_{black,white,edge,stripes}.png> <density>

Captured with the test screen (CalibrationActivity) behind the card. Boxes are for a 1268 px wide screen.
Needs numpy, pillow and scipy.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy.optimize import curve_fit, least_squares
from scipy.special import erf

folder, density = Path(sys.argv[1]), float(sys.argv[2])
load = lambda name: np.asarray(Image.open(folder / f"nt_{name}.png").convert("RGB")).astype(float)
black, white, edge, stripes, plain = (load(n) for n in ("yes_black", "yes_white", "yes_edge", "yes_stripes", "plain_stripes"))
LUMA = np.array([0.2126, 0.7152, 0.0722])
BELOW = slice(900, 2600)  # rows of the dimmed background, without anything on it

# the outline: where the card differs from the background on black
grey = black.mean(axis=2)
base = np.median(grey[BELOW])
cols = np.nonzero(grey[560] > base + 6)[0]
left, right = cols[0], cols[-1] + 1
rows = np.nonzero(grey[380:900, 1000] > base + 6)[0] + 380
top, bottom = rows[0], rows[-1] + 1
CLEAR = slice(left + 12, left + 45)  # columns of the card without text


def matte(cb, cw, bb, bw):
    alpha = 1 - (cw - cb) / (bw - bb)
    return {"alpha": alpha.round(3).tolist(), "color": ((cb - (1 - alpha) * bb) / alpha).round(1).tolist()}


def esf(x, x0, sigma, lo, hi):
    return lo + (hi - lo) * 0.5 * (1 + erf((x - x0) / (sigma * np.sqrt(2))))


def sigma(y0, y1):
    profile = edge[y0:y1].mean(axis=(0, 2))[200:1068]
    x = np.arange(len(profile), dtype=float)
    p, _ = curve_fit(esf, x, profile, p0=[len(x) / 2, 50, profile.min(), profile.max()])
    return {"px": round(abs(p[1]), 1), "dp": round(abs(p[1]) / density, 1), "rms": round(float(np.sqrt(np.mean((esf(x, *p) - profile) ** 2))), 2)}


def saturation(source, target):
    """target = a * source + b * luminance(source) + c, the same for all channels"""
    lum = np.repeat((source @ LUMA)[:, None], 3, axis=1)
    m = np.stack([source.ravel(), lum.ravel(), np.ones(source.size)], axis=1)
    (a, b, c), *_ = np.linalg.lstsq(m, target.ravel(), rcond=None)
    return {"saturation": round(a / (a + b), 2), "passes": round(a + b, 3), "adds": round(c, 1),
            "rms": round(float(np.sqrt(np.mean((m @ [a, b, c] - target.ravel()) ** 2))), 1)}


def radius():
    points = []
    for y in range(top + 3, top + 60):
        hit = np.nonzero(grey[y, left - 3:left + 160] > base + 6)[0]
        points.append((left - 3 + hit[0], y))
    p = np.array(points, dtype=float)
    fit = least_squares(lambda c: np.hypot(p[:, 0] - c[0], p[:, 1] - c[1]) - c[2], [left + 80, top + 80, 80])
    return {"px": round(fit.x[2], 1), "dp": round(fit.x[2] / density, 1), "rms_px": round(float(np.sqrt(np.mean(fit.fun ** 2))), 2)}


def rim(image, r):
    """Strongest light in 12 directions clockwise from the top, as alpha of white over the surface further inside, and its profile."""
    g, alphas, profiles = image.mean(axis=2), [], []
    for i in range(12):
        a = 2 * np.pi * i / 12
        dx, dy = np.sin(a), -np.cos(a)
        # middle of the sides for the straight parts, the corner arc for the others
        cx = (left + right) / 2 if abs(dx) < 1e-6 else (right - r if dx > 0 else left + r)
        cy = (top + bottom) / 2 if abs(dy) < 1e-6 else (bottom - r if dy > 0 else top + r)
        ex, ey = (cx + r * dx, cy + r * dy)
        if abs(dx) < 1e-6: ey = top if dy < 0 else bottom
        if abs(dy) < 1e-6: ex = right if dx > 0 else left
        line = np.array([g[int(np.clip(ey - dy * d, 0, 2755)), int(np.clip(ex - dx * d, 0, 1267))] for d in np.arange(0, 18)])
        inside = np.median(line[13:])
        light = (line - inside) / (255 - inside)
        alphas.append(round(float(light[:8].max()), 3))
        profiles.append(light)
    mean = np.mean(profiles, axis=0)
    return {"alpha": alphas, "profile": (mean / mean.max()).round(2).tolist()}


def grain(image, box):
    y0, y1, x0, x1 = box
    d = np.diff(image[y0:y1, x0:x1].mean(axis=2), axis=1)
    return round(float(d.std() / 2 ** 0.5), 2)


bb, bw = np.median(black[BELOW, 300:900], axis=(0, 1)), np.median(white[BELOW, 300:900], axis=(0, 1))
part = lambda image, y0, y1: np.median(image[y0:y1, CLEAR], axis=(0, 1))
h = bottom - top
r = radius()
ys = np.arange(top + 90, bottom - 90)  # rows of the card on the stripes, away from the rim
column = lambda image, ys, cs: np.median(image[ys][:, cs], axis=1)
print(json.dumps({
    "box": [int(v) for v in (left, top, right, bottom)],
    "dim behind": matte(bb, bw, np.zeros(3), np.full(3, 255.)),
    "card on the dimmed background": {k: matte(part(black, y, y + 12), part(white, y, y + 12), bb, bw)
                                      for k, y in (("top", top + 95), ("middle", (top + bottom) // 2), ("bottom", bottom - 107))},
    "card on the app": {k: matte(part(black, y, y + 12), part(white, y, y + 12), np.zeros(3), np.full(3, 255.))
                        for k, y in (("top", top + 95), ("middle", (top + bottom) // 2), ("bottom", bottom - 107))},
    "saturation": {"background on the app": saturation(column(plain, np.arange(1000, 2500, 7), slice(300, 900)),
                                                       column(stripes, np.arange(1000, 2500, 7), slice(300, 900)))},
    "blur": {"background": sigma(1500, 2000), "card": sigma(top + 14, top + 30)},
    "corner": r, "rim": {"black": rim(black, r["px"]), "white": rim(white, r["px"])},
    "grain": {"black": grain(black, (top + 90, bottom - 90, left + 12, left + 45)), "white": grain(white, (top + 90, bottom - 90, left + 12, left + 45)),
              "background": grain(white, (1500, 1700, 300, 900))},
}, indent=1))
