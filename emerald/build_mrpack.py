"""
Składa domyślną paczkę Emerald (.mrpack) z profilu Modrinth App użytkownika.

- mody: dopasowanie po SHA1 do Modrinth (pobierane z CDN Modrinth przy instalacji);
  czego nie ma na Modrinth, trafia do overrides/mods
- wycięte: Iris, ReplayMod, Veinminer (wyłączony), shadery
- dodane: mody wydajnościowe pod telefon
- overrides: config, resourcepacki (tylko włączone), options.txt dostrojone (bez listy serwerów) pod telefon

Użycie: python -I build_mrpack.py <katalog_profilu> <plik_wyjsciowy.mrpack>
"""
import hashlib
import json
import os
import shutil
import sys
import tempfile
import urllib.request
import zipfile

MC = "1.21.11"
FABRIC_LOADER = "0.20.1"
PACK_NAME = "Emerald 1.21.11"
PACK_VERSION = "0.4.2"
UA = "emerald-launcher-pack-builder"

# mody z profilu, których nie bierzemy na telefon
# voicechat: natywne kodeki (Opus/RNNoise) są budowane pod glibc i nie ładują się na Androidzie
# custom-glow-enchantment-outline: usunięty w 0.4.1, punchy: w 0.4.2
EXCLUDE_PREFIXES = ("iris-", "replaymod-", "voicechat-", "ImmediatelyFast-",
                    "custom-glow-enchantment-outline", "punchy-")
# dodatkowe mody wydajnościowe (slug Modrinth)
# bez immediatelyfast: grupuje rysowanie HUD i na części mobilnych sterowników HUD/ekwipunek znikał
EXTRA_MODS = ["lithium", "ferrite-core", "entityculling", "moreculling", "cloth-config",
              # PvP/HUD (0.3.0); ukulib i walksylib to ich wymagane biblioteki
              "ukus-armor-hud", "ukulib", "cpvp", "shield-statuses", "crosshair-addons-public", "walksylib"]
# configi niepotrzebne lub szkodliwe na telefonie
EXCLUDE_CONFIG = {"iris.properties", "iris-excluded.json", "replaymod.json",
                  "replaymod-rendersettings.json", "Veinminer", "sodium-fingerprint.json", "voicechat", "punchy"}
# ciężkie mody kosmetyczne: w paczce jako wyłączone (.jar.disabled), do włączenia w menedżerze modów
DISABLED_PREFIXES = ("entity_model_features", "entity_texture_features", "skinlayers3d")
RESOURCEPACKS = ["Fancy Crops v1.3.zip", "Low Fire.zip"]

# ustawienia gry pod telefon (nadpisują options.txt z PC)
MOBILE_OPTIONS = {
    "renderDistance": "6",
    "simulationDistance": "5",
    "maxFps": "60",
    "enableVsync": "false",
    "biomeBlendRadius": "0",
    "mipmapLevels": "0",
    "maxAnisotropyBit": "1",  # zakres gry to 1..4
    "entityShadows": "false",
    "particles": "2",
    "cloudStatus": "\"false\"",
    "ao": "false",
    "chunkSectionFadeInTime": "0.0",
    "weatherRadius": "3",
    "menuBackgroundBlurriness": "0",
    "entityDistanceScaling": "0.75",
    "prioritizeChunkUpdates": "0",
    "graphicsPreset": "\"custom\"",
    # przycisk „Widok” wysyła F5; na PC widok był pod klawiszem `
    "key_key.togglePerspective": "key.keyboard.f5",
    "guiScale": "3",
}


