#!/usr/bin/env python3
"""Static validation for Arcane Clash assets and registries.

Run from the project root:

    python tools/check_assets.py

Checks:
  * every registered class/passive/spell has its lang keys (en + zh);
  * every class passive / ultimate id actually exists;
  * sounds.json <-> .ogg files (both directions), optional duration check;
  * VfxVariant entries point at existing geo + 64x64 texture files;
  * HUD spell icons are 128x128 and the whitelist matches the files;
  * en_us.json / zh_cn.json key parity.

Exit code 0 when no errors were found; warnings never fail the run.
"""
from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "arcane_clash")
MAIN_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "arcaneclash")
CLIENT_JAVA = os.path.join(ROOT, "src", "client", "java", "com", "arcaneclash", "client")

errors: list[str] = []
warnings: list[str] = []


def read(path: str) -> str:
    with open(path, "r", encoding="utf-8") as handle:
        return handle.read()


def error(message: str) -> None:
    errors.append(message)


def warn(message: str) -> None:
    warnings.append(message)


def collect_classes() -> list[tuple[str, str, str]]:
    text = read(os.path.join(MAIN_JAVA, "classsystem", "ClassCatalog.java"))
    pattern = re.compile(
        r'register\("([^"]+)",\s*Faction\.([A-Z_]+),\s*House\.([A-Z]+),'
        r'\s*ChatFormatting\.[A-Z_]+,\s*\d+,\s*[\d.]+,\s*'
        r'(?:"([^"]+)"|null),\s*(?:"([^"]+)"|null)',
        re.S,
    )
    return [(m.group(1), m.group(4) or "", m.group(5) or "")
            for m in pattern.finditer(text)]


def collect_passives() -> set[str]:
    text = read(os.path.join(MAIN_JAVA, "classsystem", "Passives.java"))
    ids = set(re.findall(r'register\("([^"]+)",\s*MobEffects', text))
    ids.update(re.findall(r'new \w+Passive\(\s*ArcaneClash\.id\("([^"]+)"\)', text))
    return ids


def collect_spells() -> set[str]:
    text = read(os.path.join(MAIN_JAVA, "spell", "SpellCatalog.java"))
    ids = set(re.findall(
        r'register(?:Class|Ultimate|ClassUltimate)?\("([^"]+)"', text))
    for class_name, spell_id in (("Crucio", "crucio"),
                                 ("AvadaKedavra", "avada_kedavra"),
                                 ("BlackFlash", "black_flash")):
        if f"new {class_name}Spell()" in text:
            ids.add(spell_id)
    return ids


def check_lang(classes, passives, spells) -> None:
    lang = {}
    for name in ("en_us", "zh_cn"):
        path = os.path.join(ASSETS, "lang", f"{name}.json")
        lang[name] = json.loads(read(path))
    en, zh = lang["en_us"], lang["zh_cn"]

    missing = sorted(set(en) - set(zh))
    extra = sorted(set(zh) - set(en))
    for key in missing:
        error(f"lang: zh_cn 缺少键 {key}")
    for key in extra:
        error(f"lang: en_us 缺少键 {key}")

    def need(key: str) -> None:
        for name, table in (("en_us", en), ("zh_cn", zh)):
            if key not in table or not str(table[key]).strip():
                error(f"lang: {name} 缺少 {key}")

    for class_id, passive_id, ultimate_id in classes:
        need(f"class.arcane_clash.{class_id}")
        need(f"class.arcane_clash.{class_id}.desc")
        if passive_id:
            need(f"passive.arcane_clash.{passive_id}")
            need(f"passive.arcane_clash.{passive_id}.desc")
        if ultimate_id:
            need(f"spell.arcane_clash.{ultimate_id}")
    for passive_id in sorted(passives):
        need(f"passive.arcane_clash.{passive_id}")
    for spell_id in sorted(spells):
        need(f"spell.arcane_clash.{spell_id}")


def check_registrations(classes, passives, spells) -> None:
    for class_id, passive_id, ultimate_id in classes:
        if passive_id and passive_id not in passives:
            error(f"职业 {class_id}: 被动 {passive_id} 未注册")
        if ultimate_id and ultimate_id not in spells:
            error(f"职业 {class_id}: 大招 {ultimate_id} 未注册")
    if len(classes) == 0:
        error("没有解析到任何职业，ClassCatalog 格式可能变了")


def collect_sound_events() -> set[str]:
    text = read(os.path.join(MAIN_JAVA, "sound", "ModSounds.java"))
    return set(re.findall(r'register\("([^"]+)"\)', text))


