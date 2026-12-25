# Changelog

## Caesar Addon 2.2.6 / Caesar Client 2.2.6 (+ Mobile)
- Base Radar (new module, Base Raid): finds bases from far away, also when the server hides every block and every player of them. A base cannot hide what the server does around it: chunks near a player are loaded, plants in them grow, mobs move, light is worked out again. All of that leaves marks in the packets every client gets. The module only reads them and sends nothing. Four senses:
  - Blocks (ChunkPrint): every 16x16x16 section is sent with a list of its block states. Fresh from disk the list is in scan order; states added later go to its end and states that are gone stay in it. So an unused or out of order entry means that this chunk changed after it was loaded and before you came. Chunks at the edge of explored land, which the world generator finishes only when you come, are told apart by the kind of blocks that are new in them The same goes for sections whose light is sent although it is all zero
  - Mobs (IdClock): the server counts all entities with one counter. A cow with a number from before your visit stands in a chunk somebody else keeps loaded; how far below the counter it is tells for how long
  - Plants (GrowthClock): sugar cane, cactus, kelp, cocoa, cave and nether vines and cut off leaves only grow near a player. What the world generator plants and how fast it grows is known, so they tell how long a place had company, also when its owner is offline
  - Lamps (LampScan, shared with Light Finder): torches and lamps below Y 0, hidden shulker boxes, beacons, furnaces and the like, and man made blocks that are listed without being there. What mineshafts, trial chambers, ancient cities and lush caves have as well does not count
  - RadarField puts them together: every chunk within reach, also those you do not see yet, is tried as the middle of a base, and the squares that chunks load and tick in around a player have to fit. The percentage is the chance against all other places and against "nobody here". A sign that shows up in most chunks is taken for the server's own doing and ignored
  - Shows a round radar with all signs and finds, the way there with distance, height and reasons, ring, line and tracer in the world, tinted chunks, labels, chat and toast alerts. "Look For" picks bases with somebody there, old bases or both, "Go To" the likeliest or the nearest, "Next Place" skips one, "Check Server" tells which senses work on the current server. Your own places (login spot, /home, /spawn, long stays) are left out, everything is forgotten after a teleport
  - Joins the reasons card, /finds, Discord Alerts and RTP Base Hunt
- Light Finder: light right next to lava no longer counts as a hidden lamp, its light lags behind where lava flows
- The panels of Base Radar and Light Finder and the "Why flagged" card move out of each other's way
- Build: `tools/anubis-1.0/build-2.2.6.sh`. Tested on a local Paper 1.21.11 server with six bases in six biomes, seen from about 180 blocks away (test/radar): 24 first visits gave 17 alerts, 8 to 33 blocks off, the other 7 showed on the radar with 33 to 56 percent; 60 wild places, 120 places at the edge of explored land and freshly made land gave no alert and no hint. The same with the server's own anti-xray (engine modes 1 and 2) and with everything below Y 0 hidden. In the real client (test/RadarProbe.java): alerts after about 5 seconds, finds gone after a teleport, turning it on late, RTP Base Hunt that stops at the base by itself, Light Finder unchanged (test/LightProbe.java)
- Limits: old bases only show where something grows close by (kelp, cane, cactus, cocoa, vines). If somebody else stood where you are a few minutes before, the place can be up to 200 blocks off. Not tested on DonutSMP, "Check Server" tells which senses work there

