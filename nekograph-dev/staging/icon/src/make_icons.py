"""LEGACY - DO NOT RUN. Generates icons from the WRONG early-concept logo
(separate floating ears + dotted trail). The shipped brand mark is the fused
cat-face+paperplane in res/mipmap-*/ic_launcher_foreground.png and
res/drawable-nodpi/splash_kitty.png; this script and its master predate it
and regenerating from here would ship the wrong logo again (already happened
twice on 2026-07-06). Kept only as history."""
import os
from PIL import Image, ImageDraw, ImageOps

HERE = os.path.dirname(os.path.abspath(__file__))
MASTER = os.path.join(HERE, "WRONG-old-concept-DO-NOT-USE.png")
raise SystemExit("LEGACY script - the master logo it uses is the wrong design. See docstring.")
OUT = os.path.join(HERE, "android-icons")
BG = (255, 255, 255, 255)          # icon background (white)
FG = (17, 17, 17)                  # logo ink (near-black)

# --- derive transparent black logo (alpha = darkness) ---
src = Image.open(MASTER).convert("L")          # luminance
alpha = ImageOps.invert(src)                   # white->0 alpha, black->255
logo = Image.new("RGBA", src.size, FG + (0,))
logo.putalpha(alpha)
bbox = alpha.getbbox()
logo = logo.crop(bbox)                          # trim to content

def fit(canvas_px, content_frac):
    """Return the logo scaled to content_frac of canvas, centered on transparent."""
    target = int(canvas_px * content_frac)
    w, h = logo.size
    s = target / max(w, h)
    r = logo.resize((max(1, int(w*s)), max(1, int(h*s))), Image.LANCZOS)
    c = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    c.paste(r, ((canvas_px - r.width)//2, (canvas_px - r.height)//2), r)
    return c

def on_bg(canvas_px, content_frac, bg):
    base = Image.new("RGBA", (canvas_px, canvas_px), bg)
    base.alpha_composite(fit(canvas_px, content_frac))
    return base

def rounded(img, radius_frac=0.22):
    s = img.size[0]
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, s, s], int(s*radius_frac), fill=255)
    out = img.copy(); out.putalpha(mask); return out

def circle(img):
    s = img.size[0]
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).ellipse([0, 0, s, s], fill=255)
    out = img.copy(); out.putalpha(mask); return out

# density: (mipmap dir, legacy px, adaptive px)
DENS = [("mdpi",48,108),("hdpi",72,162),("xhdpi",96,216),("xxhdpi",144,324),("xxxhdpi",192,432)]

for name, legacy, adaptive in DENS:
    d = os.path.join(OUT, f"mipmap-{name}"); os.makedirs(d, exist_ok=True)
    # legacy square icon (white bg, black logo ~72%)
    on_bg(legacy, 0.72, BG).save(os.path.join(d, "ic_launcher.png"))
    # round icon
    circle(on_bg(legacy, 0.66, BG)).save(os.path.join(d, "ic_launcher_round.png"))
    # adaptive foreground (transparent, logo in ~60% safe zone) + solid background
    fit(adaptive, 0.60).save(os.path.join(d, "ic_launcher_foreground.png"))
    Image.new("RGBA", (adaptive, adaptive), BG).save(os.path.join(d, "ic_launcher_background.png"))

# Play Store 512 + preview (masked squircle look)
os.makedirs(OUT, exist_ok=True)
on_bg(512, 0.72, BG).save(os.path.join(OUT, "play_store_512.png"))
prev = Image.new("RGBA", (1100, 560), (245,245,247,255))
prev.alpha_composite(rounded(on_bg(360, 0.66, BG)).resize((360,360)), (90, 100))
prev.alpha_composite(circle(on_bg(360, 0.60, BG)).resize((360,360)), (640, 100))
d = ImageDraw.Draw(prev)
d.text((150, 480), "rounded (launcher)", fill=(30,30,30))
d.text((700, 480), "circle (adaptive)", fill=(30,30,30))
prev.convert("RGB").save(os.path.join(OUT, "_icon_preview.png"))
print("icons written to", OUT)
