#!/usr/bin/env python3
"""Renders the animated previews used by the README's animation section.

The app itself is the source of truth; these GIFs are hand-drawn approximations
of the same timings (durations, delays, curves) taken from
app/src/main/java/com/clonew50/ytdl/util/AnimationUtil.kt and res/anim/*.xml.

Run:  python3 docs/animations/generate_previews.py
"""

import math
import os
import random

from PIL import Image, ImageDraw, ImageFont

W, H = 360, 640
S = 2  # supersampling factor
FPS = 25
FRAME_MS = 1000 // FPS

BG = (13, 13, 17)
SURFACE = (25, 25, 32)
SURFACE_2 = (33, 33, 42)
TEXT = (235, 235, 238)
MUTED = (148, 150, 160)
ACCENT = (219, 46, 46)
ACCENT_2 = (245, 158, 11)
GREEN = (52, 199, 123)

FONT_DIR = "/usr/share/fonts/truetype/dejavu"
FONT_REG = os.path.join(FONT_DIR, "DejaVuSans.ttf")
FONT_BOLD = os.path.join(FONT_DIR, "DejaVuSans-Bold.ttf")


def font(size, bold=False):
    return ImageFont.truetype(FONT_BOLD if bold else FONT_REG, int(size * S))


# --------------------------------------------------------------------------- #
# easing curves (mirror the XML interpolators / AnimationUtil durations)
# --------------------------------------------------------------------------- #
def fast_out_slow_in(t):
    """Approximation of androidx FastOutSlowInInterpolator."""
    t = max(0.0, min(1.0, t))
    return t * t * t * (t * (t * 6 - 15) + 10)


def decelerate(t):
    t = max(0.0, min(1.0, t))
    return 1 - (1 - t) * (1 - t)


def overshoot(t):
    """android:overshoot_interpolator, c1 = 2."""
    t = max(0.0, min(1.0, t))
    c1, c3 = 2.0, 2.0 + 1.0
    return 1 + c3 * (t - 1) ** 3 + c1 * (t - 1) ** 2


# --------------------------------------------------------------------------- #
# drawing primitives
# --------------------------------------------------------------------------- #
def canvas():
    img = Image.new("RGBA", (W * S, H * S), BG + (255,))
    return img, ImageDraw.Draw(img)


def rr(d, box, radius, fill):
    d.rounded_rectangle([int(v * S) for v in box], radius=int(radius * S), fill=fill)


def text(d, xy, value, size, color=TEXT, bold=False, anchor="la"):
    d.text((xy[0] * S, xy[1] * S), value, font=font(size, bold), fill=color, anchor=anchor)


def gradient_pill(size, c1, c2, radius):
    w, h = int(size[0] * S), int(size[1] * S)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for x in range(w):
        k = x / max(1, w - 1)
        d.line([(x, 0), (x, h)], fill=(
            int(c1[0] + (c2[0] - c1[0]) * k),
            int(c1[1] + (c2[1] - c1[1]) * k),
            int(c1[2] + (c2[2] - c1[2]) * k),
            255,
        ))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=int(radius * S), fill=255)
    img.putalpha(mask)
    return img


def glyph(d, cx, cy, size, color=(255, 255, 255)):
    """Download arrow into a tray, the clonew50 mark."""
    s = size
    w = max(2, s * 0.14)
    d.line([(cx, cy - s * 0.45), (cx, cy + s * 0.15)], fill=color, width=int(w * S))
    d.line([(cx - s * 0.28, cy - s * 0.12), (cx, cy + s * 0.2)], fill=color, width=int(w * S))
    d.line([(cx + s * 0.28, cy - s * 0.12), (cx, cy + s * 0.2)], fill=color, width=int(w * S))
    d.arc([cx - s * 0.45, cy + s * 0.05, cx + s * 0.45, cy + s * 0.6],
          start=20, end=160, fill=color, width=int(w * S))


def status_bar(d):
    text(d, (18, 10), "9:41", 10, MUTED, bold=True)
    for i in range(3):
        d.ellipse([int((318 + i * 9) * S), int(12 * S), int((323 + i * 9) * S), int(17 * S)], fill=MUTED)