## Caesar Addon 2.2.5 / Caesar Client 2.2.5 (+ Mobile), 2026-12-24
- Sound Finder (new module, Base Raid): marks where sounds under the ground come from (note blocks, jukeboxes, pistons, dispensers, chests, doors, work blocks, players, villagers), with box, tracer, label, chat and toast alerts. Besides sound packets it reads block events and level events, which vanilla sends up to 64 blocks away (note block sounds 48, other sounds 16). It only uses what the server sends to the client and sends nothing itself. "Check Server" tells whether sounds from below Y 0 arrive on the current server and how far down you can hear. "Only Detect Under Y 0" (on by default) ignores everything above; off, Max Y sets the limit. Spots are forgotten after a teleport (RTP, home) and beyond 384 blocks. Spots join the reasons card, /finds, Discord Alerts and RTP Base Hunt (FlagReasons)
- Auto Tunnel Runner (new module, Base Raid): finds the nearest dug tunnel (1x1, 2x1, 3x3 and other sizes up to 5 wide), walks or digs to it and follows it, around bends and into the next tunnel, until it finds something. On the surface it digs down first (Dig Down To Y, default -20), without a tunnel in range it digs ahead (Max Dig Ahead). Stops at a Base Finder hit (Stop At Base Percent), storage and spawners, players and low health. Natural caves and mineshafts do not count as tunnels. It keeps away from lava, water and ice, leaves containers alone, pauses while a menu is open, starts over after a teleport and gives up when it is stuck. Space that anti-xray blanks out is treated as solid ground until the server shows it (TunnelMap, TunnelPath, AutoTunnelModule)
- Light Finder (new module, Base Raid), three modes under "Find". "Changes" (default): marks a chunk at Y 63 when light or redstone below Y 0 changes in it, with chunk outline, line, sound and a chat message with the coordinates. It compares the light the server sent before with what it sends now, and reads block updates for lamps and redstone. Left out are chunks in which you were below Y 0 yourself, amethyst, redstone ore, and flowing lava (light that moves by single steps). "Lamps": leads to light that simply burns under the ground. The server sends the block light of every chunk; the block no neighbour outshines is the lamp. In every mode a panel shows an arrow, the way ("Turn left", "Dig down"), distance and a percentage that reaches 100 at the spot, plus boxes, tracer and labels in the world. Nearby lights form one place; "Go To" picks the nearest or the one with most lights, "Next Place" skips one, visited places are left out. Lava, glow lichen and other natural light, and lamps of mineshafts, trial chambers and ancient cities are ignored; where blocks are hidden, full light in pools or in one single spot counts as lava. "Check Server" tells whether the server sends light below Y 0. Forgets everything after a teleport. Joins the reasons card, /finds, Discord Alerts and RTP Base Hunt (LightFinderModule). Own code, idea from a user request
- Base Finder: signs count far less, 0.5 points each and at most 2 per chunk. Ten signs together used to give about 90 percent, now about 12
- Autosave Config (new, on by default, Settings > General): every change to modules, settings, HUD or theme is also saved into the config "name's Autosave Config" about two seconds after the last change, without a message and without touching the active config. Written on its own thread, again when the game closes, and paused while Mod Hider hides everything. Servers and parts set for that config are kept (AutosaveConfigModule, ConfigProfilesMixin)
- Configs: "load on join" works. The reader looked for the hash of the old format key, so every config counted as broken and was never loaded on its server (ConfigProfilesMixin)
- Mod Hider: the restore key brings everything back. Hand Pose switches itself on again, and hiding a second time then replaced the saved list with that one module. Hiding now adds to the list, a module that fails does not stop the others, mouse buttons work as restore key, it also works in the pause menu and on the title screen, and one key for both hides and restores in turn
- No Inv Leak: new setting "Hide Held Item" (on by default). The item in the hand, the offhand and your own body in third person still showed what you carry; the hand now holds the stand-in item (HeldItemLeak, NoInvLeakHandMixin, NoInvLeakBodyMixin)
- No Inv Leak, Stream Only: far less work per frame. The overlay read the world behind the hotbar back from the graphics card and was redrawn 30 times a second, and waited for the card on every slot change. The hotbar slots have a plain dark ground now and are only redrawn when something changes (StreamOverlayMixin)
- Music Player widget: play and pause react at once and no longer jump back. Clicks wake the reader thread instead of waiting up to a second, the clicked state holds until the player confirms it, and covers are scaled down off the render thread and only when they change
- Build: `tools/anubis-1.0/build-2.2.5.sh`. Tested in game on the integrated server (test/SoundProbe.java): note block, piston and dispenser heard from 55 blocks above, nothing from 69, filters for natural sounds, near sounds and height, spots gone after a teleport (Sound Finder confirmed working on DonutSMP by the owner). Auto Tunnel Runner (test/TunnelProbe.java): all three tunnel sizes, a bend, lava in the way, the way down from the surface with and without blanked ground, a shore with ice, teleport, no false tunnels in natural terrain; ten signs. Fixes (test/Fixes225Probe.java): restore key after hiding once and twice and in the pause menu, held item in first person, inventory, third person and creative, autosave after a change and on exit, play/pause against a player that answers late. Light Finder (test/LightProbe.java): torches 100 blocks below found from the surface with all blocks below Y 0 hidden, guide up to 100 percent, next place, removed torch, teleport, no false light around spawn; nothing is found when the server hides the light as well. Changes: with hidden blocks a torch placed or removed is seen in chunks at the edge of view (vanilla sends light only there), with visible blocks torches and redstone everywhere; none in untouched terrain, above Y 0, in own chunks or after a teleport. Not tested: Light Finder on DonutSMP, Stream Only (Windows only, checked that the changes apply), Auto Tunnel Runner on DonutSMP, Anubis with the addon jars, Mobile
- Updated the same day (jars replaced, same version number):
  - Light Finder, "Changes": every light change is traced to its source one second later. Glow lichen, glow berries, lava (also lava that meets water), sea pickles, magma, amethyst, light from the chunk next door, light within 16 blocks of you while you are below Y 0, and ground the server only now shows no longer count. Marks go away again when a natural source comes into sight later. Hidden light of level 7 or less, or of 15, needs a second change at the same spot, because it looks the same as lichen or lava.
  - Light Finder: the first change after turning the module on is no longer missed, changes from 3 levels on count (before 4), chunks are watched 1.5 seconds after they load (before 3), and several lights in one chunk are judged one by one instead of only the brightest.
  - Light Finder: "Ignore Structures" also works for changes. With "Ignore Lava & Nature" off every change counts, however small, except near amethyst and redstone ore.
  - Limit: where the server hides blocks, a growing glow berry (14) cannot be told from a torch (14).

