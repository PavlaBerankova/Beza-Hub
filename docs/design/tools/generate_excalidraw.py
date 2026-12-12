"""
Builds docs/design/beza-hub.excalidraw, a wireframe of the app, from emulator captures: for every screen a screenshot (NAME.png) and its
UI hierarchy (NAME.xml from `adb shell uiautomator dump`).

Each screen becomes an Excalidraw frame in dp (1 Excalidraw px = 1 dp, the unit the Compose code uses):
  * texts from the hierarchy, at their exact place, coloured from the screenshot;
  * buttons, chips and cards (hierarchy boxes) as rectangles with the fill and outline seen in the screenshot;
  * what the hierarchy doesn't name (dividers, progress dots, badges, solid areas) found in the screenshot itself,
    as lines and rectangles;
  * covers and thumbnails as grey placeholders, icons as small outlined boxes (no images: it is a wireframe).
Every element gets a stable id and customData (screen, role, text) so a later edit can be diffed against this file
(see excalidraw_diff.py).

Usage: python generate_excalidraw.py CAPTURE_DIR OUTPUT.excalidraw
Needs Pillow and numpy.
"""
import base64
import hashlib
import io
import json
import math
import random
import sys
import xml.etree.ElementTree as ET
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image

DENSITY = 2.625  # px per dp of the emulator the captures come from
SCREENS = [
    ("01-odbery", "Podcasty – Odběry"),
    ("02-fronta", "Podcasty – Fronta"),
    ("03-detail-podcastu", "Detail podcastu"),
    ("04-detail-epizody", "Detail epizody"),
    ("05-prehravac", "Přehrávač"),
    ("06-pridat-podcast", "Přidat podcast (panel)"),
    ("07-yt-kanaly", "YouTube – Kanály"),
    ("08-yt-fronta", "YouTube – Fronta"),
    ("09-yt-nove", "YouTube – Nové"),
    ("10-yt-kanal", "Stránka kanálu"),
    ("11-yt-video", "Detail videa"),
    ("12-clanky", "Články"),
    ("13-ctecka", "Čtečka článku"),
    ("14-zdroje-clanku", "Zdroje článků"),
    ("15-nastaveni", "Nastavení"),
    ("17-import", "Import podcastů (panel)"),
]
# Canvas layout: one row per tab.
ROWS = [
    ["01-odbery", "02-fronta", "03-detail-podcastu", "04-detail-epizody", "05-prehravac", "06-pridat-podcast"],
    ["07-yt-kanaly", "08-yt-fronta", "09-yt-nove", "10-yt-kanal", "11-yt-video"],
    ["12-clanky", "13-ctecka", "14-zdroje-clanku", "15-nastaveni", "17-import"],
]
FRAME_GAP = 80
STATUS_BAR_DP = 40  # the phone's status bar at the top of every capture
ROW_GAP = 160
TOP = 260

FONT_SIZES = [10, 11, 12, 13, 14, 15, 16, 17, 18, 20, 22, 26, 30, 34, 36]


def hexc(rgb):
    return "#%02x%02x%02x" % tuple(int(v) for v in rgb[:3])


def dist(a, b):
    return float(np.abs(np.asarray(a, dtype=float) - np.asarray(b, dtype=float)).sum())