def toolbar(d, title="clonew50"):
    text(d, (18, 40), title, 18, TEXT, bold=True)
    d.ellipse([300 * S, 40 * S, 322 * S, 62 * S], fill=SURFACE_2)
    d.ellipse([306 * S, 46 * S, 312 * S, 52 * S], outline=TEXT, width=int(1.5 * S))
    d.line([312 * S, 52 * S, 317 * S, 57 * S], fill=TEXT, width=int(1.5 * S))
    d.ellipse([330 * S, 44 * S, 334 * S, 48 * S], fill=TEXT)
    d.ellipse([330 * S, 50 * S, 334 * S, 54 * S], fill=TEXT)
    d.ellipse([330 * S, 56 * S, 334 * S, 60 * S], fill=TEXT)


def search_bar(d):
    rr(d, (16, 84, 344, 128), 22, SURFACE)
    d.ellipse([30 * S, 98 * S, 40 * S, 108 * S], outline=MUTED, width=int(1.6 * S))
    d.line([39 * S, 107 * S, 45 * S, 113 * S], fill=MUTED, width=int(1.6 * S))
    text(d, (54, 97), "Search or paste a link", 11, MUTED)


def chips(d):
    labels = ["Video", "Audio", "Playlist"]
    x = 16
    for i, label in enumerate(labels):
        w = 62 + i * 10
        rr(d, (x, 142, x + w, 168), 13, SURFACE_2 if i == 0 else SURFACE)
        text(d, (x + w / 2, 149), label, 9, TEXT if i == 0 else MUTED, anchor="ma")
        x += w + 8


def card(d, y, title="Video title", sub="YouTube · 12:04", h=60, accent=False):
    rr(d, (16, y, 344, y + h), 14, SURFACE)
    rr(d, (26, y + 8, 70, y + 52), 9, (58, 58, 72))
    d.polygon([(44 * S, (y + 22) * S), (44 * S, (y + 40) * S), (58 * S, (y + 31) * S)], fill=(210, 210, 218))
    text(d, (80, y + 12), title, 11, TEXT, bold=True)
    text(d, (80, y + 30), sub, 9, MUTED)
    rr(d, (306, y + 16, 332, y + 42), 13, ACCENT if accent else SURFACE_2)
    glyph(d, 319, y + 29, 16)


def fab(d, y, label="Download", w=132):
    x = 344 - w
    rr(d, (x, y, x + w, y + 46), 23, ACCENT)
    glyph(d, x + 24, y + 23, 20)
    text(d, (x + 44, y + 16), label, 11, (255, 255, 255), bold=True)


def bottom_nav(d, active=0):
    rr(d, (0, H - 60, W, H), 0, (20, 20, 26))
    labels = ["Home", "History", "Queue", "More"]
    for i, label in enumerate(labels):
        cx = 45 + i * 90
        color = ACCENT if i == active else MUTED
        if i == 0:
            d.polygon([((cx - 8) * S, (H - 38) * S), (cx * S, (H - 47) * S), ((cx + 8) * S, (H - 38) * S)],
                      outline=color, width=int(1.6 * S))
        elif i == 1:
            d.ellipse([(cx - 7) * S, (H - 46) * S, (cx + 7) * S, (H - 34) * S], outline=color, width=int(1.6 * S))
            d.line([cx * S, (H - 46) * S, cx * S, (H - 34) * S], fill=color, width=int(1.6 * S))
        elif i == 2:
            d.arc([(cx - 8) * S, (H - 47) * S, (cx + 8) * S, (H - 31) * S], start=200, end=340, fill=color, width=int(1.8 * S))
            d.line([(cx - 8) * S, (H - 40) * S, (cx - 8) * S, (H - 30) * S], fill=color, width=int(1.8 * S))
            d.line([(cx + 8) * S, (H - 40) * S, (cx + 8) * S, (H - 30) * S], fill=color, width=int(1.8 * S))
        else:
            for k in range(3):
                d.ellipse([(cx - 2 + k * 0) * S, (H - 44 + k * 6) * S,
                           (cx + 2) * S, (H - 40 + k * 6) * S], fill=color)
        text(d, (cx, H - 24), label, 7, color, anchor="ma")


