"""Generuje domyślny układ sterowania Emerald (assets/default_layout.json).

Układ pod telefon w poziomie: joystick po lewej (pchnięcie do końca = bieg),
po prawej duży Skok, Kucnij (przełącznik), Atak/Użyj, nad paskiem Ekwipunek.
Górny pasek: Widok, Czat, Klawiatura, Pauza, UI (chowa resztę).
Pozycje 0..10000 to ułamek wolnego miejsca (10000 = przy prawej/dolnej krawędzi),
rozmiary w setnych procenta wysokości ekranu (1000 = 10% wysokości).

Uruchom: python emerald/build_layout.py
"""
import json
import os
import uuid

OUT = os.path.join(os.path.dirname(__file__), "..", "ZalithLauncher", "src", "main", "assets", "default_layout.json")


def uid(n=12):
    return uuid.uuid4().hex[:n]


def argb(hexstr, alpha):
    """'34D399', 0.7 -> liczba ARGB bez znaku, jak w formacie układu."""
    return (round(alpha * 255) << 24) | int(hexstr, 16)


def state(bg, pressed_bg, content="FFFFFF", radius=28.0, border=0, border_color=("34D399", 0.0)):
    shape = {"topStart": radius, "topEnd": radius, "bottomEnd": radius, "bottomStart": radius}
    return {
        "alpha": 1.0, "pressedAlpha": 1.0,
        "backgroundColor": bg, "pressedBackgroundColor": pressed_bg,
        "contentColor": argb(content, 1.0), "pressedContentColor": argb("0B0B0C", 1.0),
        "borderWidth": border, "pressedBorderWidth": border,
        "borderColor": argb(*border_color), "pressedBorderColor": argb(*border_color),
        "borderRadius": shape, "pressedBorderRadius": shape,
    }


def style(name, radius, accent=False):
    # ink PoterCloud z przezroczystością, wciśnięty = szmaragd
    bg = argb("0B0B0C", 0.55)
    pressed = argb("34D399", 0.85)
    # cienka jasna obwódka, żeby przyciski były widoczne także w nocy; Skok z szmaragdową
    s = state(bg, pressed, radius=radius, border=3,
              border_color=("34D399", 0.8) if accent else ("ECECE8", 0.28))
    return {"name": name, "uuid": uid(), "animateSwap": False, "commonStyle": False,
            "lightStyle": s, "darkStyle": dict(s)}


STYLE_PILL = style("emerald_pill", 22.0)
STYLE_ROUND = style("emerald_round", 100.0)
STYLE_ROUND_ACCENT = style("emerald_round_accent", 100.0, accent=True)


def text(default):
    return {"default": default, "matchQueue": []}


def button(label, x, y, w, h, events, st=STYLE_PILL, visibility="always", toggle=False, swipe=False, bold=False):
    return {
        "text": text(label),
        "uuid": uid(18),
        "position": {"x": x, "y": y},
        "buttonSize": {"type": "percentage", "widthDp": 50.0, "heightDp": 50.0,
                       "widthPercentage": w, "heightPercentage": h,
                       "widthReference": "screen_height", "heightReference": "screen_height"},
        "buttonStyle": st["uuid"],
        "textAlignment": "Center",
        "textBold": bold,
        "visibilityType": visibility,
        "clickEvents": events,
        "isSwipple": swipe,
        "isPenetrable": False,
        "isToggleable": toggle,
    }


def key(k):
    return {"type": "key", "key": k}


def mouse(btn):
    return {"type": "launcher_event", "key": btn}


def layer(name, visibility, buttons=(), joysticks=()):
    d = {"name": name, "uuid": uid(), "hide": False, "visibilityType": visibility, "normalButtons": list(buttons)}
    if joysticks:
        d["joystickButtons"] = list(joysticks)
    return d


# --- warstwy -------------------------------------------------------------
TOP_W, TOP_H = 1500, 900

top = layer("emerald_gora", "always", [
    button("Widok", 6150, 0, TOP_W, TOP_H, [key("GLFW_KEY_F5")]),
    button("Czat", 7100, 0, TOP_W, TOP_H, [key("GLFW_KEY_T")]),
    button("Klaw.", 8050, 0, TOP_W, TOP_H, [{"type": "launcher_event", "key": "launcher.event.switch_ime"}]),
    button("Pauza", 9000, 0, TOP_W, TOP_H, [key("GLFW_KEY_ESCAPE")]),
])

game = layer("emerald_gra", "in_game", [
    # prawa dolna strefa kciuka
    button("Skok", 9750, 8900, 2100, 2100, [key("GLFW_KEY_SPACE")], st=STYLE_ROUND_ACCENT, swipe=True, bold=True),
    button("Kucnij", 8500, 9900, 1500, 1500, [key("GLFW_KEY_LEFT_SHIFT")], st=STYLE_ROUND, toggle=True),
    button("Atak", 9750, 5300, 1750, 1750, [mouse("GLFW_MOUSE_BUTTON_LEFT")], st=STYLE_ROUND, swipe=True),
    button("Użyj", 8600, 6900, 1500, 1500, [mouse("GLFW_MOUSE_BUTTON_RIGHT")], st=STYLE_ROUND, swipe=True),
    # przy pasku szybkiego wyboru
    button("Ekw.", 7150, 10000, 1300, 1100, [key("GLFW_KEY_E")]),
    # nad Ekw., bo lewą stronę paska zajmuje HUD zbroi (uku's Armor HUD)
    button("Wyrzuć", 7290, 8750, 1700, 1100, [key("GLFW_KEY_Q")]),
], joysticks=[{
    "uuid": uid(18),
    "position": {"x": 900, "y": 8300},
    "sizePercentage": 3600,
    "lockEvents": [key("GLFW_KEY_LEFT_CONTROL")],
}])
# joystick w osobnej warstwie jak w upstreamie
move = layer("emerald_ruch", "in_game", joysticks=game.pop("joystickButtons"))

hidable = [top, game, move]
ui_toggle = layer("emerald_ui", "always", [
    button("UI", 10000, 0, 1000, TOP_H, [{"type": "switch_layer", "key": l["uuid"]} for l in hidable]),
])

layout = {
    "info": {
        "name": {"default": "Emerald", "matchQueue": []},
        "author": {"default": "PoterCloud", "matchQueue": []},
        "description": {"default": "Domyślny układ Emerald Launcher pod telefon", "matchQueue": []},
        "versionCode": 1,
        "versionName": "1.0",
    },
    "layers": [ui_toggle, top, game, move],
    "styles": [STYLE_PILL, STYLE_ROUND, STYLE_ROUND_ACCENT],
    "editorVersion": 12,
}

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(layout, f, ensure_ascii=False, indent=2)
print("zapisano", os.path.abspath(OUT))
