# Caesar Client – Source Code

Caesar Client is a modified version of **Anubis Client by 4ldenz** (GPL-3.0, https://github.com/4ldenz/Anubis-client).
Caesar is also licensed under the **GPL-3.0** (see `LICENSE` and `LICENSE.md`). The Anubis credits must not be removed.

Minecraft 1.21.11, Fabric. Latest versions: **Caesar Client 2.2.0** (+ Mobile), **Caesar Addon Classic/Advanced 2.2.0** (see `CHANGELOG.md`).

## Important: how this code was made
There was no original source code for Anubis, so Caesar was built directly on top of the finished Anubis JAR
(bytecode patches with ASM plus newly written classes). That is why this repo contains two kinds of code:

* **Newly written code** (clean, compiles against the client JAR): the addons and all custom modules
  (Base Finder, Base Outline, New Chunks, Discord Alerts, Show Reasons + `/finds`, Pay Mod, Fake Stats `/sb`, Activity Tracker, Hit Marker, Trails, Player Arrows, Loot Tracker, Shulker Preview, AH Price History, Logout Spots, Death Point).
* **Decompiled code** (`client/`): the complete client tree of version 1.0.6, recovered from the JAR.
  Good for reading and searching, but it does not build 1:1 with Gradle.

A fully decompiled 1.5.6 tree is not included. Client 1.5.x is produced like this:
Anubis 1.0 + classes of the Advanced addon + the modules from `addons/advanced` → `Rebrand` → `Post10`
(see `tools/anubis-1.0/build.sh`, `tools/anubis-1.0/build-modules.sh`; since 1.7.0 `tools/anubis-1.0/build-1.8.sh` patches the 1.6.7 addons / client 1.5.8; 2.2.0 is built by `build-2.2.sh` on top of the 2.1.6 jars).

## Folders
| Folder | Contents |
|---|---|
| `addons/advanced`, `addons/classic` | Source of the 2.0.0 addons (modules, mixins, `addon.json`, `fabric.mod.json`). The modules in `advanced` are also part of the standalone client 2.0.0. |
| `client/` | Decompiled client 1.0.6 including resources (graphics, fonts, mixin configs) |
| `client-patches/1.0.7/` | Classes changed in 1.0.7 (HUD editor, Target Card, toasts, Armor Status ...) |
| `tools/anubis-1.0/` | Build tools for the addons and the client based on Anubis 1.0 (`Merge3`, `Fix10`, `Post10`, `Rebrand`, build scripts), `old/` = older module versions |
| `tools/1.0.x/` | Patchers of the 1.0.x series (rebrand, menu, icons, look, laurel wreath ...) |
| `tools/1.0.6/` | Package restructuring (`Restructure.java`, `map.txt`) and share code tests |
| `test/` | Test mods (probes) for the headless test run |

The build scripts contain paths from the development environment (`/mnt/project-files/...`, `/tmp/...`) and need to be adjusted.

## Credits
* Anubis Client: 4ldenz – https://github.com/4ldenz/Anubis-client
* Credits from Anubis: jeff, autism, Meteor Client (GPL-3.0)
* Caesar changes: Sebi