# --------------------------------------------------------------------------- #
# layer helpers
# --------------------------------------------------------------------------- #
def empty():
    return Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))


def compose(base, layer, alpha=1.0, dy=0.0):
    if alpha < 1.0:
        layer = layer.copy()
        a = layer.getchannel("A").point(lambda v: int(v * max(0.0, min(1.0, alpha))))
        layer.putalpha(a)
    if dy:
        shifted = empty()
        shifted.paste(layer, (0, int(dy * S)))
        layer = shifted
    return Image.alpha_composite(base, layer)


def scale_layer(layer, scale, center=(W / 2, H / 2)):
    if scale <= 0.001:
        return empty()
    w, h = int(W * S * scale), int(H * S * scale)
    resized = layer.resize((max(1, w), max(1, h)), Image.LANCZOS)
    out = empty()
    cx, cy = center[0] * S, center[1] * S
    out.paste(resized, (int(cx - w / 2), int(cy - h / 2)), resized)
    return out


def scene_home(with_fab=True):
    img, d = canvas()
    d._image = img
    status_bar(d)
    toolbar(d)
    search_bar(d)
    chips(d)
    card(d, 186, "Lo-fi beats to relax", "YouTube · 1:02:44")
    card(d, 254, "Android devlog #12", "YouTube · 18:20")
    card(d, 322, "Best of 2026 mix", "SoundCloud · 42:10")
    if with_fab:
        fab(d, 400, "Download")
    bottom_nav(d, 0)
    return img


def fade_out(img, alpha):
    layer = img.copy()
    a = layer.getchannel("A").point(lambda v: int(v * alpha))
    layer.putalpha(a)
    out = Image.new("RGBA", img.size, BG + (255,))
    return Image.alpha_composite(out, layer)


