#!/usr/bin/env python3
"""Download official Tabler Icons (v3.19.0) outline SVGs and convert them to native Android Vector Drawables."""
import os
import re
import tarfile
import urllib.request
import xml.etree.ElementTree as ET

TABLER_URL = "https://github.com/tabler/tabler-icons/archive/refs/tags/v3.19.0.tar.gz"
TMP_TGZ = "/tmp/tabler-icons.tar.gz"
OUT_DIR = "app/src/main/res/drawable"

ICONS = [
    "notes",
    "note",
    "folder",
    "folder-plus",
    "archive",
    "trash",
    "restore",
    "pin",
    "pinned-off",
    "lock",
    "lock-open",
    "search",
    "plus",
    "x",
    "check",
    "checks",
    "checkbox",
    "square",
    "chevron-left",
    "chevron-right",
    "settings",
    "layout-grid",
    "layout-list",
    "arrows-sort",
    "arrow-back-up",
    "arrow-forward-up",
    "share",
    "download",
    "upload",
    "tag",
    "hash",
    "list",
    "quote",
    "clock",
    "separator-horizontal",
    "backspace",
    "sparkles",
    "adjustments",
    "device-mobile-vibration",
    "sun",
    "file-text",
    "shield-lock",
    "eye",
    "copy",
    "message",
    "send",
    "user",
    "users",
    "arrow-left",
]

def fmt(v):
    f = float(v)
    return f"{f:.3f}".rstrip("0").rstrip(".") if "." in f"{f:.3f}" else f"{f}"

def circle_to_path(cx, cy, r):
    cx, cy, r = float(cx), float(cy), float(r)
    return f"M{fmt(cx - r)},{fmt(cy)} a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2*r)},0 a{fmt(r)},{fmt(r)} 0 1,0 {fmt(-2*r)},0"

def ellipse_to_path(cx, cy, rx, ry):
    cx, cy, rx, ry = float(cx), float(cy), float(rx), float(ry)
    return f"M{fmt(cx - rx)},{fmt(cy)} a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(2*rx)},0 a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(-2*rx)},0"

def line_to_path(x1, y1, x2, y2):
    return f"M{fmt(x1)},{fmt(y1)} L{fmt(x2)},{fmt(y2)}"

def rect_to_path(x, y, w, h, rx=0.0, ry=0.0):
    x, y, w, h = float(x), float(y), float(w), float(h)
    rx = float(rx or 0)
    ry = float(ry or rx or 0)
    if rx <= 0 and ry <= 0:
        return f"M{fmt(x)},{fmt(y)} h{fmt(w)} v{fmt(h)} h{fmt(-w)} Z"
    rx = min(rx, w / 2.0)
    ry = min(ry, h / 2.0)
    return (
        f"M{fmt(x + rx)},{fmt(y)} "
        f"h{fmt(w - 2*rx)} "
        f"a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(rx)},{fmt(ry)} "
        f"v{fmt(h - 2*ry)} "
        f"a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(-rx)},{fmt(ry)} "
        f"h{fmt(-(w - 2*rx))} "
        f"a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(-rx)},{fmt(-ry)} "
        f"v{fmt(-(h - 2*ry))} "
        f"a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(rx)},{fmt(-ry)} Z"
    )

def poly_to_path(points_str, close=False):
    nums = re.findall(r"[-+]?(?:\d*\.\d+|\d+)", points_str)
    pairs = [(nums[i], nums[i+1]) for i in range(0, len(nums) - 1, 2)]
    if not pairs:
        return ""
    d = f"M{pairs[0][0]},{pairs[0][1]} " + " ".join(f"L{x},{y}" for x, y in pairs[1:])
    return d + (" Z" if close else "")

def svg_to_vector_xml(svg_bytes):
    root = ET.fromstring(svg_bytes)
    paths = []
    for elem in root.iter():
        tag = elem.tag.split("}")[-1]
        if elem.attrib.get("stroke") == "none" and elem.attrib.get("fill") == "none":
            continue
        d = None
        if tag == "path":
            raw_d = elem.attrib.get("d", "").strip()
            if raw_d == "M0 0h24v24H0z":
                continue
            d = raw_d
        elif tag == "circle":
            d = circle_to_path(elem.attrib.get("cx", 0), elem.attrib.get("cy", 0), elem.attrib.get("r", 0))
        elif tag == "ellipse":
            d = ellipse_to_path(elem.attrib.get("cx", 0), elem.attrib.get("cy", 0), elem.attrib.get("rx", 0), elem.attrib.get("ry", 0))
        elif tag == "line":
            d = line_to_path(elem.attrib.get("x1", 0), elem.attrib.get("y1", 0), elem.attrib.get("x2", 0), elem.attrib.get("y2", 0))
        elif tag == "rect":
            d = rect_to_path(
                elem.attrib.get("x", 0),
                elem.attrib.get("y", 0),
                elem.attrib.get("width", 0),
                elem.attrib.get("height", 0),
                elem.attrib.get("rx", 0),
                elem.attrib.get("ry", 0),
            )
        elif tag == "polyline":
            d = poly_to_path(elem.attrib.get("points", ""), close=False)
        elif tag == "polygon":
            d = poly_to_path(elem.attrib.get("points", ""), close=True)
        if d:
            paths.append(d)

    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="24"',
        '    android:viewportHeight="24">',
    ]
    for p in paths:
        lines.append('    <path')
        lines.append(f'        android:pathData="{p}"')
        lines.append('        android:strokeWidth="1.75"')
        lines.append('        android:strokeColor="#FFFFFF"')
        lines.append('        android:strokeLineCap="round"')
        lines.append('        android:strokeLineJoin="round" />')
    lines.append('</vector>')
    return "\n".join(lines) + "\n"

def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    urllib.request.urlretrieve(TABLER_URL, TMP_TGZ)
    svg_map = {}
    with tarfile.open(TMP_TGZ, "r:gz") as tf:
        for member in tf.getmembers():
            if member.isfile() and "/icons/outline/" in member.name and member.name.endswith(".svg"):
                icon_name = os.path.basename(member.name)[:-4]
                if icon_name in ICONS:
                    f = tf.extractfile(member)
                    if f:
                        svg_map[icon_name] = f.read()

    missing = [i for i in ICONS if i not in svg_map]
    if missing:
        raise RuntimeError(f"Missing Tabler icons: {missing}")

    for name in ICONS:
        res_name = "ic_tabler_" + name.replace("-", "_") + ".xml"
        with open(os.path.join(OUT_DIR, res_name), "w", encoding="utf-8") as out:
            out.write(svg_to_vector_xml(svg_map[name]))
    print(f"Converted {len(ICONS)} official Tabler Icons into {OUT_DIR}")

if __name__ == "__main__":
    main()
