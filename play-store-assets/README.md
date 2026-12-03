# Tanen — Google Play Console Store Assets

Pre-formatted, policy-compliant visual assets ready for direct upload to **Google Play Console -> Grow -> Store presence -> Main store listing** (`24-bit RGB` PNGs without alpha channels on feature graphics & screenshots; `aspect ratio <= 2.0`).

| File | Play Console Slot | Dimensions | Color Format | Source / Device |
| --- | --- | --- | --- | --- |
| `icon-512x512.png` | App icon | `512 × 512` | PNG | Generated store icon (`tanen.eu`) |
| `feature-graphic-1024x500-en.png` | Feature graphic (`en-US` / `en-GB`) | `1024 × 500` | `RGB` (24-bit) | Composite banner |
| `feature-graphic-1024x500-ar.png` | Feature graphic (`ar`) | `1024 × 500` | `RGB` (24-bit) | Composite RTL Arabic banner |
| `feature-graphic-1024x500-de.png` | Feature graphic (`de-DE`) | `1024 × 500` | `RGB` (24-bit) | Composite German banner |
| `phone-screenshots/01-phone-hives-en.png` | Phone screenshot 1 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`EN` Hives) |
| `phone-screenshots/02-phone-weight-en.png` | Phone screenshot 2 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`EN` Weight & Chart) |
| `phone-screenshots/03-phone-inspect-en.png` | Phone screenshot 3 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`EN` Inspection) |
| `phone-screenshots/04-phone-settings-tls13-en.png` | Phone screenshot 4 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`EN` Settings & TLS 1.3) |
| `phone-screenshots/05-phone-hives-ar.png` | Phone screenshot 5 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`AR` RTL Hives) |
| `phone-screenshots/06-phone-weight-ar.png` | Phone screenshot 6 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`AR` Single-Screen Weight) |
| `phone-screenshots/07-phone-inspect-de.png` | Phone screenshot 7 | `1080 × 2110` | `RGB` (24-bit) | Samsung Galaxy S24 (`DE` Checklist) |
| `phone-screenshots/08-phone-cockpit-landscape-en.png` | Phone screenshot 8 | `2106 × 1080` | `RGB` (24-bit) | Samsung Galaxy S24 (`EN` Landscape Cockpit) |
| `tablet-screenshots/01-tablet-hives-en.png` | 7"/10" Tablet screenshot 1 | `1280 × 704` | `RGB` (24-bit) | Fire HD 8 (`EN` Hives Landscape) |
| `tablet-screenshots/02-tablet-weight-en.png` | 7"/10" Tablet screenshot 2 | `1280 × 704` | `RGB` (24-bit) | Fire HD 8 (`EN` Weight Cockpit) |
| `tablet-screenshots/03-tablet-hives-ar.png` | 7"/10" Tablet screenshot 3 | `1280 × 704` | `RGB` (24-bit) | Fire HD 8 (`AR` RTL Hives) |
| `tablet-screenshots/04-tablet-inspect-de.png` | 7"/10" Tablet screenshot 4 | `1280 × 704` | `RGB` (24-bit) | Fire HD 8 (`DE` Inspection Cockpit) |

To regenerate after new live captures:

```bash
python3 play-store-assets/generate_play_store_assets.py
```
