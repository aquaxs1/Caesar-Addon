# Caesar Client – Quellcode

Caesar Client ist eine geänderte Version von **Anubis Client von 4ldenz** (GPL-3.0, https://github.com/4ldenz/Anubis-client).
Caesar steht ebenfalls unter der **GPL-3.0** (siehe `LICENSE` und `LICENSE.md`). Die Anubis-Credits dürfen nicht entfernt werden.

Minecraft 1.21.11, Fabric. Neueste Versionen: **Caesar Client 1.5.6**, **Caesar Addon Classic/Advanced 1.6.6**.

## Wichtig: wie dieser Code entstanden ist
Für Anubis gab es keinen Original-Quellcode, deshalb wurde Caesar direkt auf der fertigen Anubis-JAR gebaut
(Bytecode-Patches mit ASM plus neu geschriebene Klassen). Darum gibt es zwei Arten von Code hier:

* **Neu geschriebener Code** (sauber, kompilierbar gegen die Client-JAR): die Addons und alle eigenen Module
  (Base Finder, Pay Mod, Fake Stats `/sb`, Activity Tracker, Shulker Preview, AH Price History, Logout Spots, Death Point).
* **Dekompilierter Code** (`client/`): der komplette Client-Baum von Version 1.0.6, aus der JAR zurückgewonnen.
  Gut zum Lesen und Suchen, aber nicht 1:1 mit Gradle baubar.

Ein voll dekompilierter Baum von 1.5.6 ist nicht enthalten. Client 1.5.x entsteht so:
Anubis 1.0 + Klassen des Advanced-Addons + die Module aus `addons/advanced` → `Rebrand` → `Post10`
(siehe `tools/anubis-1.0/build.sh` und `tools/anubis-1.0/build-modules.sh`).

## Ordner
| Ordner | Inhalt |
|---|---|
| `addons/advanced`, `addons/classic` | Quellcode der Addons 1.6.6 (Module, Mixins, `addon.json`, `fabric.mod.json`). Die Module in `advanced` stecken auch im Standalone-Client 1.5.6. |
| `client/` | Dekompilierter Client 1.0.6 inkl. Ressourcen (Grafiken, Schriften, Mixin-Configs) |
| `client-patches/1.0.7/` | Geänderte Klassen aus 1.0.7 (HUD-Editor, Target Card, Toasts, Armor Status ...) |
| `tools/anubis-1.0/` | Build-Werkzeuge für Addons und Client auf Basis Anubis 1.0 (`Merge3`, `Fix10`, `Post10`, `Rebrand`, Build-Skripte), `old/` = ältere Modulstände |
| `tools/1.0.x/` | Patcher der 1.0.x-Reihe (Rebrand, Menü, Icons, Look, Lorbeerkranz ...) |
| `tools/1.0.6/` | Paket-Umbau (`Restructure.java`, `map.txt`) und Tests für Share-Codes |
| `test/` | Test-Mods (Probes) für den Headless-Testlauf |

Die Build-Skripte enthalten Pfade aus der Entwicklungsumgebung (`/mnt/project-files/...`, `/tmp/...`) und müssen angepasst werden.

## Credits
* Anubis Client: 4ldenz – https://github.com/4ldenz/Anubis-client
* Credits aus Anubis: jeff, autism, Meteor Client (GPL-3.0)
* Caesar-Änderungen: Sebi