## Caesar Addon 2.2.4 / Caesar Client 2.2.4 (+ Mobile)
- GUI Style "Smooth Sober": port of the SoberClient menu (Violet, GPL-3.0): frosted panel over the blurred game, drifting mist, stars and comets, Saturn next to the logo, Inter font, sidebar with categories, module cards that open a settings drawer, spring animations and click, hover, open and close sounds. The dock's tabs sit in the panel. New settings: opacity, Frosted Background, Panel Background Animation, Menu Sounds and volume (SoberPanel, SoftUi, SoftRows, SoftFonts, FrostGlass)
- GUI Style "Transparent Clarity": almost clear panel with categories on top and modules in three columns, settings open next to the list. While it is open the game's menu blur is off and the dimming is lighter, so the world stays visible (ClarityPanel, ClearWorldMixin)
- GUI Style "Spin Wheel": modules on a wheel that turns with the mouse wheel or by dragging, category ring inside, details and settings of the module under the pointer on the right (WheelPanel)
- "Transparent Clarity" and "Spin Wheel" are own work; no code or files of other clients are used for them
- Custom Sky: new Sky Type "Animated" with 17 moving skies (Aurora, Galaxy, Anime, Storm, Blood Moon, Petal Dusk, Event Horizon, Frost Halo, Firefly Night, Candy Clouds, Nightshade, Phantom Mist, Synthwave, Black Hole, Sakura, Underwater, Cyberpunk), computed by shaders from SoberClient; settings for speed, brightness and Sky Quality (drawn smaller and scaled up to save GPU time), fog follows the sky (SkyShaders)
- Title Screen: new styles "Eclipse" and "Silver Valley" with moving mist, comets, falling water and dust
- Emotes: ten new ones on a second ring of the wheel: Backflip, Headspin, Sit, Meditate, Push-Ups, Dab, Robot, Floss, Lasso, Money Rain. Emotes can move the whole body now; armour, wings, cape and held items follow (EmoteBodyMixin, EmoteArmorMixin). Moving or sneaking ends an emote
- Wings & Crown: wing styles Angel, Demon, Butterfly and Energy; crown styles Laurel, Horns, Ice and Cat Ears
- Capes: Legion, Galaxy, Aurora, Lava, Ocean, Sakura, Matrix and Synthwave
- Sword Skins (new module, Visuals): 16 looks for every sword in hand and inventory, five of them animated, picked from a picture grid. Own pixel art, generated by tools/anubis-1.0/sword_skins.py. CS Knife replaces the sword model itself, so turn it off to see a skin
- Menu Animations: buttons, texts and lists inside the Settings, Config, Friends and other cards now move together with the card. They are child windows with their own draw list and were left behind; the card's shadow moves too
- "Show in HUD" and "Toggle Message" are the last two settings of every module in every menu style, below key and config (SettingOrder)
- Smooth Sober, Transparent Clarity and Spin Wheel draw every kind of setting in their own look: Atmosphere settings of Custom Sky, colours (own colour picker), keys, texts, lists, Copy/Paste Config; the item, enchantment, block and colour windows are dressed to match (SoftRows, SoftSkin, SoftEditorMixin). Right click resets a setting to its default
- Scrolling an open selection list no longer scrolls the settings behind it
- Custom Sky stands for Atmosphere in the HUD list and in toggle messages, so it does not show up twice
- Base Finder: two new signs. "Shafts & Tunnels" finds straight shafts (1x1 or 1x2, 12 deep or more) and straight 1x2 tunnels below Y 60; they back up other signs and do not raise an alert alone, and chunks you dig in yourself are left out. "Redstone Below Y 0" counts pistons, observers, hoppers, dust and the like (DugTerrain)
- Base Outline: redstone below Y 0 counts as part of a base ("Redstone Below Y 0"), new option "Only Below Y 0"
- RTP Base Hunt: "Dig Down When Empty" (off by default) digs straight down to "Dig To Y" when a spot shows nothing, checks the chunks down there and then goes on with the next RTP. Stops before visible lava, water and caves, at unbreakable blocks and without a good pickaxe (DigDown)
- Build: `tools/anubis-1.0/build-2.2.4.sh`. Tested in game (1.21.11, Xvfb): the three menu styles, menu animation frames of Settings, Config and Friends, all 17 skies, both title styles, wings, crowns, capes, emotes and sword skins. Not tested here: sounds, Sodium, Anubis with the addon jars

