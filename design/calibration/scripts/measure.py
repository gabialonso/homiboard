#!/usr/bin/env python3
"""Measures the glass of the control center: measure.py <folder with cc_yes_{black,white,edge}.png> <density>

Boxes are for a 1268 px wide screen. Needs numpy, pillow and scipy.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy.optimize import curve_fit, least_squares
from scipy.special import erf

folder, density = Path(sys.argv[1]), float(sys.argv[2])
black, white, edge = (np.asarray(Image.open(folder / f"cc_yes_{p}.png").convert("RGB")).astype(float)
                      for p in ("black", "white", "edge"))
BACKGROUND = (30, 1500, 85, 2000)
SURFACES = {"dark": (320, 745, 560, 835), "light": (190, 442, 540, 478)}
CARD = (106, 708, 610, 1212)  # left, top, right, bottom of the media card, roughly


def median(image, box):
    x0, y0, x1, y1 = box
    return np.median(image[y0:y1, x0:x1].reshape(-1, 3), axis=0)


def surface(box):
    """The system dims what is behind, so compare with the background as it is seen next to the surface."""
    cb, cw, bb, bw = median(black, box), median(white, box), median(black, BACKGROUND), median(white, BACKGROUND)
    alpha = 1 - (cw - cb) / (bw - bb)
    return {"over_black": cb.tolist(), "over_white": cw.tolist(), "background": [bb.tolist(), bw.tolist()],
            "alpha": alpha.round(3).tolist(), "color": ((cb - (1 - alpha) * bb) / alpha).round(1).tolist()}


def esf(x, x0, sigma, lo, hi):
    return lo + (hi - lo) * 0.5 * (1 + erf((x - x0) / (sigma * np.sqrt(2))))


def sigma(image, y0, y1):
    profile = image[y0:y1].mean(axis=(0, 2))
    x = np.arange(len(profile), dtype=float)
    p, _ = curve_fit(esf, x, profile, p0=[len(x) / 2, 50, profile.min(), profile.max()])
    return {"sigma_px": round(abs(p[1]), 1), "sigma_dp": round(abs(p[1]) / density, 1),
            "rms": round(float(np.sqrt(np.mean((esf(x, *p) - profile) ** 2))), 2)}


def radius(image):
    """Outermost lit pixel of each row in the top left corner, fitted to a circle."""
    grey, (left, top, _, _) = image.mean(axis=2), CARD
    base, points = grey[1500:2000, 30:85].mean(), []
    for y in range(top + 4, top + 60):
        hit = np.nonzero(grey[y, left - 12:left + 130] > base + 8)[0]
        if len(hit):
            points.append((left - 12 + hit[0], y))
    p = np.array(points, dtype=float)
    fit = least_squares(lambda c: np.hypot(p[:, 0] - c[0], p[:, 1] - c[1]) - c[2], [left + 70, top + 70, 70])
    return {"radius_px": round(fit.x[2], 1), "radius_dp": round(fit.x[2] / density, 1),
            "rms_px": round(float(np.sqrt(np.mean(fit.fun ** 2))), 2)}


def rim(image):
    """Brightness across the top and the left edge of the card, relative to the surface inside."""
    grey, (left, top, right, bottom) = image.mean(axis=2), CARD
    middle_x, middle_y = (left + right) // 2, (top + bottom) // 2
    return {"top": grey[top - 6:top + 14, middle_x - 60:middle_x + 60].mean(axis=1).round(0).tolist(),
            "left": grey[middle_y - 40:middle_y + 40, left - 6:left + 14].mean(axis=0).round(0).tolist(),
            "bottom": grey[bottom - 10:bottom + 8, middle_x - 60:middle_x + 60].mean(axis=1).round(0).tolist()}


print(json.dumps({"surface": {k: surface(v) for k, v in SURFACES.items()}, "blur": sigma(edge, 2560, 2700),
                  "corner": {"black": radius(black), "white": radius(white)},
                  "rim": {"black": rim(black), "white": rim(white)}}, indent=1))