class Builder:
    def __init__(self):
        self.elements = []
        self.files = {}
        self.rng = random.Random(42)

    def base(self, id_, type_, x, y, w, h, **kw):
        el = {
            "id": id_, "type": type_, "x": round(x, 2), "y": round(y, 2), "width": round(w, 2), "height": round(h, 2),
            "angle": 0, "strokeColor": "transparent", "backgroundColor": "transparent", "fillStyle": "solid",
            "strokeWidth": 1, "strokeStyle": "solid", "roughness": 0, "opacity": 100, "groupIds": [], "frameId": None,
            "index": None, "roundness": None, "seed": self.rng.randint(1, 2 ** 31), "version": 1,
            "versionNonce": self.rng.randint(1, 2 ** 31), "isDeleted": False, "boundElements": None,
            "updated": 1764892800000, "link": None, "locked": False,
        }
        el.update(kw)
        self.elements.append(el)
        return el

    def rect(self, id_, x, y, w, h, fill, stroke=None, rounded=False, frame=None, data=None, locked=False):
        return self.base(id_, "rectangle", x, y, w, h, backgroundColor=fill or "transparent",
                         strokeColor=stroke or "transparent", roundness={"type": 3} if rounded else None,
                         frameId=frame, customData=data, locked=locked)

    def ellipse(self, id_, x, y, w, h, fill, stroke=None, frame=None, data=None):
        return self.base(id_, "ellipse", x, y, w, h, backgroundColor=fill or "transparent",
                         strokeColor=stroke or "transparent", frameId=frame, customData=data)

    def line(self, id_, x, y, w, h, color, frame=None, data=None):
        horizontal = w >= h
        pts = [[0, 0], [w, 0]] if horizontal else [[0, 0], [0, h]]
        sw = max(1, round(h if horizontal else w))
        return self.base(id_, "line", x, y + (h / 2 if horizontal else 0), w if horizontal else 0,
                         0 if horizontal else h, strokeColor=color, strokeWidth=sw, points=pts,
                         lastCommittedPoint=None, startBinding=None, endBinding=None, startArrowhead=None,
                         endArrowhead=None, frameId=frame, customData=data)

    def text(self, id_, x, y, w, h, text, size, color, frame=None, data=None, align="left", font=5):
        return self.base(id_, "text", x, y, w, h, strokeColor=color, text=text, fontSize=size, fontFamily=font,
                         textAlign=align, verticalAlign="top", containerId=None, originalText=text,
                         autoResize=True, lineHeight=1.2, frameId=frame, customData=data)

    def image(self, id_, x, y, w, h, pil_img, frame=None, data=None, locked=False, fmt="PNG"):
        buf = io.BytesIO()
        if fmt == "JPEG":
            pil_img.convert("RGB").save(buf, "JPEG", quality=82)
            mime = "image/jpeg"
        else:
            pil_img.save(buf, "PNG", optimize=True)
            mime = "image/png"
        raw = buf.getvalue()
        file_id = hashlib.sha1(raw).hexdigest()
        self.files[file_id] = {"mimeType": mime, "id": file_id, "created": 1764892800000,
                               "dataURL": f"data:{mime};base64," + base64.b64encode(raw).decode()}
        return self.base(id_, "image", x, y, w, h, fileId=file_id, status="saved", scale=[1, 1],
                         frameId=frame, customData=data, locked=locked)

    def frame(self, id_, x, y, w, h, name):
        return self.base(id_, "frame", x, y, w, h, name=name, strokeColor="#bbb")


def parse_nodes(xml_path):
    root = ET.parse(xml_path).getroot()
    nodes = []

    def walk(n, parent):
        if n.tag == "node":
            b = n.attrib["bounds"].replace("][", ",").strip("[]").split(",")
            x1, y1, x2, y2 = map(int, b)
            node = {"text": n.attrib.get("text", ""), "desc": n.attrib.get("content-desc", ""),
                    "clickable": n.attrib.get("clickable") == "true", "cls": n.attrib.get("class", ""),
                    "checkable": n.attrib.get("checkable") == "true", "checked": n.attrib.get("checked") == "true",
                    "box": (x1, y1, x2, y2), "parent": parent, "children": []}
            if parent is not None:
                parent["children"].append(node)
            nodes.append(node)
            parent = node
        for c in n:
            walk(c, parent)

    walk(root, None)
    return nodes


