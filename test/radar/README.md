# Tests for Base Radar

The core of the module (`RadarStates`, `ChunkPrint`, `GrowthClock`, `IdClock`, `GroundMap`, `ShaftMap`, `HiddenMap`, `RadarField`, `RadarCore`) knows nothing about the game's classes. So real packets of a
server can be recorded once and played back to it as often as needed, in seconds.

**Recording** (local Paper 1.21.11 server in offline mode, never a foreign server)
- `srv.sh <mode>` restarts the server, `mode` is the engine mode of its own anti-xray, 0 = off. `con.sh "<command>"` sends console commands through a pipe
- `rec.js <name> <port> <file>` (npm `minecraft-protocol`) joins as a bot and writes every chunk, entity, light and block packet into a file; `recs.sh` starts several
- `drive2.py`: six bots stand still at six places in different biomes. A recorder looks at every place from about 180 blocks away: before anybody was there again, after 5, 20 and 60 minutes, and after the bots left
- `wild.py 10 5`: 60 random places far apart. Six bots make the world there and leave; later six others look at the same places, now loaded from disk. Nobody lived there, so every find is a false alarm
- `ax.py <mode>`: bases and wild places with the server's own anti-xray switched on
- `border.py 10 5 [seed]`: the edge of explored land, where most random teleports end: the places of `wild.py` from 90 to 230 blocks beside, so that old land, half made chunks and new land are in view together
- `far.py <name>`: the occupied places from 240 and 200 blocks away
- `again.py <name>`: the occupied places once more, first from a spot where another player stood a few minutes earlier, then from one where nobody was

