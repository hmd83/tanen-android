#!/usr/bin/env python3
"""
Generate Google Play Console graphic assets for Tanen Android under play-store-assets/:
- icon-512x512.png (512x512 store icon)
- feature-graphic-1024x500-{en,ar,de}.png (1024x500 24-bit RGB, no alpha)
- phone-screenshots/ (8 RGB PNGs >=1080px, aspect ratio <= 2.0)
- tablet-screenshots/ (4 RGB PNGs, aspect ratio <= 2.0)
"""
import os
import shutil
from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.dirname(os.path.abspath(__file__))

BRAIN_DIR = os.environ.get(
    "TANEN_BRAIN_DIR",
    os.path.join(REPO_ROOT, ".conversation-archive", "e4d9b5ac-3ea5-4fe4-95b0-f84dbc190880"),
)
ICON_SRC = os.environ.get(
    "TANEN_ICON_SRC",
    os.path.join(REPO_ROOT, "universal", "dist", "play-store-icon-512.png"),
)

FONT_LATIN_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_LATIN_REG = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONT_AR_BOLD = "/usr/share/fonts/truetype/noto/NotoNaskhArabic-Bold.ttf"
FONT_AR_REG = FONT_AR_BOLD
for cand in (
    "/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf",
    "/usr/share/fonts/truetype/noto/NotoNaskhArabic-Regular.ttf",
):
    if os.path.exists(cand):
        FONT_AR_REG = cand
        break


def save_rgb_png(im, path):
    if im.mode != "RGB":
        bg = Image.new("RGB", im.size, (255, 255, 255))
        if im.mode in ("RGBA", "LA") or ("transparency" in im.info):
            rgba = im.convert("RGBA")
            bg.paste(rgba, mask=rgba.split()[3])
        else:
            bg.paste(im)
        im = bg
    im.save(path, "PNG", optimize=True)


def export_cropped_screenshots():
    phone_dir = os.path.join(OUT_DIR, "phone-screenshots")
    tablet_dir = os.path.join(OUT_DIR, "tablet-screenshots")
    os.makedirs(phone_dir, exist_ok=True)
    os.makedirs(tablet_dir, exist_ok=True)

    portrait_crop = (0, 104, 1080, 2214)       # 1080x2110 (1.954 <= 2.0)
    landscape_crop = (108, 0, 2214, 1080)      # 2106x1080 (1.950 <= 2.0)
    tablet_crop = (0, 32, 1280, 736)           # 1280x704  (1.818 <= 2.0)

    phone_map = [
        ("01-phone-hives-en.png", "s24_en_hives_check.png", portrait_crop),
        ("02-phone-weight-en.png", "s24_en_weight_inline_kg.png", portrait_crop),
        ("03-phone-inspect-en.png", "s24_04_en_inspect_portrait.png", portrait_crop),
        ("04-phone-settings-tls13-en.png", "s24_05_en_settings_portrait.png", portrait_crop),
        ("05-phone-hives-ar.png", "s24_ar_hives_fixed.png", portrait_crop),
        ("06-phone-weight-ar.png", "s24_ar_weight_inline_kg.png", portrait_crop),
        ("07-phone-inspect-de.png", "s24_09_de_inspect_expanded_portrait.png", portrait_crop),
        ("08-phone-cockpit-landscape-en.png", "s24_11_en_weight_landscape.png", landscape_crop),
    ]
    for dst_name, src_name, box in phone_map:
        with Image.open(os.path.join(BRAIN_DIR, src_name)) as im:
            cropped = im.crop(box)
            save_rgb_png(cropped, os.path.join(phone_dir, dst_name))

    tablet_map = [
        ("01-tablet-hives-en.png", "firehd8_12_en_hives_landscape.png", tablet_crop),
        ("02-tablet-weight-en.png", "firehd8_10_en_weight_landscape.png", tablet_crop),
        ("03-tablet-hives-ar.png", "firehd8_01_hives_landscape.png", tablet_crop),
        ("04-tablet-inspect-de.png", "firehd8_de_06_inspect_landscape.png", tablet_crop),
    ]
    for dst_name, src_name, box in tablet_map:
        with Image.open(os.path.join(BRAIN_DIR, src_name)) as im:
            cropped = im.crop(box)
            save_rgb_png(cropped, os.path.join(tablet_dir, dst_name))