# --------------------------------------------------------------------------- #
# 1. app open: element by element build-in
# --------------------------------------------------------------------------- #
def anim_build_in():
    elements = []

    def add(delay, draw_fn, box=None):
        layer = empty()
        dd = ImageDraw.Draw(layer)
        draw_fn(dd)
        elements.append((delay, layer, box))

    add(0, lambda dd: (status_bar(dd), toolbar(dd)))
    add(110, search_bar)
    add(200, chips)
    add(300, lambda dd: card(dd, 186, "Lo-fi beats to relax", "YouTube · 1:02:44"))
    add(370, lambda dd: card(dd, 254, "Android devlog #12", "YouTube · 18:20"))
    add(440, lambda dd: card(dd, 322, "Best of 2026 mix", "SoundCloud · 42:10"))
    add(510, lambda dd: fab(dd, 400, "Download"))
    add(580, bottom_nav)

    frames = []
    total = 2700
    for t in range(0, total, FRAME_MS):
        base = Image.new("RGBA", (W * S, H * S), BG + (255,))
        for delay, layer, _ in elements:
            p = (t - delay) / 380.0
            if p <= 0:
                continue
            e = fast_out_slow_in(min(1.0, p))
            base = compose(base, layer, alpha=e, dy=24 * (1 - e))
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# 2. press feedback (90ms down / 160ms spring back)
# --------------------------------------------------------------------------- #
def anim_press():
    frames = []
    total = 1900
    card_layer = empty()
    d = ImageDraw.Draw(card_layer)
    card(d, 250, "Android devlog #12", "YouTube · 18:20", h=78)
    center = (W / 2, 289)

    for t in range(0, total, FRAME_MS):
        base, d = canvas()
        d._image = base
        status_bar(d)
        toolbar(d)
        search_bar(d)
        chips(d)
        card(d, 186, "Lo-fi beats to relax", "YouTube · 1:02:44")
        card(d, 322, "Best of 2026 mix", "SoundCloud · 42:10")
        if t < 350:
            scale = 1.0
            touch = 0.0
        elif t < 440:
            p = (t - 350) / 90.0
            scale = 1 - 0.05 * fast_out_slow_in(p)
            touch = p
        elif t < 900:
            scale = 0.95
            touch = 1.0
        elif t < 1060:
            p = (t - 900) / 160.0
            scale = 0.95 + 0.05 * overshoot(p)
            touch = 1 - p
        else:
            scale = 1.0
            touch = 0.0

        pressed = scale_layer(card_layer, scale, center)
        base = Image.alpha_composite(base, pressed)
        if touch > 0:
            layer = empty()
            dd = ImageDraw.Draw(layer)
            r = 26 * (0.7 + 0.5 * touch)
            dd.ellipse([(center[0] - r) * S, (center[1] - r) * S,
                        (center[0] + r) * S, (center[1] + r) * S],
                       fill=(255, 255, 255, int(38 * touch)))
            base = Image.alpha_composite(base, layer)
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# 3. list cascade (layout_animation_fall_down: random order, 10% delay)
# --------------------------------------------------------------------------- #
def anim_cascade():
    rows = []
    for i in range(6):
        layer = empty()
        d = ImageDraw.Draw(layer)
        card(d, 108 + i * 68, ["Video one", "Video two", "Video three",
                               "Video four", "Video five", "Video six"][i],
             "YouTube · just now", h=58)
        # sequential order, delay = 8% of 320 ms per row, capped at 360 ms (same as app)
        rows.append((min(i * 0.08 * 320, 360), layer))

    frames = []
    total = 2400
    for t in range(0, total, FRAME_MS):
        base, d = canvas()
        d._image = base
        status_bar(d)
        toolbar(d, "History")
        for delay, layer in rows:
            p = (t - 150 - delay) / 320.0
            if p <= 0:
                continue
            e = decelerate(min(1.0, p))
            base = compose(base, layer, alpha=e, dy=24 * (1 - e))
        bottom_nav(d, 1)
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# 4. FAB pop-in (overshoot scale, 120/200/280ms delays)
# --------------------------------------------------------------------------- #
def anim_fab():
    frames = []
    total = 1800
    for t in range(0, total, FRAME_MS):
        base = scene_home(with_fab=False)
        for i, (delay, label, y) in enumerate([(120, "Paste", 392), (200, "Download all", 336), (280, "Download", 280)]):
            p = (t - delay) / 380.0
            if p <= 0:
                continue
            scale = overshoot(min(1.0, p))
            layer = empty()
            d = ImageDraw.Draw(layer)
            fab(d, y, label, w=132 if i == 2 else 150)
            base = Image.alpha_composite(base, scale_layer(layer, max(0.0, scale),
                                                           (344 - (66 if i == 2 else 75), y + 23)))
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# 5. navigation transition (enter: slide 6% + fade / exit: fade)
# --------------------------------------------------------------------------- #
def screen_detail():
    img, d = canvas()
    d._image = img
    status_bar(d)
    text(d, (18, 38), "Video details", 17, TEXT, bold=True)
    d.line([(24 * S, 56 * S), (40 * S, 72 * S)], fill=TEXT, width=int(2 * S))
    d.line([(40 * S, 56 * S), (24 * S, 72 * S)], fill=TEXT, width=int(2 * S))
    rr(d, (16, 92, 344, 236), 16, SURFACE)
    rr(d, (32, 108, 328, 220), 12, (54, 54, 68))
    d.polygon([(160 * S, 138 * S), (160 * S, 190 * S), (204 * S, 164 * S)], fill=(225, 225, 232))
    text(d, (18, 254), "Android devlog #12", 14, TEXT, bold=True)
    text(d, (18, 276), "YouTube · 18:20 · 1080p", 10, MUTED)
    for i, (label, val) in enumerate([("Video", "1080p · mp4"), ("Audio", "opus · 160k"), ("Subtitles", "English")]):
        rr(d, (16, 306 + i * 62, 344, 358 + i * 62), 14, SURFACE)
        text(d, (30, 318 + i * 62), label, 11, TEXT, bold=True)
        text(d, (30, 336 + i * 62), val, 9, MUTED)
        rr(d, (300, 322 + i * 62, 330, 344 + i * 62), 11, SURFACE_2)
        glyph(d, 315, 333 + i * 62, 14)
    fab(d, 520, "Download", w=140)
    return img