def http_json(url, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, headers={
        "User-Agent": UA, "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def file_hashes(path):
    h1, h512 = hashlib.sha1(), hashlib.sha512()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h1.update(chunk)
            h512.update(chunk)
    return h1.hexdigest(), h512.hexdigest()


def entry_from_version_file(vfile):
    return {
        "path": f"mods/{vfile['filename']}",
        "hashes": {"sha1": vfile["hashes"]["sha1"], "sha512": vfile["hashes"]["sha512"]},
        "env": {"client": "required", "server": "unsupported"},
        "downloads": [vfile["url"]],
        "fileSize": vfile["size"],
    }


def latest_version(slug):
    q = f'?game_versions=["{MC}"]&loaders=["fabric"]'
    url = f"https://api.modrinth.com/v2/project/{slug}/version" + urllib.parse.quote(q, safe="?=&")
    vs = http_json(url)
    if not vs:
        raise SystemExit(f"Brak wersji {slug} dla {MC}")
    return vs[0]


def main(profile, out):
    mods_dir = os.path.join(profile, "mods")
    jars = sorted(f for f in os.listdir(mods_dir)
                  if f.endswith(".jar") and not f.startswith(EXCLUDE_PREFIXES))

    local = {}
    for j in jars:
        sha1, _ = file_hashes(os.path.join(mods_dir, j))
        local[sha1] = j

    found = http_json("https://api.modrinth.com/v2/version_files",
                      {"hashes": list(local), "algorithm": "sha1"})

    files, overrides_mods, project_ids = [], [], set()
    disabled_mods = []
    for sha1, jar in local.items():
        v = found.get(sha1)
        if jar.startswith(DISABLED_PREFIXES):
            disabled_mods.append(jar)
            if v:
                project_ids.add(v["project_id"])
            print(f"  wyłączony {jar}")
        elif v:
            vf = next(f for f in v["files"] if f["hashes"]["sha1"] == sha1)
            files.append(entry_from_version_file(vf))
            project_ids.add(v["project_id"])
            print(f"  modrinth  {jar}")
        else:
            overrides_mods.append(jar)
            print(f"  wbudowany {jar}")

    for slug in EXTRA_MODS:
        v = latest_version(slug)
        if v["project_id"] in project_ids:
            continue
        vf = next((f for f in v["files"] if f.get("primary")), v["files"][0])
        files.append(entry_from_version_file(vf))
        project_ids.add(v["project_id"])
        for dep in v.get("dependencies", []):
            if dep["dependency_type"] == "required" and dep.get("project_id") not in project_ids:
                print(f"  UWAGA: {slug} wymaga {dep.get('project_id')}")
        print(f"  dodany    {vf['filename']}")

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": PACK_VERSION,
        "name": PACK_NAME,
        "summary": "powered by PoterCloud",
        "files": sorted(files, key=lambda f: f["path"]),
        "dependencies": {"minecraft": MC, "fabric-loader": FABRIC_LOADER},
    }

    with tempfile.TemporaryDirectory() as tmp:
        ov = os.path.join(tmp, "overrides")
        os.makedirs(os.path.join(ov, "mods"))
        for jar in overrides_mods:
            shutil.copy2(os.path.join(mods_dir, jar), os.path.join(ov, "mods", jar))
        for jar in disabled_mods:
            shutil.copy2(os.path.join(mods_dir, jar), os.path.join(ov, "mods", jar + ".disabled"))

        shutil.copytree(os.path.join(profile, "config"), os.path.join(ov, "config"),
                        ignore=lambda d, names: [n for n in names if n in EXCLUDE_CONFIG])

        os.makedirs(os.path.join(ov, "resourcepacks"))
        for rp in RESOURCEPACKS:
            shutil.copy2(os.path.join(profile, "resourcepacks", rp), os.path.join(ov, "resourcepacks", rp))

        # servers.dat celowo pomijany: paczka nie zawiera żadnych adresów serwerów

        with open(os.path.join(profile, "options.txt"), encoding="utf-8") as f:
            lines = [l for l in f.read().splitlines() if not l.startswith("lastServer:")]
        seen = set()
        for i, line in enumerate(lines):
            key = line.split(":", 1)[0]
            if key in MOBILE_OPTIONS:
                lines[i] = f"{key}:{MOBILE_OPTIONS[key]}"
                seen.add(key)
        lines += [f"{k}:{v}" for k, v in MOBILE_OPTIONS.items() if k not in seen]
        with open(os.path.join(ov, "options.txt"), "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(lines) + "\n")

        if os.path.exists(out):
            os.remove(out)
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
            z.writestr("modrinth.index.json", json.dumps(index, indent=2, ensure_ascii=False))
            for root, _, names in os.walk(ov):
                for n in names:
                    full = os.path.join(root, n)
                    z.write(full, os.path.relpath(full, tmp).replace(os.sep, "/"))

    print(f"\n{len(files)} modów z Modrinth, {len(overrides_mods)} wbudowanych -> {out}"
          f" ({os.path.getsize(out) // 1024} KiB)")


if __name__ == "__main__":
    import urllib.parse  # noqa: E402
    main(sys.argv[1], sys.argv[2])
