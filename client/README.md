# Caesar Client 1.0.6: Quellcode-Ordnerstruktur

Caesar Client basiert auf Anubis Client 0.9.9.1 von 4ldenz (GPL-3.0, siehe LICENSE.md). Die Anubis-Credits bleiben erhalten.

**Wichtig:** Dieser Code ist aus der fertigen JAR zurückgewonnen (dekompiliert), weil es keinen Original-Quellcode gibt. Er zeigt die neue Ordnerstruktur und ist gut zum Lesen und Suchen. Er lässt sich aber nicht 1:1 mit Gradle bauen: Einige Dateien haben Fehler vom Dekompilieren. Die echte, getestete Version ist die JAR.

## Aufbau `src/main/java/net/caesar/client`

| Ordner | Inhalt |
|---|---|
| `CaesarClientMod`, `BuildConfig`, `ClientBrand` | Einstiegspunkt und Version |
| `account/`, `proxy/` | Accounts und Proxies |
| `addon/` | Addon-Schnittstelle |
| `config/` | Einstellungen, Profile, Share-Codes (`ProfileCodes`, `ProfileCodesPacker`), Themes |
| `discord/` | Discord Rich Presence (`DiscordPresenceConfig` liest `config/caesar/discord.json`) |
| `event/` | Event-System |
| `gui/clickgui/` | Client-Menü: Panels, rechte Leiste, Theme- und Panel-Editor, Widgets |
| `gui/hud/` | HUD: Radar/Kompass, Region Map, Koordinaten, Tränke, Toasts, HUD-Editor |
| `gui/icons/` | Block-, Item- und Spiel-Icons, GIF-Laden |
| `gui/mainmenu/` | Hauptmenü: Knöpfe (`ForumPill`), Szene, Kopf mit Lorbeerkranz (`LaurelWreath`) |
| `gui/mainmenu/panels/` | Accounts/Proxies, Credits, Community-Popup, Multiplayer-Leiste |
| `gui/render/` | Zeichen-Helfer (`RomanDraw`) |
| `gui/screen/` | Bildschirme: Titelbild, Ladebildschirm, Vollbild, Dateidialoge |
| `mixin/` | Mixins in Minecraft |
| `module/` | Modul-System, `module/setting/` die Einstellungstypen |
| `module/impl/client/` | HUD-Module (Radar, Region Map, Spotify, Hotkeys) |
| `module/impl/combat/`, `movement/` | Kampf und Bewegung |
| `module/impl/misc/automation/` | Automatisierung (Auto Eat, Auto Reconnect, Chat Macro ...) |
| `module/impl/misc/client/` | Client-Funktionen (Discord Presence, Name Protect, Freecam ...) |
| `module/impl/misc/donut/` | DonutSMP-spezifische Module |
| `module/impl/render/esp/` | ESP, Tracers, Nametags, Chunk Finder |
| `module/impl/render/world/` | Himmel, Atmosphäre, Partikel, Trajectories, Jump Circles |
| `module/impl/render/view/` | Zoom, FOV, Freelook, Fadenkreuz |
| `module/impl/render/hand/` | Hand, Messer, Schwung-Animationen |
| `module/impl/render/cosmetic/` | Kosmetik (Lorbeerkrone statt Pharao-Kopfschmuck) |
| `module/impl/render/character/` | 3D Character inkl. eigene Modelle hochladen |
| `util/render`, `util/world`, `util/sim`, `util/perf`, `util/text` | Hilfsklassen nach Thema |

`net/anubis/client/gui/AndroidSystemPicker` behält absichtlich seinen alten Namen, weil der native Android-Code genau diesen Namen erwartet.