def mode_color(pixels):
    if len(pixels) == 0:
        return None, 0.0
    q = (pixels[:, :3] // 8).astype(np.int32)
    keys = q[:, 0] * 1024 + q[:, 1] * 32 + q[:, 2]
    vals, counts = np.unique(keys, return_counts=True)
    k = vals[counts.argmax()]
    sel = pixels[keys == k][:, :3]
    return sel.mean(axis=0), counts.max() / len(keys)


_MEASURE_FONT = None


def text_width(text, size, upper):
    """Width in dp of text in Helvetica (the font the Excalidraw file uses), plus the app's letter spacing for labels."""
    global _MEASURE_FONT
    if _MEASURE_FONT is None:
        from PIL import ImageFont
        try:
            _MEASURE_FONT = ImageFont.truetype("/System/Library/Fonts/Helvetica.ttc", 100)
        except OSError:
            _MEASURE_FONT = ImageFont.load_default(size=100)
    # Excalifont (the hand-drawn font the file uses) runs about 15 % wider than Helvetica.
    return _MEASURE_FONT.getlength(text) * size / 100 * 1.15 + (0.8 * len(text) if upper else 0)


def wrap_measured(text, size, width, upper):
    words = text.split()
    lines, cur = [], ""
    for wd in words:
        cand = f"{cur} {wd}" if cur else wd
        if cur and text_width(cand, size, upper) > width:
            lines.append(cur)
            cur = wd
        else:
            cur = cand
    if cur:
        lines.append(cur)
    return lines or [text]


def estimate_font(text, w_dp, h_dp, ink_h=None):
    """The font size and line breaks that best explain a text box of this size (its height gives the lines)."""
    upper = text.upper() == text and any(ch.isalpha() for ch in text)
    best = None
    for fs in FONT_SIZES:
        for lh in (1.0, 1.25, 1.45):
            n = round(h_dp / (fs * lh))
            if n < 1:
                continue
            if n == 1:
                lines = [text]
                tw = text_width(text, fs, upper)
                overflow = max(0.0, tw - w_dp * 1.05)
                if ink_h is not None:
                    # Letter height on screen: cap height ~0.72 em, more with descenders and accents above capitals.
                    k = 0.72 + (0.2 if any(c in "gjpqy" for c in text) else 0) + \
                        (0.15 if any(c in "ÁČĎÉĚÍŇÓŘŠŤÚŮÝŽ" for c in text) else 0)
                    score = abs(fs - ink_h / k) * 3 + overflow * 0.5 + (fs - h_dp) * 6 * (fs > h_dp)
                else:
                    over = fs - h_dp
                    hpen = over * 6 if over > 0 else (h_dp - fs * lh) * 0.3
                    score = hpen + abs(tw - w_dp) * 0.6
            else:
                lines = wrap_measured(text, fs, w_dp * 1.02, upper)
                score = abs(len(lines) - n) * 25 + abs(n * fs * lh - h_dp) * 2
            if best is None or score < best[0]:
                best = (score, fs, lines, upper)
    if best is None:
        return estimate_font(text, w_dp, h_dp)
    _, fs, lines, upper = best
    if len(lines) == 1 and text_width(lines[0], fs, upper) > w_dp * (1.3 if upper else 1.12):
        # The app cuts a long single line with "…".
        cut = lines[0]
        while len(cut) > 3 and text_width(cut + "…", fs, upper) > w_dp:
            cut = cut[:-1]
        lines = [cut.rstrip() + "…"]
    return fs, lines


def build_screen(b, cap_dir, key, title, ox, oy, sidx):
    img = Image.open(cap_dir / f"{key}.png").convert("RGB")
    arr = np.asarray(img).astype(np.int16)
    H, W = arr.shape[:2]
    nodes = parse_nodes(cap_dir / f"{key}.xml")
    fw, fh = W / DENSITY, H / DENSITY
    fid = f"s{sidx:02d}-frame"
    b.frame(fid, ox, oy, fw, fh, f"{sidx:02d} {title}")
    pre = f"s{sidx:02d}"
    counter = {"n": 0}

    def nid(kind):
        counter["n"] += 1
        return f"{pre}-{kind}-{counter['n']:03d}"

    def dp(v):
        return v / DENSITY

    def data(role, **kw):
        d = {"screen": title, "role": role}
        d.update(kw)
        return d

    screen_bg, _ = mode_color(arr.reshape(-1, 3)[::7])
    b.rect(nid("bg"), ox, oy, fw, fh, hexc(screen_bg), frame=fid, data=data("pozadí obrazovky"), locked=True)

    fill_map = np.empty_like(arr)
    fill_map[:] = screen_bg.astype(np.int16)
    covered = np.zeros((H, W), dtype=bool)   # pixels explained by an emitted element
    text_mask = np.zeros((H, W), dtype=bool)
    out_rects, out_texts, out_images, out_lines = [], [], [], []

    texts = [n for n in nodes if n["text"].strip()]
    for n in texts:
        # A text node's box can be wider than its letters (a badge may sit right next to them): mask only the letters.
        x1, y1, x2, y2 = n["box"]
        x1, y1 = max(0, x1), max(0, y1)
        region = arr[y1:y2, x1:x2]
        bg, _ = mode_color(region.reshape(-1, 3))
        n["tight"] = n["box"]
        if bg is not None:
            ink = np.abs(region - bg).sum(axis=2) > 60
            if ink.any():
                # Only the letters' own colour: a badge right next to them is another colour.
                ink_col = np.median(region[ink], axis=0)
                ink &= np.abs(region - ink_col).sum(axis=2) < 120
            if ink.any():
                ys, xs = np.where(ink)
                n["tight"] = (x1 + xs.min(), y1 + ys.min(), x1 + xs.max() + 1, y1 + ys.max() + 1)
        tx1, ty1, tx2, ty2 = n["tight"]
        text_mask[max(0, ty1 - 3):ty2 + 3, max(0, tx1 - 3):tx2 + 3] = True
    edge_mask = np.zeros((H, W), dtype=bool)  # bands along emitted outlines, where stray lines are just their edges

    def has_text_inside(n):
        return any(t is not n and t["box"][0] >= n["box"][0] and t["box"][2] <= n["box"][2]
                   and t["box"][1] >= n["box"][1] and t["box"][3] <= n["box"][3] for t in texts)

    def add_edges(x1, y1, x2, y2):
        for sl in (np.s_[max(0, y1 - 8):y1 + 8, x1:x2], np.s_[max(0, y2 - 8):y2 + 8, x1:x2],
                   np.s_[y1:y2, max(0, x1 - 8):x1 + 8], np.s_[y1:y2, max(0, x2 - 8):x2 + 8]):
            edge_mask[sl] = True

    def scan(passes, only_big=False):
        """Finds what the hierarchy doesn't name in the screenshot. Solid areas are taken first; what differs from
        them (a cover on a dark header, say) is found in the next pass. only_big: just the large solid areas."""
        step = 3
        for _pass in range(passes):  # noqa
            diff = np.abs(arr - fill_map).sum(axis=2) > 36
            mask = diff & ~text_mask & ~covered
            small = mask[::step, ::step]
            excluded = (text_mask | covered)[::step, ::step]
            sh, sw = small.shape
            seen_px = np.zeros_like(small)
            found_solid = False
            for yy in range(sh):
                for xx in range(sw):
                    if not small[yy, xx] or seen_px[yy, xx]:
                        continue
                    q = deque([(yy, xx)])
                    seen_px[yy, xx] = True
                    pts = []
                    while q:
                        cy, cx = q.popleft()
                        pts.append((cy, cx))
                        for ny, nx in ((cy + 1, cx), (cy - 1, cx), (cy, cx + 1), (cy, cx - 1)):
                            if 0 <= ny < sh and 0 <= nx < sw and small[ny, nx] and not seen_px[ny, nx]:
                                seen_px[ny, nx] = True
                                q.append((ny, nx))
                    ys = [p[0] for p in pts]
                    xs = [p[1] for p in pts]
                    y1, y2 = min(ys) * step, (max(ys) + 1) * step
                    x1, x2 = min(xs) * step, (max(xs) + 1) * step
                    bw, bh = x2 - x1, y2 - y1
                    if len(pts) < 2 and max(bw, bh) < 8:
                        continue
                    area = (max(ys) - min(ys) + 1) * (max(xs) - min(xs) + 1)
                    holes = excluded[min(ys):max(ys) + 1, min(xs):max(xs) + 1].sum()
                    ratio = len(pts) / max(1, area - holes)
                    px = arr[y1:y2, x1:x2][mask[y1:y2, x1:x2]]
                    col, share = mode_color(px)
                    if col is None:
                        continue
                    text_overlap = text_mask[y1:y2, x1:x2].mean() > 0.01
                    big = bw * bh > 60 * 60
                    solid = (share > 0.5 and (ratio > 0.8 or (big and text_overlap))) or (text_overlap and share > 0.3)
                    if only_big:
                        if bw * bh > 250 * 250 and share > 0.45 and (ratio > 0.6 or text_overlap):
                            out_rects.append((nid("shape"), dp(x1), dp(y1), dp(bw), dp(bh), hexc(col), None, "plocha"))
                            fill_map[y1:y2, x1:x2] = col.astype(np.int16)
                            add_edges(x1, y1, x2, y2)
                            found_solid = True
                        continue
                    on_edge = edge_mask[y1:y2, x1:x2].mean() > 0.6
                    cy0, cy1, cx0, cx1 = min(ys), max(ys), min(xs), max(xs)
                    near_rim = sum(1 for (py, px_) in pts if min(py - cy0, cy1 - py, px_ - cx0, cx1 - px_) <= 2)
                    ring = len(pts) > 20 and near_rim / len(pts) > 0.85 and bw > 90 and bh > 90
                    if on_edge and not big:
                        # Just the rim of an outline or the corner of a rounded shape that is already drawn.
                        covered[y1:y2, x1:x2] |= mask[y1:y2, x1:x2]
                    elif (bh <= 9 and bw >= 30) or (bw <= 9 and bh >= 30):
                        out_lines.append((nid("line"), dp(x1), dp(y1), dp(bw), dp(bh), hexc(col), data("čára / oddělovač")))
                        covered[y1:y2, x1:x2] |= mask[y1:y2, x1:x2]
                    elif ring:
                        # An outlined button or card: an empty rectangle with this outline.
                        out_rects.append((nid("outline"), dp(x1), dp(y1), dp(bw), dp(bh), None, hexc(col), "obrys"))
                        covered[y1:y2, x1:x2] |= mask[y1:y2, x1:x2]
                        add_edges(x1, y1, x2, y2)
                    elif share > 0.5 and (ratio > 0.8 or (big and text_overlap and ratio > 0.5)):
                        out_rects.append((nid("shape"), dp(x1), dp(y1), dp(bw), dp(bh), hexc(col), None,
                                          "plocha" if bw * bh > 4000 else "tvar"))
                        # The area now has this colour; whatever differs from it inside is found in the next pass.
                        fill_map[y1:y2, x1:x2] = col.astype(np.int16)
                        add_edges(x1, y1, x2, y2)
                        found_solid = True
                    else:
                        if text_overlap and big:
                            # A picture joined with the texts and buttons under it: keep the tallest band of rows
                            # without text (the thumbnail); the rest is looked at again in the next pass.
                            rows_txt = text_mask[y1:y2, x1:x2].any(axis=1)
                            rows_ink = mask[y1:y2, x1:x2].mean(axis=1) > 0.3
                            good = rows_ink & ~rows_txt
                            best_band, start = (0, 0, 0), None
                            for i, g_ in enumerate(list(good) + [False]):
                                if g_ and start is None:
                                    start = i
                                elif not g_ and start is not None:
                                    if i - start > best_band[0]:
                                        best_band = (i - start, start, i)
                                    start = None
                            if best_band[0] > 40:
                                y2 = y1 + best_band[2]
                                y1 = y1 + best_band[1]
                                bh = y2 - y1
                                found_solid = True
                        if text_mask[y1:y2, x1:x2].mean() > 0.02:
                            # Never bake texts into a picture: they are already editable texts.
                            covered[y1:y2, x1:x2] |= mask[y1:y2, x1:x2]
                            continue
                        crop = img.crop((x1, y1, x2, y2))
                        out_images.append((nid("img"), dp(x1), dp(y1), dp(bw), dp(bh), crop,
                                           data("ikona" if bw * bh < 160 * 160 else "obrázek")))
                        covered[y1:y2, x1:x2] = True
            if not found_solid:
                break

    # Switches: drawn as a switch, so the screenshot under them is not turned into a picture.
    switches = []
    for n in nodes:
        if n["checkable"] and not n["text"].strip():
            x1, y1, x2, y2 = n["box"]
            cx, cy = (x1 + x2) / 2, (y1 + y2) / 2
            w_px, h_px = 52 * DENSITY, 32 * DENSITY
            switches.append((cx, cy, n["checked"]))
            covered[int(cy - h_px / 2) - 4:int(cy + h_px / 2) + 4, int(cx - w_px / 2) - 4:int(cx + w_px / 2) + 4] = True

    # Large solid areas first (a dark header), so the buttons on them are compared with the right background.
    scan(2, only_big=True)

    # Hierarchy boxes, outermost first, so inner fills paint over outer ones.
    seen = set()
    boxes = []
    for n in nodes:
        if n["text"].strip() or n["checkable"]:
            continue
        x1, y1, x2, y2 = n["box"]
        if (x2 - x1) < 12 or (y2 - y1) < 12 or n["box"] in seen:
            continue
        if (x2 - x1) >= W - 2 and (y2 - y1) >= H * 0.5:
            continue
        seen.add(n["box"])
        boxes.append(n)
    boxes.sort(key=lambda n: -(n["box"][2] - n["box"][0]) * (n["box"][3] - n["box"][1]))

    for n in boxes:
        x1, y1, x2, y2 = n["box"]
        x1, y1 = max(0, x1), max(0, y1)
        x2, y2 = min(W, x2), min(H, y2)
        region = arr[y1:y2, x1:x2]
        free = ~text_mask[y1:y2, x1:x2]
        px = region[free]
        if len(px) < 30:
            continue
        fill, share = mode_color(px)
        parent_fill = fill_map[(y1 + y2) // 2, (x1 + x2) // 2]
        ring = np.concatenate([region[2:5, :].reshape(-1, 3), region[-5:-2, :].reshape(-1, 3),
                               region[:, 2:5].reshape(-1, 3), region[:, -5:-2].reshape(-1, 3)])
        border, bshare = mode_color(ring)
        role = n["desc"] or ("tlačítko" if n["clickable"] else "plocha")
        if share < 0.45 and not has_text_inside(n):
            # A picture: cover, thumbnail, artwork.
            crop = img.crop((x1, y1, x2, y2))
            out_images.append((nid("img"), dp(x1), dp(y1), dp(x2 - x1), dp(y2 - y1), crop,
                               data(n["desc"] or "obrázek")))
            covered[y1:y2, x1:x2] = True
            continue
        distinct_fill = dist(fill, parent_fill) > 30
        distinct_border = bshare > 0.5 and dist(border, fill) > 30 and dist(border, parent_fill) > 12
        if distinct_fill or distinct_border:
            out_rects.append((nid("box"), dp(x1), dp(y1), dp(x2 - x1), dp(y2 - y1),
                              hexc(fill) if distinct_fill else None,
                              hexc(border) if distinct_border else None, role))
            fill_map[y1:y2, x1:x2] = fill.astype(np.int16)
            for sl in (np.s_[max(0, y1 - 8):y1 + 8, x1:x2], np.s_[y2 - 8:y2 + 8, x1:x2],
                       np.s_[y1:y2, max(0, x1 - 8):x1 + 8], np.s_[y1:y2, x2 - 8:x2 + 8]):
                edge_mask[sl] = True
            if distinct_border:
                for sl in (np.s_[y1:y1 + 7, x1:x2], np.s_[y2 - 7:y2, x1:x2], np.s_[y1:y2, x1:x1 + 7], np.s_[y1:y2, x2 - 7:x2]):
                    covered[sl] = True

    # Texts.
    for n in texts:
        x1, y1, x2, y2 = n["box"]
        x1, y1 = max(0, x1), max(0, y1)
        region = arr[y1:y2, x1:x2].reshape(-1, 3)
        bg, _ = mode_color(region)
        if bg is None:
            continue
        d = np.abs(region - bg).sum(axis=1)
        far = region[d >= np.percentile(d, 98)] if len(region) else region
        color = np.median(far, axis=0) if len(far) else np.array([0, 0, 0])
        w_dp, h_dp = dp(x2 - x1), dp(y2 - y1)
        ink_h = dp(n["tight"][3] - n["tight"][1])
        size, lines = estimate_font(n["text"], w_dp, h_dp, ink_h)
        out_texts.append((nid("txt"), dp(x1), dp(y1), w_dp, h_dp, "\n".join(lines), size, hexc(color),
                          data("text", text=n["text"])))

    scan(6)

    uniq, keys = [], set()
    for r in out_rects:
        k = (round(r[1]), round(r[2]), round(r[3]), round(r[4]), r[5], r[6])
        if k not in keys:
            keys.add(k)
            uniq.append(r)
    out_rects[:] = uniq
    out_rects[:] = [r for r in out_rects if r[2] + r[4] >= STATUS_BAR_DP]
    out_lines[:] = [l for l in out_lines if l[2] >= STATUS_BAR_DP]
    out_rects.sort(key=lambda r: -r[3] * r[4])
    for rid, x, y, w, h, fill, stroke, role in out_rects:
        rounded = 8 < w < fw - 4 and 8 < h
        b.rect(rid, ox + x, oy + y, w, h, fill, stroke, rounded=rounded, frame=fid, data=data(role))
    for lid, x, y, w, h, col, d in out_lines:
        b.line(lid, ox + x, oy + y, w, h, col, frame=fid, data=d)
    for i, (cx, cy, checked) in enumerate(switches):
        sx, sy = ox + dp(cx) - 26, oy + dp(cy) - 16
        accent = "#1e1e1e" if checked else None
        b.rect(f"{pre}-switch-{i + 1:02d}", sx, sy, 52, 32, accent, "#1e1e1e", rounded=True, frame=fid,
               data=data("přepínač", checked=checked))
        b.ellipse(f"{pre}-switch-{i + 1:02d}-knob", sx + (24 if checked else 6), sy + 6, 20, 20,
                  "#ffffff" if checked else None, "#1e1e1e", frame=fid, data=data("jezdec přepínače"))

    desc_nodes = [n for n in nodes if n["desc"].strip() and not n["text"].strip()]

    def desc_at(x, y, w, h):
        """The innermost described control under this spot (Přehrát, Zpět…), or None."""
        cx, cy = (x + w / 2) * DENSITY, (y + h / 2) * DENSITY
        hits = [n for n in desc_nodes if n["box"][0] <= cx <= n["box"][2] and n["box"][1] <= cy <= n["box"][3]]
        if not hits:
            return None
        return min(hits, key=lambda n: (n["box"][2] - n["box"][0]) * (n["box"][3] - n["box"][1]))

    labelled = set()

    def label(lid, x, y, w, h, text, size, d):
        # Cut to fit the box (plus a little), so labels don't run over their neighbours.
        text = text.split(",")[0].strip()
        while len(text) > 3 and text_width(text, size, False) > w + 12:
            text = text[:-2].rstrip() + "…" if not text.endswith("…") else text[:-2].rstrip() + "…"
        tw = text_width(text, size, False)
        b.text(lid, ox + x + w / 2 - tw / 2, oy + y + h / 2 - size * 0.6, tw, size * 1.2, text, size, "#6b6875",
               frame=fid, data=d, align="center")

    # Wireframe: pictures become grey placeholders, icons small outlined boxes with what they do; no status bar.
    for iid, x, y, w, h, crop, d in out_images:
        if y + h < STATUS_BAR_DP or (w < 6 and h < 6):
            continue
        node = desc_at(x, y, w, h)
        what = node["desc"].strip() if node else None
        first = node is not None and id(node) not in labelled
        if node is not None:
            labelled.add(id(node))
        if w >= 48 and h >= 48:
            # A picture: a box crossed out, as in a sketched wireframe.
            b.rect(iid, ox + x, oy + y, w, h, "#ffffff", "#1e1e1e", frame=fid, data={**d, "role": what or "obrázek"})
            for k, (ax, ay, bx, by) in enumerate(((0, 0, w, h), (0, h, w, 0))):
                b.base(f"{iid}-x{k}", "line", ox + x + ax, oy + y + ay, abs(bx - ax), abs(by - ay),
                       strokeColor="#1e1e1e", points=[[0, 0], [bx - ax, by - ay]], lastCommittedPoint=None,
                       startBinding=None, endBinding=None, startArrowhead=None, endArrowhead=None, frameId=fid,
                       customData={**d, "role": "křížek obrázku"})
        else:
            b.rect(iid, ox + x, oy + y, w, h, None, "#1e1e1e", rounded=w > 10 and h > 10, frame=fid,
                   data={**d, "role": f"ikona: {what}" if what else "ikona"})
    for tid, x, y, w, h, text, size, color, d in out_texts:
        b.text(tid, ox + x, oy + y, w, h, text, size, color, frame=fid, data=d)
    sketch(b, fid, ox, oy, fw, fh)
    return fw, fh, img


def luminance(hexcol):
    r, g, b_ = (int(hexcol[i:i + 2], 16) for i in (1, 3, 5))
    return 0.299 * r + 0.587 * g + 0.114 * b_, max(r, g, b_) - min(r, g, b_)


def sketch(b, fid, ox, oy, fw, fh):
    """Turns a screen into a black-and-white sketch: no colours, hand-drawn lines.
    Strong fills (selected tab, accent and primary buttons) become black with white text; large coloured areas a
    light grey; everything else white with black outlines. Muted texts stay grey so hierarchy is still readable."""
    INK, PAPER, AREA = "#1e1e1e", "#ffffff", "#f1f3f5"
    els = [e for e in b.elements if e.get("frameId") == fid]
    black_boxes = []
    for e in els:
        if e["type"] in ("rectangle", "ellipse", "line"):
            e["roughness"] = 1
        if e["type"] == "rectangle":
            role = (e.get("customData") or {}).get("role", "")
            if role == "pozadí obrazovky":
                e["backgroundColor"], e["strokeColor"], e["roughness"] = PAPER, INK, 1
                e["strokeWidth"] = 2
                continue
            fill, stroke = e["backgroundColor"], e["strokeColor"]
            if fill not in ("transparent", PAPER, "#ffffff") and not role.startswith("přepínač"):
                lum, sat = luminance(fill)
                big = e["width"] * e["height"] > 140 * 140
                if big:
                    e["backgroundColor"] = AREA
                    e["strokeColor"] = "transparent"
                elif lum < 110 or sat > 80:
                    e["backgroundColor"] = INK
                    e["strokeColor"] = INK
                    black_boxes.append(e)
                else:
                    e["backgroundColor"] = PAPER if lum > 235 else AREA
                    e["strokeColor"] = INK
            elif stroke != "transparent":
                e["strokeColor"] = INK
        elif e["type"] == "line":
            e["strokeColor"] = INK
            e["strokeWidth"] = 1
    for e in els:
        if e["type"] != "text":
            continue
        cx, cy = e["x"] + e["width"] / 2, e["y"] + e["height"] / 2
        inside = any(r["x"] <= cx <= r["x"] + r["width"] and r["y"] <= cy <= r["y"] + r["height"] for r in black_boxes)
        if inside:
            e["strokeColor"] = PAPER
        else:
            lum, _ = luminance(e["strokeColor"])
            e["strokeColor"] = "#868e96" if 90 < lum < 200 else INK


def main():
    cap_dir = Path(sys.argv[1])
    out = Path(sys.argv[2])
    b = Builder()
    titles = dict(SCREENS)
    order = {k: i + 1 for i, (k, _) in enumerate(SCREENS)}

    b.text("doc-title", 0, 0, 900, 50, "BEZA Hub – wireframe obrazovek", 40, "#1e1e1e")
    b.text("doc-help", 0, 70, 1600, 120,
           "Jednotky jsou dp jako v aplikaci (1 px tady = 1 dp v kódu). Upravujte cokoli: posuňte, změňte barvu, velikost, text,\n"
           "přidejte nebo smažte prvek, napište poznámku vedle obrazovky. Písma jsou jen přibližná (v aplikaci Oxanium a Rubik).\n"
           "Přeškrtnuté obdélníky jsou obrázky (obálky, náhledy), malé rámečky ikony, černě vyplněné je zvýrazněné nebo vybrané.", 18, "#6b6875")

    y = TOP
    shots = []
    for row in ROWS:
        x = 0
        row_h = 0
        for key in row:
            fw, fh, img = build_screen(b, cap_dir, key, titles[key], x, y, order[key])
            shots.append((key, x, img, fw, fh))
            x += fw + FRAME_GAP
            row_h = max(row_h, fh)
        y += row_h + ROW_GAP

    frames = [e for e in b.elements if e["type"] == "frame"]
    b.elements = [e for e in b.elements if e["type"] != "frame"] + frames
    doc = {"type": "excalidraw", "version": 2, "source": "https://excalidraw.com",
           "elements": b.elements, "appState": {"viewBackgroundColor": "#ffffff", "gridSize": None},
           "files": b.files}
    out.write_text(json.dumps(doc, ensure_ascii=False))
    print(f"{len(b.elements)} elements, {len(b.files)} files, {out.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
