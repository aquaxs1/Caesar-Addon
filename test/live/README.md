# Live test

Starts the real game (Minecraft 1.21.11, Fabric) without a screen and steers it from the shell: clicks, keys, settings,
pictures. `LiveProbe.java` is a small test mod that carries out the lines `live.sh do` hands it. It is never part of a release.

## Setup

```bash
apt-get install -y xvfb imagemagick libgl1-mesa-dri libxtst6     # if missing
bash tools/anubis-1.0/mc-classpath.sh                            # Minecraft and its libraries, from Mojang
bash test/live/live.sh fetch                                     # ASM, LWJGL for Linux, Fabric API, Mixin
bash test/live/live.sh build                                     # compiles the probe
```

## Start

| Version | Variables |
| --- | --- |
| Client | `JAR="Caesar Client x.jar"` |
| Mobile | `JAR="Caesar Client x Mobile.jar" XM=imgui-java-natives-linux-1.90.0.jar` (the jar has no natives for Linux; get them from Maven Central, `io.github.spair:imgui-java-natives-linux`) |
| Advanced | `JAR=anubis-1.0.jar XM=Caesar-Addon-Advanced-x.jar` |
| Classic | `JAR=anubis-1.0.jar XM=Caesar-Addon-Classic-x.jar JV=-Dprobe.addon=classic` |

```bash
cd test/live; export JAR="Caesar Client 2.2.7.jar" G=/tmp/live-game WH=1280x720
bash live.sh start                      # title screen; "start test" loads the world "test"
bash live.sh do "create test 42" "cmd time set night" "open" "sleep 1500" "shot menu" "quit"
```

`G` is the game folder (config, worlds, `run.log`, `pictures/`). Delete `$G/config` for a fresh installation. Two games at
once need two folders. More variables: `MAXS` seconds to wait, `N` lines to print, `NAME` player name, `JV` Java options.

## Commands

| Line | What it does |
| --- | --- |
| `create name [seed]` | new creative world with commands allowed |
| `cmd time set day` | chat command, without the slash |
| `screen title\|single\|multi\|options\|pause\|inv\|web\|none` | opens a screen |
| `open`, `close` | the client's menu |
| `style Liquid Glass`, `tab SETTINGS` | menu style, tab (only after `open`) |
| `mouse x y`, `down x y [button]`, `up x y [button]`, `click x y [button]`, `drag x y x2 y2 [steps]`, `wheel n` | mouse in window pixels; `drag` keeps the button down, end it with `up` |
| `type text`, `key code [mods]` | GLFW codes. ImGui does not see these mods, use `keys.py key ctrl+a` for them. It takes one key per frame, so wait before a picture |
| `mod Name on\|off`, `set Name\|id\|value` | module, setting; a list takes its entries with commas |
| `size w h` | resizes the window, as Windows does at the start |
| `key 300` | F11, full screen and back; test it on the title screen and in a world |
| `window` | full screen or not, and in which way |
| `breakgl` | breaks the framebuffers behind the menus once; they have to come back by themselves |
| `third 0\|1\|2`, `hud on\|off` | camera, HUD |
| `stat Class\|field\|value`, `get Class\|field` | static field of an addon class |
| `catch` | prints exceptions of all threads, use it first |
| `shot name`, `fps`, `say text`, `sleep ms`, `quit` | |
| `cycle [ms]` | every module on and off |
| `sweep Names[\|\|ms[\|\|skip]]` | every value of every setting of the modules matching the regex `Names` |
| `panels Class [ms]` | opens every module's settings in the open menu (`LiquidPanel`, `SoberPanel`, `ClarityPanel`); about two minutes, set `MAXS` |

`sheet.py out.jpg columns a.jpg b.jpg ...` puts pictures side by side.

## Before a release

1. Start all four jars with a fresh config. The addons fail on Anubis in ways the client alone never shows.
2. `catch`, then `cycle` in a world.
3. `sweep` over every module that changed: once on the title screen, once with its settings open, once on the screen it draws
   on. A crash with a single value ends the game, the last `at ...` line in `run.log` names it.
4. `panels` for each menu style that was touched.

## Live backgrounds

`node scenes/shot.js aurora out.jpg t=12,30 palette=Gold` paints a background in the browser, without the game. It renders in
software, which forgives what real graphics cards do not (`pow` of a negative number, `smoothstep` with swapped edges). So also
run the reference compiler (`apt-get install glslang-tools`), with the header the client puts in front:

```bash
S=../../addons/resources-2.2.7/assets/caesar/scenes
(echo "#version 330 core"; cat $S/common.glsl $S/aurora.fsh) > /tmp/a.frag && glslangValidator /tmp/a.frag
```

## Limits

Software rendering at 2 to 10 fps: says nothing about speed or about real graphics cards. Not testable here: Windows parts
(media keys, Stream Only, AltGr in web pages) and DonutSMP.
