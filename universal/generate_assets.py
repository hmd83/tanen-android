#!/usr/bin/env python3
"""
Generate adaptive + legacy Android launcher icons (all Play Store & device densities),
Google Play 512x512 store icon, and res/raw/cacerts_2026.pem.
"""
import math
import os
import re
import struct
import subprocess
import zlib

ROOT = os.path.dirname(os.path.abspath(__file__))


def _build_stroke_segments():
    segs = []

    def add_cubic(p0, p1, p2, p3, steps=24):
        pts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = (mt**3) * p0[0] + 3 * (mt**2) * t * p1[0] + 3 * mt * (t**2) * p2[0] + (t**3) * p3[0]
            y = (mt**3) * p0[1] + 3 * (mt**2) * t * p1[1] + 3 * mt * (t**2) * p2[1] + (t**3) * p3[1]
            pts.append((x, y))
        for i in range(len(pts) - 1):
            ax, ay = pts[i]
            bx, by = pts[i + 1]
            vx, vy = bx - ax, by - ay
            segs.append((ax, ay, vx, vy, vx * vx + vy * vy))

    outline = [
        ((12, 18), (12, 12), (36, 12), (36, 18)),
        ((36, 18), (36, 22), (32, 24), (32, 26)),
        ((32, 26), (38, 28), (42, 34), (42, 42)),
        ((42, 42), (42, 52), (34, 56), (24, 56)),
        ((24, 56), (14, 56), (6, 52), (6, 42)),
        ((6, 42), (6, 34), (10, 28), (16, 26)),
        ((16, 26), (16, 24), (12, 22), (12, 18)),
    ]
    for s in outline:
        add_cubic(*s)

    e_pts = [(24.0 + 10.0 * math.cos(2.0 * math.pi * i / 36.0),
              18.0 + 3.0 * math.sin(2.0 * math.pi * i / 36.0)) for i in range(37)]
    for i in range(len(e_pts) - 1):
        ax, ay = e_pts[i]
        bx, by = e_pts[i + 1]
        vx, vy = bx - ax, by - ay
        segs.append((ax, ay, vx, vy, vx * vx + vy * vy))

    def add_quad(p0, p1, p2, steps=16):
        qpts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = (mt**2) * p0[0] + 2 * mt * t * p1[0] + (t**2) * p2[0]
            y = (mt**2) * p0[1] + 2 * mt * t * p1[1] + (t**2) * p2[1]
            qpts.append((x, y))
        for i in range(len(qpts) - 1):
            ax, ay = qpts[i]
            bx, by = qpts[i + 1]
            vx, vy = bx - ax, by - ay
            segs.append((ax, ay, vx, vy, vx * vx + vy * vy))

    add_quad((14, 32), (18, 38), (22, 32))
    add_quad((22, 32), (26, 42), (30, 32))
    return tuple(segs)


_STROKE_SEGS = _build_stroke_segments()


def write_png(path, width, height, rgba_rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for row in rgba_rows:
        raw.append(0)
        raw.extend(row)

    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )
    with open(path, "wb") as f:
        f.write(png)


def sample_pot_stroke(u, v):
    if u < 3.0 or u > 45.0 or v < 10.0 or v > 59.0:
        return 99.0
    min_d2 = 9999.0
    for ax, ay, vx, vy, c2 in _STROKE_SEGS:
        wx = u - ax
        wy = v - ay
        c1 = wx * vx + wy * vy
        if c1 <= 0.0:
            d2 = wx * wx + wy * wy
        elif c2 <= c1:
            dx = wx - vx
            dy = wy - vy
            d2 = dx * dx + dy * dy
        else:
            b = c1 / c2
            dx = wx - b * vx
            dy = wy - b * vy
            d2 = dx * dx + dy * dy
        if d2 < min_d2:
            min_d2 = d2
    return math.sqrt(min_d2)


def generate_legacy_icon(size, out_path, is_round=False, full_bleed=False):
    bg_fill = (0xF0, 0xA5, 0x00)
    edge_col = (0xA0, 0x6D, 0x00)
    ink_col = (0x23, 0x18, 0x00)

    pad = 0.0 if full_bleed else size * 0.06
    inner = size - 2.0 * pad
    radius = (inner / 2.0) if is_round else (size * 0.22 if not full_bleed else 0.0)
    border_w = 0.0 if full_bleed else max(2.0, size * 0.065)
    half = size / 2.0
    rad_box = inner / 2.0 - radius

    rows = []
    for y in range(size):
        row = bytearray()
        py = y + 0.5
        v = 6.0 + ((py - pad) / inner) * 54.0
        dy_box = max(0.0, abs(py - half) - rad_box)
        for x in range(size):
            px = x + 0.5
            if full_bleed:
                sdf = -999.0
            else:
                dx_box = max(0.0, abs(px - half) - rad_box)
                sdf = math.hypot(dx_box, dy_box) - radius

            if sdf > 0.7:
                row.extend((0, 0, 0, 0))
                continue

            alpha = 255
            if sdf > -0.7:
                alpha = int(max(0.0, min(1.0, (0.7 - sdf) / 1.4)) * 255)

            if border_w > 0 and sdf > -border_w:
                col = edge_col
            else:
                u = 2.0 + ((px - pad) / inner) * 44.0
                d = sample_pot_stroke(u, v)
                if d <= 1.85:
                    col = ink_col
                elif d <= 2.35:
                    t = (2.35 - d) / 0.5
                    col = (
                        int(bg_fill[0] * (1 - t) + ink_col[0] * t),
                        int(bg_fill[1] * (1 - t) + ink_col[1] * t),
                        int(bg_fill[2] * (1 - t) + ink_col[2] * t),
                    )
                else:
                    col = bg_fill

            row.extend((col[0], col[1], col[2], alpha))
        rows.append(bytes(row))
    write_png(out_path, size, size, rows)