## Caesar Addon 2.2.3 / Caesar Client 2.2.3 (+ Mobile)
- Title Screen: the chosen title screen's scene is now also the background of the Caesar menu, Singleplayer, Multiplayer and Options (setting "Background In Menus"). It is drawn by a second ImGui context that shares the client's fonts and renderer, straight into Minecraft's main render target when the menu asks for its background, so Minecraft's widgets stay on top (TitleBackdrop, TitleBackdropMixin on DuskBackdrop.draw)
- Title Screen: new setting "Palette" recolours the backgrounds with a gradient map: Classic (Caesar red and orange, default), Original, Gold, Purple, Ocean, Emerald, Rose, Mono. Menus, text and logos keep their colours
- Title Screen: one logo per screen. The coin above the eagle wordmark (Imperium, Classic, Vanilla Plus, Larp Nebula lockup, Villa/Sakura top bar, Mare Nostrum and Island footers) is gone
- Singleplayer and Multiplayer tiles show a person and a group icon instead of the coin
- Quick Join widget: server names keep their colour codes (section sign colours, bold, underline, strikethrough, hex). Joining from the widget no longer crashes the game: the connect screen opened inside the title screen's ImGui frame, it is now queued with Minecraft.schedule like the menu buttons
- Discord widget: the real Discord logo (see NOTICE-TitleScreens.md)
- Title Screen: new style "Larp Nebula" (layout of the Larp Client title screen): "Press to enter" gate, logo anticipation and slide into the lockup, wordmark slides out from behind it, plain text navigation with selection markers. Atmosphere: Nebula (CPU port of Larp's nebula.fsh), Aurora, Gradient, Waves, None. "Press To Enter" can be switched off
- GUI Style: three new looks. Floating Panels (67Client layout: draggable category panels, 210 wide, pill search at the top), Rail Groups (Goobaa layout: icon rail in groups of three + tiles), Workspace (Larp layout: FEATURES / OTHERS navigation + module list). Middle click on a module now stars it in the list styles
- Title widgets: six new glass widgets, each with its own switch under Glass Widgets. Smooth Clock (big time without a card, digits roll on change, a gold line runs with the seconds; digits are drawn once with Java2D at 192 px so they stay sharp), Music Player (current song, cover, previous/play-pause/next, progress bar with times; Windows media session of any app, Spotify on macOS/Linux), Music Visualizer (28 bars driven by the Windows output peak meter through Core Audio, a soft beat when only the media session is known), Weather (temperature, condition, animated sun/clouds/rain/snow/fog/thunder from wttr.in, "Weather City" or automatic by IP, refreshed every 20 minutes), System Monitor (CPU, GPU and RAM load with smooth bars, temperatures where the system reports them: OSHI sensors for the CPU, nvidia-smi or the Windows GPU engine counters for the GPU), Rotating Block (textured 3D cube, choice of Grass Block, Gold, Diamond, Netherite, TNT, Crafting Table, Spawner). Left widget columns get the music widgets, right columns weather, system and block; a widget that would leave the screen is skipped. Every data source runs on a daemon thread only while its widget is on screen (TitleWidgets)
- Client settings: the Settings tab is now a wide page with the tabs General (font, hand pose, performance, Discord), Panel (menu style, Caesar Panel), Background (title screen, own background, buttons) and Widgets (widget switches, look, layout), two columns each. The card is widened by GuiStyleMixin on ClickGuiRenderer.beginCard while the page draws it
- Title Screen: own background pictures (config/caesar/backgrounds, "Choose Image..." opens the system file dialog and copies the picture there; dim and parallax), own button colours (colour, hover, text, border, opacity, roundness), widget colour, opacity, border and accent colour, and "Move Widgets On The Title Screen": drag the widgets anywhere, Reset puts them back into their columns (positions saved as screen fractions)
- Anticheat Status left the module lists and is now an element of the HUD tab ("Anticheat")
- HUD editor: the faint preview of the Region Map was drawn even with the module off and showed up behind other cards such as the target card; it is now only drawn while Region Map is on (HudRegionPreviewMixin)
- Menu styles (Window, Sidebar, Compact, Floating Panels, Rail Groups, Workspace): right-click folds a module's settings, keybind and config actions out under the module instead of opening the pop-up card
- Rotating Block widget: smaller square card, no caption
- Capes: drawn by an own cape layer (CaesarCapeLayer) keyed to your player's entity id instead of only swapping the cape in the skin record, so other mods that rewrite the skin or cape state (NoRisk, Anubis cosmetics) no longer hide it; the vanilla cape layer skips your player while Capes is on (CapeLayerMixin), so there is never a double cape
- Freecam: new "Fly Animations" settings (Fly Out Distance, Fly Out (ms), Fly Back (ms)): the camera flies out of your head to a spot behind and above you when Freecam turns on (straight up when a wall or tree is in the way) and flies back into your head when it turns off (FreecamAnim, FreecamAnimMixin at the end of Camera.setup after the client's Freecam)
- Menu Animations: now for every menu, not only Classic Panels: all GUI style windows (Window, Sidebar, Compact, Floating Panels, Rail Groups, Workspace), settings cards and the Settings page, and the title screen menu and widgets. Windows are moved by shifting their finished vertices (ImGui ShadeVertsTransformPos), so their own drawing stays untouched; a menu counts as opened again when it was not drawn for two frames
- Larp Base (new module, Visuals): shows a schematic (.litematic, .schem v1-3, vanilla .nbt from config/caesar/schematics, "Choose Schematic..." copies one there) as if it were really built. The blocks go into the client's own copy of the world, so textures, smooth lighting, light sources, chests/signs (block entity data) and footstep/block sounds are the real ones. Where the schematic has air, the real blocks in its box are hidden, except the ids in "Keep Blocks". Place Here centres it on you, with rotation and X/Y/Z offsets. Collisions stay those of the real blocks (LarpBaseMixin) so movement never disagrees with the server; server block updates inside the base become the new real block (LarpBaseWorldMixin) and arriving chunks get their base blocks at once (LarpBaseChunkMixin). Nothing is sent to the server
- GUI Style: new "Glass Look" (with Glass Opacity and Gloss): see-through glossy panels with sheen, bright rim and diagonal reflection for every GUI style, the settings cards and the Classic Panels (GlassLook). Modelled on Larp Client's glass GUI, drawn with our own code
- Liquid Glass (new module, Visuals): your own player model drawn see-through and tinted with a moving glint on top (LiquidGlassMixin wraps the model submit in LivingEntityRenderer). Modelled on Larp Client's Liquid Glass player material, built with vanilla render types
- Build: `tools/anubis-1.0/build-2.2.3.sh` (starts from the 2.2.2 jars, which already carry the Settings/Browser tabs, so no TabFix step; adds TitleLarp, TitlePalette, TitleBackdrop, TitleWidgets, TitleBackgrounds, TitleBackdropMixin and HudRegionPreviewMixin). Tested offline in game (1.21.11, Xvfb): every title style, palettes, menu backgrounds behind Multiplayer, Options and the Caesar menu, Quick Join click, the new widgets (weather live, music with a simulated song; Windows-only sources untested)

## Caesar Addon 2.2.1 / Caesar Client 2.2.1 (+ Mobile)
- Font Changer: 15 font families for chat, HUD and menus, with weight choice (fonts under their own licenses, see FONT-LICENSES.txt)
- Anticheat Status: live ON/OFF state of the DonutSMP anticheat per region (status card, overworld beams, sound and chat alert on change)
- Custom Totems: 97 totem styles for hand, hotbar and pop animation (client side only)
- Wings & Crown: wings and a gold crown on your own player (client side only)
- Capes: animated Caesar capes in 10 styles (client side only). Hidden while the 3D Character module replaces the player model
- Jelly Blocks: placed blocks wobble in
- Freelook Animations: smooth glide out and back for Freelook, distance and scroll zoom
- Menu Animations: ClickGUI panels open with Bounce, Slide Up, Drop, Cascade or Side Slide
- Credits: "SoberClient by Violet" added to the credits popup. The eight modules above are ported from SoberClient Free 1.0.0 (GPL-3.0), see addons/resources-2.2.1/NOTICE-SoberClient.md. Skin Changer was not ported: Caesar already has the same module
- Includes the unpublished 2.1.7-2.1.9 AH fixes (DonutSMP custom names, Flipper "Nonstop", faster purchase refresh)
- Build: `tools/anubis-1.0/build-2.2.1.sh` starts from the 2.1.9 jars (the 2.2.0 test jars were assembled on an old base and missed client patches such as KeyScan, the panel hook, the Anubis config-code strings and the new Discord link) and adds the 2.2.0 seed classes. In-game test (offline, vanilla 1.21.11 world): all new modules switch on without errors, screenshots checked for fonts, totems, wings, crown, capes, jelly blocks, freelook and menu animations

## Caesar Addon 2.2.0 / Caesar Client 2.2.0 (+ Mobile)
- Blink: holds your movement packets and sends them in one go (Auto Send by packet count or time, box at the position the server still sees, path of the held packets)
- BackTrack: delays other players' position updates by a few milliseconds inside a distance window, in order and without dropping anything
- Silent Aim: the server gets a look at the target when you attack, your own camera does not turn (aim point, jitter, real rotation sent right after)
- Reach: raises the entity interaction range of your client (range, chance per tick, sprint-only); the server still decides if a hit counts
- Grim Glide: steers elytra pitch with the vanilla glide equations (look-ahead planner, altitude floor), only rotation, no extra packets
- Auto Cart: follows every arrow you shoot and places a rail and a TNT minecart where it lands (hotbar needs both)
- Anti-ESP Bypass: boxes chests, shulkers, spawners and vaults from the block entities the server already sent; "Mismatch" marks containers hidden behind a different block
- Fake Roles: role badge in front of your own name in the tab list and on your name tag (your screen only)
- Mod Hider (was Self Destruct): one click switches every module off, closes the menu and clears chat; the Restore key brings back what was on. Nothing is deleted
- Hide Stream (was Anti Screenshare): keeps the game window out of screen capture (Windows display affinity of this process's own window, reset when turned off)
- Not part of 2.2.0: Fake Pay and Gambling Rigger (they fake payment proof and take items out of other players' gambling games)
- Netherite Seed Finder: type the world seed, it rebuilds the Nether with the game's own world generation in the background and boxes every generated ancient debris (green: still there, orange: generated but your client shows something else, grey with Show Mined: air now). Warns when the seed does not match what you can see. Checked against a vanilla 1.21.11 server (seed -4172144997902289642, 220 debris in the central chunks): all 220 were predicted, 7 extra predictions; a wrong seed predicted 0 of 220. Servers that change world generation are not covered
- Already in the base client and unchanged: Amethyst Bypass, Player Bypass (they live in the Anubis jar, not in the addon sources)
- Build: `tools/anubis-1.0/build-2.2.sh` (starts from the 2.1.6 jars). The new classes compile clean against the 1.5.6 client jar and the 1.21.11 Minecraft jar; In-game smoke test (standalone client 1.5.6 base, vanilla 1.21.11 server): all eleven new modules register and switch on without errors; Netherite Seed Finder showed 136 debris as present, 56 as not seen or hidden, 0 mined. What the other modules do in a fight or on a server with an anti-cheat has not been tested. The test jars were assembled on top of the 1.6.6 addon jars because the 2.1.6 jars are not available here

## Caesar Addon 2.1.6 / Caesar Client 2.1.6 (+ Mobile)
- Auction Flipper: finds AH listings you can buy and sell again for a profit, and can flip them for you, or buy and hold until the AH pays your profit (Hold mode: Fast or Safe). No item limit, "All" button in Select Items, reads several AH pages, HUD shows what it is scanning
- AH Watchlist: tells you when one of your items is on the AH for your price, and can buy it
- Background Look Up: Auction Flipper and AH Watchlist check the AH every few seconds without showing it, so you keep playing
- RTP Base Hunt: uses /rtp again and again and stops when any base-finding module (Base Finder, Base Outline, Activity Tracker, Sus Chunk, Chunk Scanner) rates a spot as a base
- Quick Home: keys for /home and /sethome, with the home chat lines hidden
- Bone Dropper: drops the bones out of the spawner you look at, page by page
- Base Finder World Seed: enter the seed (or click "Use DonutSMP Seed") and Base Finder compares chunks with the untouched world (dug tunnels, rooms, builds, mined geodes, placed spawners)
- Base Finder now also flags rotated deepslate, which only players place
- Base Finder keeps its marks when you move out of render distance ("Keep Far Marks")
- Custom Sky: picture skies for day and night, built in or your own PNGs from config/caesar/skies (only you see it)
- Realistic Water: water shaded by depth, clearer shallows and more view underwater (only you see it)
- AH Sniper Auto Price: works out Buy Below and Sell Price from the AH for you
- Caesar Panel: a click now opens its settings
- Config codes from Anubis (CP1:...) can be pasted into Caesar again
- Build: `tools/anubis-1.0/build-2.1.sh` (starts from the 2.1.0 jars; the seed engine comes from `tools/anubis-1.0/seed/build-seed.sh`, sources in `addons/seed`). `tools/anubis-1.0/ProfileFix.java` puts back the Anubis words the rebrand had replaced in the share-code reader. The DonutSMP seed is filled in at build time from a private file and is not part of this repository.

## Caesar Addon 2.0.0 / Caesar Client 2.0.0 (+ Mobile)
- Auto Order Fill (Donut Macros): runs `/order`, picks the best-paying order for your item at or above "Min Price Each", moves the items in and closes (or confirms) the delivery menu; repeats while you have at least "Min Items"
- AFK Guard (Donut): Discord webhook alerts on low health, death, kick/disconnect (with the reason) and full inventory; optional @everyone ping, cooldown, "Send Test"
- Earnings (Donut): reads your balance from the server sidebar (ignores Fake Stats) and shows earned per second, minute and hour, spent and session time in a HUD card; posts a report to a Discord webhook every N minutes or with "Send Report Now"
- Shared `Webhook` helper for the new Discord features (only discord.com webhook URLs, URLs are not shared in configs)

## Caesar Addon 1.10.0 / Caesar Client 1.9.0 (+ Mobile)
- Caesar Panel (Client category) with "Panel Mode":
  - Integrated: Caesar modules sit in the normal panels (as before)
  - Split: a draggable ANUBIS | CAESAR switch in the menu flips between the Anubis and the Caesar modules
  - Separate: the normal menu key opens the Anubis modules, the Caesar Panel module's own keybind opens the Caesar modules
- How: `tools/anubis-1.0/PanelHook.java` routes the ClickGUI's `ModuleRegistry.inCategory/revision` (and `all` in search) through `PanelView` and calls `PanelView.frame()` after each menu frame; Classic does the same with `ClickGuiPanelMixin`

## Caesar Addon 1.9.2 / Caesar Client 1.8.2 (+ Mobile)
- Auto Sell AFK (renamed from AFK Sell so it shows up when searching "auto") draws the sell zone on the ground (filled circle + outline, brighter while you stand in it; "Show Zone", "Zone Color")
- AFK Sell works together with AH Sell: items set in AH Sell stay in the inventory for the Auction House ("Keep AH Sell Items"), and AFK Sell waits while AH Sell has menus open

## Caesar Addon 1.9.1 / Caesar Client 1.8.1 (+ Mobile)
- New Auto Sell AFK (Donut Macros, id `afk-sell`): sells on its own while you are away. When sellable items are in your inventory it runs `/sell`, moves them into the menu and closes it ("Close Menu"), or clicks the last slot ("Confirm Slot"), or only runs a command such as `/sell all` ("Command Only"). Settings: Min Stacks, Every (s), Never Sell list, Keep Gear (never sells tools, weapons or armour), and an optional Sell Zone ("Set Zone Here" + radius) so it only sells while you stand at your farm's drop spot

## Caesar Addon 1.9.0 / Caesar Client 1.8.0 (+ Mobile)
- New Visuals: Kill Effect (lightning or particles where something you hit dies), Hit Bubbles, Sonar (pulse ring that lights up players), Chams (see-through body shapes, also through walls), Keystrokes (WASD, mouse buttons, CPS), Smooth Hotbar, Pet, Satellite, Ambient Particles, Firework ESP
- All effects are client-side only

## Caesar Addon 1.8.2 / Caesar Client 1.7.3 (+ Mobile)
- Fix: keybinds could only be removed with Esc, and a click while the key picker was open bound "Mouse 1" (on mobile every tap did). Backspace and Delete now remove a bind, the left mouse button (on Android also the right one) is no longer captured, and tapping the bind chip again removes the bind (`tools/anubis-1.0/KeyClear.java` + `keyscan/KeyScan.java`; Classic: `ClickGuiKeyMixin`)

## Caesar Client 1.7.2 Mobile
- Fix: keybinds did not work on mobile. Key presses are recorded again for Android and keybind polling and the ClickGUI key picker read them through `CaesarKeys` (`tools/anubis-1.0/MobKeys.java`, applied by `build-1.8.sh`)

## Caesar Addon 1.8.1 / Caesar Client 1.7.1
- Base Outline marks a base area as ACTIVE (red box, "BASE · ACTIVE" label, chat message) when Activity Tracker flags it or a neighbouring chunk
- Base Outline joins the "Why flagged" card, the combined chance, `/finds` and Discord Alerts

## Caesar Addon 1.8.0 / Caesar Client 1.7.0
- Discord Alerts: posts finds from `/finds` above a chosen percentage to a Discord webhook (URL is not shared in configs, only discord.com webhooks)
- New Chunks: freshly generated chunks (flowing fluid right after the chunk arrives) in red, chunks that existed before in green
- Base Outline: one box around each group of player-placed storage, furnaces, beds and signs; skips villages, trial chambers and ancient cities
- Hit Marker, Trails, Player Arrows (Visuals) and Loot Tracker (Misc)

## Caesar Addon 1.7.1 / Caesar Client 1.6.1
- Combined chance in the "Why flagged" card when several modules flag the same spot
- `/finds [count|copy|clear|file]`: list of every flagged spot, also saved to `config/caesar/finds/<server>.csv` (written in the background)

## Caesar Addon 1.7.0 / Caesar Client 1.6.0
- Activity Tracker ignores anti-xray reveals ("Ignore Reveals", "Reveal Burst") and blocks mined inside 3x3 tunnels ("Ignore 3x3 Tunnels")
- "Show Reasons" option in Activity Tracker, Sus Chunk Finder, Better Sus Chunk and Chunk Scanner: a card explains why a chunk is flagged

## Caesar Addon 1.6.7 / Caesar Client 1.5.8
- New Caesar Discord invite (discord.gg/Yn2jKvVUc8), "Anubis Discord" module removed