**Playing back**
- `states.txt` has the texts of all block states in the order of their numbers, one per line (`kelp[age=3]`), `solid.txt` one character for each of them in the same order, `1` for a closed cube (the game's `isSolidRender`).
  Both come from the game's own list of block states
- `javac -d out <modules>/{RadarStates,ChunkPrint,GrowthClock,GroundMap,ShaftMap,HiddenMap,RadarField,IdClock,RadarCore}.java *.java`
- `java -Xmx4g -cp out net.caesar.addon.advanced.modules.CoreTest <recording> <visits.json> 99 <what the server hides>`. The last argument changes the recorded chunks first: `none`, `hide` (one block below Y 0),
  `remap` (one block below Y 0, but the old list is still sent), `ages` and `agesd` (ages of kelp and cave vines, amethyst); several with commas
- `WhyMap <recording> <visits.json> <label> <place>` prints what is known about each chunk
- `LampStats` counts natural light below Y 0. `OddShare` shows which blocks tell of a change in how many chunks: anything near 100 % is made by the server itself. `Pal` prints the block lists of single sections, `FreshMiss` lists freshly made chunks that are not recognised as such
- `reg.sh <classes>` plays back everything there is and prints one short table: run it after every change to the core
- `edge.sh <classes>` does the same for the recordings of `border.py`, where every find is a false one. `EdgeKinds` lists what the core takes for changes near a base and far from it
- `HiddenCount none|cover <recording>...` counts closed shafts and rooms (`HiddenMap`) in as many recordings as there are, every chunk once. `cover` first hides natural land the way a real server does
- `gjson.py <name>` makes the list of visits for a recording that has none, one per teleport (for the bots that make the world in `wild.py`)

- Recordings of players are private, their places are not for anybody else: they never go into this repository, and neither do coordinates from them
- `Play <file.rec.gz> [its other files in order] [seconds]` plays back what the module's own "Record" button wrote (`RadarRecorder`, a new file every 25 MB), for finds on servers that cannot be set up here. It prints the places the core shows every few seconds and the finds all modules had

**Format** of a recording: one byte for the kind, a double for the seconds since the start, an int for the length, then the content, all big endian. Strings are an int for the length and UTF-8
- 1 login: own entity (-1: joined before the recording), view distance, simulation distance. 2 chunk: x, z, length, block data as sent, four light masks (sky, empty sky, block, empty block), sky light, block light (count, then 2048 bytes each), block entities (count, then x, z, y, type)
- 3 entity: number, x, y, z, kind. 4 position set by the server: x, y, z. 5 block: x, y, z, state. 6 blocks: section x, y, z, count, then state and place in the section. 7 move: number and the way. 8 position of an entity. 9 gone: count, numbers. 10 chunk forgotten. 11 view distance. 12 simulation distance. 13 light: x, z, then as in a chunk
- only from the client: 14 where you are, once a second. 15 level event: kind, x, y, z, data. 16 block event: x, y, z, two values, block. 17 sound: name, x, y, z, volume, pitch. 18 sound of an entity: name, number, volume, pitch. 19 note: what a module found. 20 height of the world: lowest section, sections. Sky light is all 0 or all 15 there

**Results** (Paper 1.21.11, view distance 8, simulation distance 5, six bases in six biomes, recorder about 180 blocks away)
- Occupied bases, 30 visits (5, 20 and 60 minutes after the bots moved in, and engine modes 1 and 2): 21 alerts (60 % or more), 4 to 33 blocks off, one 113. The other 9, mostly jungle and savanna,
  only show on the radar with 30 to 59 %. None was missed completely
- Later visits in the same session are judged more carefully, because the mobs and changes there may be your own doing: 4 of 6 bases still raise an alert
- From 200 blocks away 4 of 6 bases raise an alert, from 240 blocks 2 of 6 (kelp and spruce coast), a third shows on the radar
- 60 wild places: no alert, one guess of 10 % (eight chests that stand together), which the radar does not show. With everything below Y 0 hidden another one like it
- 120 places at the edge of explored land: no alert and no guess. Chunks there were saved half made or never worked before, so trees, patches of stone and flowing water are new in them although nobody is there.
  Before `RadarStates.isLaid` these gave wrong hints ("somebody is there", up to 50 %) at 32 of 60 such places with engine mode 2 and at 46 of 60 without anti-xray
- Left bases: only found where kelp, cane, cactus, cocoa or vines grow close by, not in plain grassland
- Places made while the recorder arrives: every new chunk is recognised, no find. This also holds for the half made chunks at the edge of what others explored
- With everything below Y 0 hidden (`hide`): 17 alerts of 30. The taiga base, which shows mostly by kelp ages, is found in 1 of 5 visits only when the ages are masked as well; the others stay about the same
- A server that makes up mob numbers and plant ages and hides everything below Y 0 (recording of a player, 11 minutes): the first core raised false alerts of 92 and 80 % there, resting on nothing but those
  numbers. `RadarCore.Tricks` recognises them now. The raided farm at the end of the recording shows with 98 %, by its hoppers, chests, pistons, observers and concrete, 25 seconds before the player is down there
- Open shafts (`ShaftMap`): 22 narrow holes of 25 blocks and more that end below Y 20 in 31,760 natural chunks, 78 in the 11,623 chunks of that recording. The server shows all of a shaft as soon as the
  player is within 16 blocks sideways, also when flying past high above it
- Closed shafts and rooms (`HiddenMap`): that server sends every section from the one with the lowest spot of a chunk's surface on upward as it is, at any distance, and plain rock in place of all below.
  Natural land covered up the same way (`HiddenCount cover`): 1 shaft (a single block of air under stone) and no room in 31,760 chunks, uncovered none of either. The recording: 73 shafts, about 15 in view after
  each teleport, and 6 rooms, one of them behind a hidden piston door. What lies at the bottom of the shafts is not known, the player went to none of them
- Tried and left out, because it tells nothing there or nature has it as well: single blocks of cobblestone, cobbled deepslate and obsidian in the ground (most have solid ground below, they fill a hole), holes under
  trapdoors (4 in the recording), closed rooms without anything in them (mineshafts), shafts full of water (the ones that are left are at the bottom of open holes)
- Loot drops and raided places (`RadarCore.isLeft`) in three recordings from a server that covers its ground: heaps of up to 130 chests or 52 ender chests in the water, single flying machines and camps
  without storage are left out, the farm and the bases with chests on dry ground stay
- "Machines and storage in sight" needs amounts that none of 31,760 natural chunks reaches (`RadarCore.Gear`), counted in worlds of this version with structures
- Paper's own anti-xray adds its ores behind the states read from disk (engine mode 2 and 3) or plain stone (mode 1) and swaps the ground. That is why ores and plain ground do not take part in reading the history
- Known limit: chunks stay in the server's memory while anybody is within 21 chunks. Where another player stood on your spot a few minutes before you and the base is close enough to keep those chunks loaded,
  their mobs look old as well: the place is found, but 70 to 200 blocks off in 5 of 6 cases (from a spot nobody had used the same bases were 9 to 47 blocks off). Models with a ring of remembered chunks or with several times of moving in were tried and did not help

**In the game**: `../RadarProbe.java` joins the same server with the real client, visits places, writes down what the module says and takes screenshots (`ingame.sh`).
