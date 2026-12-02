#!/usr/bin/env python3
"""
Generate launcher icons (TanenBase honey-pot emblem on #F0A500 with #A06D00 border)
and res/raw/cacerts_2026.pem (modern root CAs + live api.tanen.eu chain).
"""
import math
import os
import re
import struct
import subprocess
import zlib

ROOT = os.path.dirname(os.path.abspath(__file__))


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


def dist_point_to_segment(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    wx, wy = px - ax, py - ay
    c1 = wx * vx + wy * vy
    if c1 <= 0:
        return math.hypot(px - ax, py - ay)
    c2 = vx * vx + vy * vy
    if c2 <= c1:
        return math.hypot(px - bx, py - by)
    b = c1 / c2
    return math.hypot(px - (ax + b * vx), py - (ay + b * vy))


def sample_pot_stroke(u, v):
    """
    Honey pot glyph normalized in [0..48] x [8..60] matching tanen.eu SVG:
    <path d="M 12 18 C 12 12, 36 12, 36 18 C 36 22, 32 24, 32 26 C 38 28, 42 34, 42 42 C 42 52, 34 56, 24 56 C 14 56, 6 52, 6 42 C 6 34, 10 28, 16 26 C 16 24, 12 22, 12 18 Z"/>
    """
    pts = []

    def add_cubic(p0, p1, p2, p3, steps=28):
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = (mt**3) * p0[0] + 3 * (mt**2) * t * p1[0] + 3 * mt * (t**2) * p2[0] + (t**3) * p3[0]
            y = (mt**3) * p0[1] + 3 * (mt**2) * t * p1[1] + 3 * mt * (t**2) * p2[1] + (t**3) * p3[1]
            pts.append((x, y))

    # Outline segments
    outline = [
        ((12, 18), (12, 12), (36, 12), (36, 18)),
        ((36, 18), (36, 22), (32, 24), (32, 26)),
        ((32, 26), (38, 28), (42, 34), (42, 42)),
        ((42, 42), (42, 52), (34, 56), (24, 56)),
        ((24, 56), (14, 56), (6, 52), (6, 42)),
        ((6, 42), (6, 34), (10, 28), (16, 26)),
        ((16, 26), (16, 24), (12, 22), (12, 18)),
    ]
    min_d = 999.0
    for seg in outline:
        pts = []
        add_cubic(*seg)
        for i in range(len(pts) - 1):
            d = dist_point_to_segment(u, v, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1])
            if d < min_d:
                min_d = d

    # Rim ellipse: cx=24, cy=18, rx=10, ry=3
    e_pts = []
    for i in range(41):
        ang = 2.0 * math.pi * i / 40.0
        e_pts.append((24.0 + 10.0 * math.cos(ang), 18.0 + 3.0 * math.sin(ang)))
    for i in range(len(e_pts) - 1):
        d = dist_point_to_segment(u, v, e_pts[i][0], e_pts[i][1], e_pts[i + 1][0], e_pts[i + 1][1])
        if d < min_d:
            min_d = d

    # Honey drip curve: M 14 32 Q 18 38 22 32 Q 26 42 30 32
    def add_quad(p0, p1, p2, steps=20):
        qpts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = (mt**2) * p0[0] + 2 * mt * t * p1[0] + (t**2) * p2[0]
            y = (mt**2) * p0[1] + 2 * mt * t * p1[1] + (t**2) * p2[1]
            qpts.append((x, y))
        return qpts

    for qp in [add_quad((14, 32), (18, 38), (22, 32)), add_quad((22, 32), (26, 42), (30, 32))]:
        for i in range(len(qp) - 1):
            d = dist_point_to_segment(u, v, qp[i][0], qp[i][1], qp[i + 1][0], qp[i + 1][1])
            if d < min_d:
                min_d = d

    return min_d


def generate_icon(size, out_path):
    # tanen.eu palette: fill #F0A500, border #A06D00, ink #231800
    bg_fill = (0xF0, 0xA5, 0x00)
    edge_col = (0xA0, 0x6D, 0x00)
    ink_col = (0x23, 0x18, 0x00)

    pad = size * 0.06
    inner = size - 2.0 * pad
    radius = size * 0.22
    border_w = max(2.0, size * 0.065)

    rows = []
    for y in range(size):
        row = bytearray()
        for x in range(size):
            px = x + 0.5
            py = y + 0.5
            # Signed distance to rounded rect [pad..size-pad]
            cx = max(pad + radius, min(size - pad - radius, px))
            cy = max(pad + radius, min(size - pad - radius, py))
            dx = max(0.0, abs(px - size / 2.0) - (inner / 2.0 - radius))
            dy = max(0.0, abs(py - size / 2.0) - (inner / 2.0 - radius))
            sdf = math.hypot(dx, dy) - radius

            if sdf > 0.7:
                row.extend((0, 0, 0, 0))
                continue

            alpha = 255
            if sdf > -0.7:
                alpha = int(max(0.0, min(1.0, (0.7 - sdf) / 1.4)) * 255)

            if sdf > -border_w:
                col = edge_col
            else:
                # Map pixel to SVG space [2..46] x [8..60] with gentle padding
                u = 2.0 + ((px - pad) / inner) * 44.0
                v = 6.0 + ((py - pad) / inner) * 54.0
                d = sample_pot_stroke(u, v)
                if d <= 1.85:
                    col = ink_col
                elif d <= 2.35:
                    t = (2.35 - d) / 0.5
                    col = tuple(int(bg_fill[i] * (1 - t) + ink_col[i] * t) for i in range(3))
                else:
                    col = bg_fill

            row.extend((col[0], col[1], col[2], alpha))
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

    # Fetch live api.tanen.eu chain (includes ISRG Root X1, ISRG Root X2, Root YE, YE1)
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

    # Also inspect local host certs if ISRG files exist
    for extra in ["/etc/ssl/certs/ca-cert-ISRG_Root_X1.pem", "/etc/ssl/certs/ISRG_Root_X1.pem", "/etc/ssl/certs/ISRG_Root_X2.pem"]:
        if os.path.exists(extra):
            with open(extra, "r", encoding="utf-8", errors="ignore") as f:
                collect_pems(f.read())

    with open(out_path, "w", encoding="utf-8") as f:
        f.write("".join(pem_blocks))
    print(f"Generated CA bundle with {len(pem_blocks)} certificates -> {out_path}")


if __name__ == "__main__":
    generate_icon(48, os.path.join(ROOT, "res", "drawable-mdpi", "ic_launcher.png"))
    generate_icon(72, os.path.join(ROOT, "res", "drawable-hdpi", "ic_launcher.png"))
    generate_ca_bundle(os.path.join(ROOT, "res", "raw", "cacerts_2026.pem"))