def generate_adaptive_foreground(size, out_path):
    """108dp canvas where the safe-zone glyph occupies the center ~58%."""
    ink_col = (0x23, 0x18, 0x00)
    pad = size * 0.21
    inner = size - 2.0 * pad

    rows = []
    for y in range(size):
        row = bytearray()
        py = y + 0.5
        v = 6.0 + ((py - pad) / inner) * 54.0
        in_y = (pad * 0.7 <= py <= size - pad * 0.7)
        for x in range(size):
            if not in_y:
                row.extend((0, 0, 0, 0))
                continue
            px = x + 0.5
            if px < pad * 0.7 or px > size - pad * 0.7:
                row.extend((0, 0, 0, 0))
                continue
            u = 2.0 + ((px - pad) / inner) * 44.0
            d = sample_pot_stroke(u, v)
            if d <= 1.85:
                row.extend((ink_col[0], ink_col[1], ink_col[2], 255))
            elif d <= 2.35:
                t = max(0.0, min(1.0, (2.35 - d) / 0.5))
                row.extend((ink_col[0], ink_col[1], ink_col[2], int(t * 255)))
            else:
                row.extend((0, 0, 0, 0))
        rows.append(bytes(row))
    write_png(out_path, size, size, rows)


def generate_ca_bundle(out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    pem_blocks = []
    seen = set()

    def collect_pems(text):
        for match in re.findall(
            r"-----BEGIN CERTIFICATE-----\s+.*?\s+-----END CERTIFICATE-----",
            text,
            flags=re.DOTALL,
        ):
            norm = match.strip() + "\n"
            if norm not in seen:
                seen.add(norm)
                pem_blocks.append(norm)

    sys_bundle = "/etc/ssl/certs/ca-certificates.crt"
    if os.path.exists(sys_bundle):
        with open(sys_bundle, "r", encoding="utf-8", errors="ignore") as f:
            collect_pems(f.read())

    try:
        res = subprocess.run(
            ["openssl", "s_client", "-connect", "api.tanen.eu:443", "-servername", "api.tanen.eu", "-showcerts"],
            input=b"",
            capture_output=True,
            timeout=10,
        )
        collect_pems(res.stdout.decode("utf-8", errors="ignore"))
    except Exception as e:
        print("Warning: could not fetch live api.tanen.eu chain:", e)

    for extra in ["/etc/ssl/certs/ca-cert-ISRG_Root_X1.pem", "/etc/ssl/certs/ISRG_Root_X1.pem", "/etc/ssl/certs/ISRG_Root_X2.pem"]:
        if os.path.exists(extra):
            with open(extra, "r", encoding="utf-8", errors="ignore") as f:
                collect_pems(f.read())

    with open(out_path, "w", encoding="utf-8") as f:
        f.write("".join(pem_blocks))
    print(f"Generated CA bundle with {len(pem_blocks)} certificates -> {out_path}")


if __name__ == "__main__":
    legacy_buckets = [
        ("mipmap-mdpi", 48, 108),
        ("mipmap-tvdpi", 64, 144),
        ("mipmap-hdpi", 72, 162),
        ("mipmap-xhdpi", 96, 216),
        ("mipmap-xxhdpi", 144, 324),
        ("mipmap-xxxhdpi", 192, 432),
    ]
    for folder, px, fg_px in legacy_buckets:
        generate_legacy_icon(px, os.path.join(ROOT, "res", folder, "ic_launcher.png"), is_round=False)
        generate_legacy_icon(px, os.path.join(ROOT, "res", folder, "ic_launcher_round.png"), is_round=True)
        generate_adaptive_foreground(fg_px, os.path.join(ROOT, "res", folder, "ic_launcher_foreground.png"))

    generate_legacy_icon(512, os.path.join(ROOT, "dist", "play-store-icon-512.png"), is_round=False, full_bleed=True)
    generate_ca_bundle(os.path.join(ROOT, "res", "raw", "cacerts_2026.pem"))
    print("Generated all mipmap icons, adaptive foregrounds, and dist/play-store-icon-512.png")
