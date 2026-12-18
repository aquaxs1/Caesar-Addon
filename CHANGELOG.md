# Changelog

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