def rounded_mask(size, radius):
    mask = Image.new("L", size, 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([0, 0, size[0] - 1, size[1] - 1], radius=radius, fill=255)
    return mask


def text_size(draw, txt, font, direction=None):
    kw = {"font": font}
    if direction:
        kw["direction"] = direction
    l, t, r, b = draw.textbbox((0, 0), txt, **kw)
    return r - l, b - t, l, t


def draw_feature_graphic(lang, out_path):
    W, H = 1024, 500
    canvas = Image.new("RGB", (W, H), (12, 16, 23))
    px = canvas.load()
    for y in range(H):
        t = y / (H - 1)
        r = int(12 + 12 * t)
        g = int(16 + 18 * t)
        b = int(23 + 28 * t)
        for x in range(W):
            s = x / (W - 1)
            px[x, y] = (r + int(6 * (1 - s)), g + int(6 * (1 - s)), b + int(10 * (1 - s)))

    draw = ImageDraw.Draw(canvas, "RGBA")

    # Subtle telemetry grid + golden weight curve backdrop
    for gy in (120, 210, 300, 390):
        draw.line([(40, gy), (W - 40, gy)], fill=(255, 255, 255, 14), width=1)
    curve_pts = [
        (0, 420), (90, 405), (180, 412), (270, 388), (360, 396),
        (450, 360), (540, 372), (630, 344), (720, 355), (840, 330), (1024, 340),
    ]
    poly_pts = curve_pts + [(1024, 500), (0, 500)]
    draw.polygon(poly_pts, fill=(240, 165, 0, 22))
    draw.line(curve_pts, fill=(240, 165, 0, 95), width=4)

    rtl = (lang == "ar")
    # Load framed device preview on right (EN/DE) or left (AR)
    preview_rel = "phone-screenshots/06-phone-weight-ar.png" if rtl else "phone-screenshots/02-phone-weight-en.png"
    with Image.open(os.path.join(OUT_DIR, preview_rel)) as scr:
        frame_w, frame_h = 224, 412
        inner_w, inner_h = 208, 396
        scr_resized = scr.resize((inner_w, inner_h), Image.Resampling.LANCZOS)

    fx = 74 if rtl else (W - 74 - frame_w)
    fy = (H - frame_h) // 2
    draw.rounded_rectangle([fx + 6, fy + 8, fx + frame_w + 6, fy + frame_h + 8], radius=26, fill=(0, 0, 0, 130))
    draw.rounded_rectangle([fx, fy, fx + frame_w, fy + frame_h], radius=24, fill=(28, 38, 56, 255), outline=(240, 165, 0, 180), width=2)
    mask = rounded_mask((inner_w, inner_h), 18)
    canvas.paste(scr_resized, (fx + 8, fy + 8), mask)
    draw = ImageDraw.Draw(canvas, "RGBA")

    # Icon + brand block (safe zone opposite the phone card)
    with Image.open(os.path.join(OUT_DIR, "icon-512x512.png")) as ico:
        ico_sz = 92
        ico_res = ico.convert("RGB").resize((ico_sz, ico_sz), Image.Resampling.LANCZOS)
        ico_mask = rounded_mask((ico_sz, ico_sz), 22)

    title_font = ImageFont.truetype(FONT_LATIN_BOLD, 62)
    if lang == "ar":
        sub_font = ImageFont.truetype(FONT_AR_BOLD, 31, layout_engine=ImageFont.Layout.RAQM)
        sub2_font = ImageFont.truetype(FONT_AR_REG, 22, layout_engine=ImageFont.Layout.RAQM)
        pill_ar_font = ImageFont.truetype(FONT_AR_BOLD, 19, layout_engine=ImageFont.Layout.RAQM)
        pill_lat_font = ImageFont.truetype(FONT_LATIN_BOLD, 19)
        headline = "فحص ميداني سريع لخلايا النحل"
        subline = "خفيف، سريع، ويعمل دون إنترنت في المنحل"
        pills = [("TLS 1.3", pill_lat_font, None), ("عربي، ألماني، إنجليزي", pill_ar_font, "rtl"), ("tanen.eu & beep.nl", pill_lat_font, None)]
    elif lang == "de":
        sub_font = ImageFont.truetype(FONT_LATIN_BOLD, 28)
        sub2_font = ImageFont.truetype(FONT_LATIN_REG, 21)
        pill_lat_font = ImageFont.truetype(FONT_LATIN_BOLD, 19)
        headline = "Schnelle Offline-Bienenkontrolle"
        subline = "Leichtgewichtige App für den Einsatz am Stand"
        pills = [("TLS 1.3", pill_lat_font, None), ("DE · EN · AR", pill_lat_font, None), ("tanen.eu & beep.nl", pill_lat_font, None)]
    else:
        sub_font = ImageFont.truetype(FONT_LATIN_BOLD, 29)
        sub2_font = ImageFont.truetype(FONT_LATIN_REG, 21)
        pill_lat_font = ImageFont.truetype(FONT_LATIN_BOLD, 19)
        headline = "Fast Offline Beehive Inspections"
        subline = "Lightweight native field client for beekeepers"
        pills = [("TLS 1.3", pill_lat_font, None), ("EN · DE · AR", pill_lat_font, None), ("tanen.eu & beep.nl", pill_lat_font, None)]

    if rtl:
        anchor_r = W - 76
        ico_x, ico_y = anchor_r - ico_sz, 78
        canvas.paste(ico_res, (ico_x, ico_y), ico_mask)
        draw.rounded_rectangle([ico_x, ico_y, ico_x + ico_sz, ico_y + ico_sz], radius=22, outline=(240, 165, 0, 220), width=2)

        tw, th, tl, tt = text_size(draw, "Tanen", title_font)
        draw.text((ico_x - 22 - tw - tl, ico_y + (ico_sz - th) // 2 - tt - 4), "Tanen", font=title_font, fill=(255, 255, 255, 255))

        hw, hh, hl, ht = text_size(draw, headline, sub_font, direction="rtl")
        draw.text((anchor_r - hw - hl, 206 - ht), headline, font=sub_font, fill=(240, 165, 0, 255), direction="rtl")

        sw, sh, sl, st = text_size(draw, subline, sub2_font, direction="rtl")
        draw.text((anchor_r - sw - sl, 268 - st), subline, font=sub2_font, fill=(214, 224, 240, 255), direction="rtl")

        cx = anchor_r
        py = 342
        for txt, pf, pdir in pills:
            pw, ph, pl, pt = text_size(draw, txt, pf, direction=pdir)
            box_w = pw + 32
            box_h = 44
            bx0 = cx - box_w
            draw.rounded_rectangle([bx0, py, cx, py + box_h], radius=22, fill=(25, 36, 54, 240), outline=(240, 165, 0, 190), width=2)
            kw = {"font": pf, "fill": (255, 244, 214, 255)}
            if pdir:
                kw["direction"] = pdir
            draw.text((bx0 + (box_w - pw) // 2 - pl, py + (box_h - ph) // 2 - pt - 1), txt, **kw)
            cx = bx0 - 14
    else:
        anchor_l = 76
        ico_x, ico_y = anchor_l, 78
        canvas.paste(ico_res, (ico_x, ico_y), ico_mask)
        draw.rounded_rectangle([ico_x, ico_y, ico_x + ico_sz, ico_y + ico_sz], radius=22, outline=(240, 165, 0, 220), width=2)

        tw, th, tl, tt = text_size(draw, "Tanen", title_font)
        draw.text((ico_x + ico_sz + 22 - tl, ico_y + (ico_sz - th) // 2 - tt - 4), "Tanen", font=title_font, fill=(255, 255, 255, 255))

        hw, hh, hl, ht = text_size(draw, headline, sub_font)
        draw.text((anchor_l - hl, 206 - ht), headline, font=sub_font, fill=(240, 165, 0, 255))

        sw, sh, sl, st = text_size(draw, subline, sub2_font)
        draw.text((anchor_l - sl, 264 - st), subline, font=sub2_font, fill=(214, 224, 240, 255))

        cx = anchor_l
        py = 342
        for txt, pf, pdir in pills:
            pw, ph, pl, pt = text_size(draw, txt, pf)
            box_w = pw + 32
            box_h = 44
            bx1 = cx + box_w
            draw.rounded_rectangle([cx, py, bx1, py + box_h], radius=22, fill=(25, 36, 54, 240), outline=(240, 165, 0, 190), width=2)
            draw.text((cx + (box_w - pw) // 2 - pl, py + (box_h - ph) // 2 - pt - 1), txt, font=pf, fill=(255, 244, 214, 255))
            cx = bx1 + 14

    save_rgb_png(canvas, out_path)


def validate_all():
    checked = 0
    ico_p = os.path.join(OUT_DIR, "icon-512x512.png")
    with Image.open(ico_p) as im:
        assert im.size == (512, 512), f"Icon wrong size: {im.size}"
        checked += 1

    for lang in ("en", "ar", "de"):
        fg_p = os.path.join(OUT_DIR, f"feature-graphic-1024x500-{lang}.png")
        with Image.open(fg_p) as im:
            assert im.size == (1024, 500), f"{fg_p} wrong size: {im.size}"
            assert im.mode == "RGB", f"{fg_p} must be RGB (no alpha), got {im.mode}"
            checked += 1

    for sub, min_short in (("phone-screenshots", 1080), ("tablet-screenshots", 704)):
        d = os.path.join(OUT_DIR, sub)
        for fname in sorted(os.listdir(d)):
            if not fname.endswith(".png"):
                continue
            fp = os.path.join(d, fname)
            with Image.open(fp) as im:
                w, h = im.size
                short_s, long_s = min(w, h), max(w, h)
                assert im.mode == "RGB", f"{fp} mode={im.mode}"
                assert 320 <= short_s and long_s <= 3840, f"{fp} out of bounds {im.size}"
                assert short_s >= min_short, f"{fp} short side {short_s} < {min_short}"
                assert (long_s / short_s) <= 2.0, f"{fp} aspect ratio {long_s/short_s:.3f} > 2.0"
                checked += 1
    print(f"Validated {checked} Play Store assets (all RGB/compliant dimensions & aspect ratios).")


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    shutil.copyfile(ICON_SRC, os.path.join(OUT_DIR, "icon-512x512.png"))
    export_cropped_screenshots()
    for lang in ("en", "ar", "de"):
        draw_feature_graphic(lang, os.path.join(OUT_DIR, f"feature-graphic-1024x500-{lang}.png"))
    validate_all()


if __name__ == "__main__":
    main()
