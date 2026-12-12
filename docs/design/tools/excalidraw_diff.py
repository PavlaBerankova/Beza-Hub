"""
What changed in an edited copy of the design file, compared with the generated baseline.

Usage: python excalidraw_diff.py BASELINE.excalidraw EDITED.excalidraw

Elements are matched by id (generate_excalidraw.py gives every element a stable one). Obsidian's Excalidraw plugin
gives texts new ids when it first saves the file, so an element whose id is gone is matched by its customData
(screen + original text) or its text, and then by the nearest position. For each screen it lists
removed, added, moved, resized, recoloured and retyped elements, with positions in dp from the screen's top-left
corner, so a change maps straight onto the Compose code. Standard library only.
"""
import json
import sys


def load(path):
    with open(path, encoding="utf-8") as f:
        doc = json.load(f)
    return {e["id"]: e for e in doc["elements"] if not e.get("isDeleted")}


def frames_of(els):
    return {e["id"]: e for e in els.values() if e["type"] == "frame"}


def frame_for(e, frames):
    if e.get("frameId") in frames:
        return frames[e["frameId"]]
    cx, cy = e["x"] + e.get("width", 0) / 2, e["y"] + e.get("height", 0) / 2
    for f in frames.values():
        if f["x"] <= cx <= f["x"] + f["width"] and f["y"] <= cy <= f["y"] + f["height"]:
            return f
    return None


def describe(e):
    role = (e.get("customData") or {}).get("role", e["type"])
    if e["type"] == "text":
        return f'text „{e["text"][:60]}“'
    return f'{role} ({e["type"]})'


def rel(e, f):
    if f is None:
        return f'x={e["x"]:.0f} y={e["y"]:.0f}'
    return f'x={e["x"] - f["x"]:.0f} y={e["y"] - f["y"]:.0f} dp'


def match_renamed(base, edit):
    """Re-keys edited elements whose id changed (Obsidian renames texts) to their baseline id."""
    def key(e):
        cd = e.get("customData") or {}
        return (e["type"], cd.get("screen"), cd.get("text") or e.get("originalText") or e.get("text"))

    lost = [b for i, b in base.items() if i not in edit]
    fresh = [e for i, e in edit.items() if i not in base]
    pool = {}
    for b in lost:
        pool.setdefault(key(b), []).append(b)
    out = dict(edit)
    for e in fresh:
        cands = pool.get(key(e))
        if not cands:
            continue
        b = min(cands, key=lambda c: abs(c["x"] - e["x"]) + abs(c["y"] - e["y"]))
        cands.remove(b)
        del out[e["id"]]
        out[b["id"]] = e
    return out


def main():
    base, edit = load(sys.argv[1]), load(sys.argv[2])
    edit = match_renamed(base, edit)
    frames = frames_of(base) | frames_of(edit)
    report = {}

    def add(f, line):
        report.setdefault(f["name"] if f else "mimo obrazovky", []).append(line)

    for id_, e in base.items():
        if e["type"] == "frame":
            continue
        if id_ not in edit:
            add(frame_for(e, frames), f"SMAZÁNO: {describe(e)} na {rel(e, frame_for(e, frames))}")
    for id_, e in edit.items():
        if e["type"] == "frame":
            continue
        f = frame_for(e, frames)
        if id_ not in base:
            extra = ""
            if e["type"] in ("rectangle", "ellipse", "diamond"):
                extra = f' {e["width"]:.0f}×{e["height"]:.0f} výplň {e["backgroundColor"]} obrys {e["strokeColor"]}'
            if e["type"] == "text":
                extra = f' velikost {e["fontSize"]} barva {e["strokeColor"]}'
            add(f, f"PŘIDÁNO: {describe(e)} na {rel(e, f)}{extra}")
            continue
        b = base[id_]
        changes = []
        if abs(e["x"] - b["x"]) > 1 or abs(e["y"] - b["y"]) > 1:
            changes.append(f'posun o {e["x"] - b["x"]:+.0f}, {e["y"] - b["y"]:+.0f} dp (nově {rel(e, f)})')
        if e["type"] != "text" and (abs(e["width"] - b["width"]) > 1 or abs(e["height"] - b["height"]) > 1):
            changes.append(f'velikost {b["width"]:.0f}×{b["height"]:.0f} → {e["width"]:.0f}×{e["height"]:.0f} dp')
        for key, label in (("backgroundColor", "výplň"), ("strokeColor", "barva/obrys"), ("strokeWidth", "tloušťka"),
                           ("opacity", "průhlednost"), ("fontSize", "velikost písma"), ("roundness", "zaoblení")):
            if b.get(key) != e.get(key):
                changes.append(f"{label} {b.get(key)} → {e.get(key)}")
        if b.get("text") != e.get("text") and e["type"] == "text":
            changes.append(f'text „{b.get("originalText", b.get("text"))}“ → „{e.get("originalText", e.get("text"))}“')
        if changes:
            add(f, f"ZMĚNA: {describe(b)}: " + "; ".join(changes))

    if not report:
        print("Žádné změny.")
    for name in sorted(report):
        print(f"\n## {name}")
        for line in report[name]:
            print(f"- {line}")


if __name__ == "__main__":
    main()
