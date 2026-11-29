#!/usr/bin/env python3
"""Build the GeckoLib assets for Nagini from the vendored Blockbench project.

Source art lives in tools/nagini/ (deep_green_snake.bbmodel + five 16x16
textures). This script produces:

  src/main/resources/assets/arcane_clash/geo/entity/nagini.geo.json
  src/main/resources/assets/arcane_clash/animations/entity/nagini.animation.json
  src/main/resources/assets/arcane_clash/textures/entity/nagini.png

The model uses one texture per face (skin / belly / head / eye / tongue), but
GeckoLib renders a single texture per model, so the five 16x16 tiles are packed
into one 128x64 atlas (2x upscaled, nearest neighbour) and every cube face UV
is offset into its own tile.

Run from the project root:
    python tools/build_nagini_assets.py
"""
from __future__ import annotations

import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_DIR = os.path.join(ROOT, "tools", "nagini")
BBMODEL = os.path.join(SRC_DIR, "deep_green_snake.bbmodel")
TEXTURE_DIR = os.path.join(SRC_DIR, "textures")

ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "arcane_clash")
GEO_OUT = os.path.join(ASSETS, "geo", "entity", "nagini.geo.json")
ANIM_OUT = os.path.join(ASSETS, "animations", "entity", "nagini.animation.json")
TEX_OUT = os.path.join(ASSETS, "textures", "entity", "nagini.png")

TILE = 32            # 2x the 16px source tiles, keeps pixel art crisp
COLUMNS = 4
ATLAS_W = TILE * COLUMNS
ATLAS_H = TILE * 2
FACES = ("north", "east", "south", "west", "up", "down")


def tile_origin(index: int) -> tuple[int, int]:
    return (index % COLUMNS) * TILE, (index // COLUMNS) * TILE


def load_source() -> dict:
    with open(BBMODEL, "r", encoding="utf-8") as handle:
        return json.load(handle)


def build_texture_atlas(source: dict) -> None:
    atlas = Image.new("RGBA", (ATLAS_W, ATLAS_H), (0, 0, 0, 0))
    for index, texture in enumerate(source["textures"]):
        path = os.path.join(TEXTURE_DIR, texture["name"])
        if not os.path.exists(path):
            raise SystemExit(f"missing texture: {path}")
        tile = Image.open(path).convert("RGBA")
        if tile.size != (TILE // 2, TILE // 2):
            tile = tile.resize((TILE // 2, TILE // 2), Image.NEAREST)
        tile = tile.resize((TILE, TILE), Image.NEAREST)
        atlas.paste(tile, tile_origin(index))
    os.makedirs(os.path.dirname(TEX_OUT), exist_ok=True)
    atlas.save(TEX_OUT)
    print(f"texture  {TEX_OUT}  {atlas.size[0]}x{atlas.size[1]}")


def face_uv(texture_index: int) -> dict:
    x, y = tile_origin(texture_index)
    return {"uv": [x, y], "uv_size": [TILE, TILE]}


def build_cube(element: dict) -> dict:
    origin = [round(float(v), 4) for v in element["from"]]
    size = [round(float(element["to"][i]) - float(element["from"][i]), 4)
            for i in range(3)]
    uv = {face: face_uv(element["faces"][face]["texture"]) for face in FACES
          if face in element["faces"]}
    cube = {"origin": origin, "size": size, "uv": uv}
    rotation = element.get("rotation")
    if rotation and any(abs(float(v)) > 1e-6 for v in rotation):
        cube["rotation"] = [round(float(v), 4) for v in rotation]
        cube["pivot"] = [round(float(v), 4) for v in element.get("origin", origin)]
    return cube


def build_bones(source: dict) -> list[dict]:
    elements = {element["uuid"]: element for element in source["elements"]}
    bones: list[dict] = []

    def walk(node: dict, parent: str | None) -> None:
        bone: dict = {
            "name": node["name"],
            "pivot": [round(float(v), 4) for v in node["origin"]],
        }
        if parent is not None:
            bone["parent"] = parent
        rotation = node.get("rotation")
        if rotation and any(abs(float(v)) > 1e-6 for v in rotation):
            bone["rotation"] = [round(float(v), 4) for v in rotation]

        cubes = []
        child_bones = []
        for child in node.get("children", []):
            if isinstance(child, str):
                cubes.append(build_cube(elements[child]))
            else:
                child_bones.append(child)
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)
        for child in child_bones:
            walk(child, node["name"])

    for root in source["outliner"]:
        if isinstance(root, dict):
            walk(root, None)
    return bones


def build_geometry(source: dict) -> dict:
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.arcane_clash.nagini",
                    "texture_width": ATLAS_W,
                    "texture_height": ATLAS_H,
                    "visible_bounds_width": 4,
                    "visible_bounds_height": 2,
                    "visible_bounds_offset": [0, 0.5, 0],
                },
                "bones": build_bones(source),
            }
        ],
    }


def build_animation(source: dict) -> dict:
    animation = source["animations"][0]
    bones: dict[str, dict] = {}
    for animator in animation["animators"].values():
        names = {"rotation": "rotation", "position": "position", "scale": "scale"}
        channels: dict[str, dict] = {}
        for keyframe in animator["keyframes"]:
            channel = names.get(keyframe["channel"])
            if channel is None:
                continue
            point = keyframe["data_points"][0]
            value = [round(float(point.get("x", 0.0)), 4),
                     round(float(point.get("y", 0.0)), 4),
                     round(float(point.get("z", 0.0)), 4)]
            timestamp = f"{float(keyframe['time']):.3f}"
            channels.setdefault(channel, {})[timestamp] = value
        if channels:
            bones[animator["name"]] = channels

    return {
        "format_version": "1.8.0",
        "animations": {
            animation["name"]: {
                "loop": animation.get("loop") == "loop",
                "animation_length": round(float(animation["length"]), 4),
                "bones": bones,
            }
        },
    }


def write_json(path: str, payload: dict) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(payload, handle, indent=2)
        handle.write("\n")
    print(f"json     {path}")


def main() -> int:
    source = load_source()
    write_json(GEO_OUT, build_geometry(source))
    write_json(ANIM_OUT, build_animation(source))
    build_texture_atlas(source)
    return 0


if __name__ == "__main__":
    sys.exit(main())