def check_sounds() -> None:
    sounds_path = os.path.join(ASSETS, "sounds.json")
    if not os.path.exists(sounds_path):
        error("sounds.json 不存在")
        return
    try:
        data = json.loads(read(sounds_path))
    except json.JSONDecodeError as exc:
        error(f"sounds.json 不是合法 JSON: {exc}")
        return

    referenced = set()
    for event, entry in data.items():
        for sound in entry.get("sounds", []):
            name = sound if isinstance(sound, str) else sound.get("name", event)
            name = name.split(":")[-1]
            referenced.add(name)
            ogg = os.path.join(ASSETS, "sounds", f"{name}.ogg")
            if not os.path.exists(ogg):
                error(f"sounds.json: {event} 引用了不存在的 {name}.ogg")
                continue
            if shutil.which("ffprobe"):
                result = subprocess.run(
                    ["ffprobe", "-v", "error", "-show_entries",
                     "format=duration", "-of",
                     "default=noprint_wrappers=1:nokey=1", ogg],
                    capture_output=True, text=True, check=False)
                try:
                    duration = float(result.stdout.strip())
                except ValueError:
                    warn(f"{name}.ogg: 无法读取时长")
                    continue
                if duration > 6.0:
                    warn(f"{name}.ogg: 时长 {duration:.2f}s，超过 6 秒")

    for file in os.listdir(os.path.join(ASSETS, "sounds")):
        if file.endswith(".ogg") and file[:-4] not in referenced:
            warn(f"sounds/: {file} 没有被 sounds.json 引用")

    events = collect_sound_events()
    for event in sorted(events):
        if event not in data:
            error(f"ModSounds 注册了 {event}，但 sounds.json 没有对应条目")
    for event in sorted(set(data) - events):
        warn(f"sounds.json: {event} 没有对应的 ModSounds 事件")


def check_vfx() -> None:
    text = read(os.path.join(MAIN_JAVA, "entity", "vfx", "VfxVariant.java"))
    for name, asset in re.findall(r'^\s*([A-Z_]+)\("([^"]+)"', text, re.M):
        geo = os.path.join(ASSETS, "geo", "entity", "vfx", f"{asset}.geo.json")
        texture = os.path.join(ASSETS, "textures", "entity", "vfx", f"{asset}.png")
        if not os.path.exists(geo):
            error(f"VFX {name}: 缺少 {asset}.geo.json")
        else:
            try:
                json.loads(read(geo))
            except json.JSONDecodeError as exc:
                error(f"VFX {name}: {asset}.geo.json 非法: {exc}")
        if not os.path.exists(texture):
            error(f"VFX {name}: 缺少 {asset}.png")
        else:
            size = Image.open(texture).size
            if size != (64, 64):
                warn(f"VFX {name}: 贴图尺寸 {size}，预期 64x64")


def check_spell_icons() -> None:
    hud = read(os.path.join(CLIENT_JAVA, "CombatHud.java"))
    match = re.search(r'SPELL_ICON_IDS\s*=\s*Set\.of\((.*?)\);', hud, re.S)
    whitelist = set(re.findall(r'"([^"]+)"', match.group(1))) if match else set()
    icon_dir = os.path.join(ASSETS, "textures", "spell")
    files = {f[:-4] for f in os.listdir(icon_dir) if f.endswith(".png")}
    for icon in sorted(whitelist):
        if icon not in files:
            error(f"HUD 图标白名单 {icon} 没有对应贴图")
    for icon in sorted(files):
        size = Image.open(os.path.join(icon_dir, f"{icon}.png")).size
        if size != (128, 128):
            warn(f"图标 {icon}.png 尺寸 {size}，预期 128x128")
    for icon in sorted(files - whitelist):
        warn(f"图标 {icon}.png 存在但不在 HUD 白名单中")


def main() -> int:
    classes = collect_classes()
    passives = collect_passives()
    spells = collect_spells()

    check_lang(classes, passives, spells)
    check_registrations(classes, passives, spells)
    check_sounds()
    check_vfx()
    check_spell_icons()

    print(f"职业 {len(classes)} / 被动 {len(passives)} / 法术 {len(spells)}")
    for message in dict.fromkeys(warnings):
        print(f"WARN  {message}")
    for message in dict.fromkeys(errors):
        print(f"FAIL  {message}")
    if errors:
        print(f"\n{len(set(errors))} 个错误，{len(set(warnings))} 个警告")
        return 1
    print(f"\n通过，{len(set(warnings))} 个警告")
    return 0


if __name__ == "__main__":
    sys.exit(main())
