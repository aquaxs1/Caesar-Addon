# Changelog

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
