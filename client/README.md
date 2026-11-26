# Caesar Client 1.0.6: Source Folder Layout

Caesar Client is based on Anubis Client 0.9.9.1 by 4ldenz (GPL-3.0, see LICENSE.md). The Anubis credits are kept.

**Important:** This code was recovered from the finished JAR (decompiled) because there is no original source code. It shows the new folder layout and is good for reading and searching. It does not build 1:1 with Gradle though: some files have decompilation errors. The real, tested version is the JAR.

## Layout of `src/main/java/net/caesar/client`

| Folder | Contents |
|---|---|
| `CaesarClientMod`, `BuildConfig`, `ClientBrand` | Entry point and version |
| `account/`, `proxy/` | Accounts and proxies |
| `addon/` | Addon API |
| `config/` | Settings, profiles, share codes (`ProfileCodes`, `ProfileCodesPacker`), themes |
| `discord/` | Discord Rich Presence (`DiscordPresenceConfig` reads `config/caesar/discord.json`) |
| `event/` | Event system |
| `gui/clickgui/` | Client menu: panels, dock, theme and panel editor, widgets |
| `gui/hud/` | HUD: radar/compass, region map, coordinates, potions, toasts, HUD editor |
| `gui/icons/` | Block, item and game icons, GIF loading |
| `gui/mainmenu/` | Main menu: buttons (`ForumPill`), scene, head with laurel wreath (`LaurelWreath`) |
| `gui/mainmenu/panels/` | Accounts/proxies, credits, community popup, multiplayer bar |
| `gui/render/` | Drawing helpers (`RomanDraw`) |
| `gui/screen/` | Screens: title screen, loading screen, fullscreen, file dialogs |
| `mixin/` | Mixins into Minecraft |
| `module/` | Module system, `module/setting/` the setting types |
| `module/impl/client/` | HUD modules (radar, region map, Spotify, hotkeys) |
| `module/impl/combat/`, `movement/` | Combat and movement |
| `module/impl/misc/automation/` | Automation (Auto Eat, Auto Reconnect, Chat Macro ...) |
| `module/impl/misc/client/` | Client features (Discord Presence, Name Protect, Freecam ...) |
| `module/impl/misc/donut/` | DonutSMP-specific modules |
| `module/impl/render/esp/` | ESP, tracers, nametags, chunk finder |
| `module/impl/render/world/` | Sky, atmosphere, particles, trajectories, jump circles |
| `module/impl/render/view/` | Zoom, FOV, freelook, crosshair |
| `module/impl/render/hand/` | Hand, knife, swing animations |
| `module/impl/render/cosmetic/` | Cosmetics (laurel crown instead of the pharaoh headdress) |
| `module/impl/render/character/` | 3D character incl. uploading your own models |
| `util/render`, `util/world`, `util/sim`, `util/perf`, `util/text` | Helper classes by topic |

`net/anubis/client/gui/AndroidSystemPicker` deliberately keeps its old name because the native Android code expects exactly that name.