def anim_nav():
    frames = []
    total = 2200
    list_screen = scene_home()
    detail = screen_detail()
    for t in range(0, total, FRAME_MS):
        if t < 600:
            base = list_screen
        elif t < 860:
            p = (t - 600) / 260.0
            e = fast_out_slow_in(p)
            base = fade_out(list_screen, 1 - min(1.0, p / 0.7))
            layer = compose(Image.new("RGBA", (W * S, H * S), BG + (255,)), detail, alpha=e, dy=0)
            # slide from right by 6% of width
            shifted = empty()
            shifted.paste(layer, (int((1 - e) * 0.06 * W * S), 0))
            base = Image.alpha_composite(base, shifted)
        elif t < 1500:
            base = detail
        elif t < 1740:
            p = (t - 1500) / 240.0
            e = fast_out_slow_in(p)
            base = fade_out(detail, 1 - p)
            layer = compose(Image.new("RGBA", (W * S, H * S), BG + (255,)), list_screen, alpha=min(1.0, p / 0.8))
            shifted = empty()
            shifted.paste(layer, (int(e * 0.06 * W * S), 0))
            base = Image.alpha_composite(base, shifted)
        else:
            base = list_screen
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# 6. splash exit (icon zooms 2.2x while fading over 420ms)
# --------------------------------------------------------------------------- #
def anim_splash():
    frames = []
    total = 2000
    icon = empty()
    d = ImageDraw.Draw(icon)
    pill = gradient_pill((104, 104), ACCENT, ACCENT_2, 26)
    icon.paste(pill, (int((W / 2 - 52) * S), int((H / 2 - 52) * S)), pill)
    glyph(d, W / 2, H / 2, 54)
    for t in range(0, total, FRAME_MS):
        if t < 750:
            base = Image.new("RGBA", (W * S, H * S), (10, 10, 13, 255))
            base = Image.alpha_composite(base, icon)
            text(d=ImageDraw.Draw(base), xy=(W / 2, H / 2 + 96), value="clonew50", size=15,
                 color=MUTED, bold=True, anchor="ma")
        elif t < 1170:
            p = (t - 750) / 420.0
            e = fast_out_slow_in(p)
            base = scene_home()
            base = fade_out(base, e)
            icon_scaled = scale_layer(icon, 1 + 1.2 * e)
            a = icon_scaled.getchannel("A").point(lambda v: int(v * (1 - e)))
            icon_scaled.putalpha(a)
            base = Image.alpha_composite(base, icon_scaled)
        else:
            base = scene_home()
        frames.append(base)
    return frames


# --------------------------------------------------------------------------- #
# save
# --------------------------------------------------------------------------- #
def save(frames, name):
    out = []
    for f in frames:
        out.append(f.convert("RGB").resize((W, H), Image.LANCZOS))
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), name)
    out[0].save(path, save_all=True, append_images=out[1:], duration=FRAME_MS,
                loop=0, optimize=True, disposal=2)
    print(f"{name}: {len(out)} frames, {os.path.getsize(path) // 1024} KB")


def contact_sheet():
    """A still montage of the key frames, handy for a quick visual check."""
    shots = [anim_build_in()[46], anim_press()[12], anim_cascade()[40],
             anim_fab()[30], anim_nav()[18], anim_splash()[12]]
    sheet = Image.new("RGB", (W * 3, H * 2), (8, 8, 10))
    for i, shot in enumerate(shots):
        sheet.paste(shot.convert("RGB").resize((W, H), Image.LANCZOS), ((i % 3) * W, (i // 3) * H))
    sheet.save(os.path.join(os.path.dirname(os.path.abspath(__file__)), "contact-sheet.png"),
               optimize=True)
    print("contact-sheet.png written")


if __name__ == "__main__":
    save(anim_build_in(), "app-open-build-in.gif")
    save(anim_press(), "press-feedback.gif")
    save(anim_cascade(), "list-cascade.gif")
    save(anim_fab(), "fab-pop-in.gif")
    save(anim_nav(), "navigation-transition.gif")
    save(anim_splash(), "splash-exit.gif")
    contact_sheet()
