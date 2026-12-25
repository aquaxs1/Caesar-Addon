# Tests for Base Radar

The core of the module (`RadarStates`, `ChunkPrint`, `GrowthClock`, `IdClock`, `RadarField`, `RadarCore`) knows nothing about the game's classes. So real packets of a
server can be recorded once and played back to it as often as needed, in seconds.

**Recording** (local Paper 1.21.11 server in offline mode, never a foreign server)
- `srv.sh <mode>` restarts the server, `mode` is the engine mode of its own anti-xray, 0 = off. `con.sh "<command>"` sends console commands through a pipe
- `rec.js <name> <port> <file>` (npm `minecraft-protocol`) joins as a bot and writes every chunk, entity, light and block packet into a file; `recs.sh` starts several
- `drive2.py`: six bots stand still at six places in different biomes. A recorder looks at every place from about 180 blocks away: before anybody was there again, after 5, 20 and 60 minutes, and after the bots left
- `wild.py 10 5`: 60 random places far apart. Six bots make the world there and leave; later six others look at the same places, now loaded from disk. Nobody lived there, so every find is a false alarm
- `ax.py <mode>`: bases and wild places with the server's own anti-xray switched on

**Playing back**
- `states.txt` has the texts of all block states in the order of their numbers, one per line (`kelp[age=3]`)
- `javac -d out <modules>/{RadarStates,ChunkPrint,GrowthClock,RadarField,IdClock,RadarCore}.java *.java`
- `java -Xmx4g -cp out net.caesar.addon.advanced.modules.CoreTest <recording> <visits.json> 99 <what the server hides>`. The last argument changes the recorded chunks first: `none`, `hide` (one block below Y 0),
  `remap` (one block below Y 0, but the old list is still sent), `ages` and `agesd` (ages of kelp and cave vines, amethyst); several with commas
- `WhyMap <recording> <visits.json> <label> <place>` prints what is known about each chunk
- `LampStats` counts natural light below Y 0. `OddShare` shows which blocks tell of a change in how many chunks: anything near 100 % is made by the server itself. `Pal` prints the block lists of single sections, `FreshMiss` lists freshly made chunks that are not recognised as such
- `gjson.py <name>` makes the list of visits for a recording that has none, one per teleport (for the bots that make the world in `wild.py`)

**Results** (Paper 1.21.11, view distance 8, simulation distance 5, recorder about 180 blocks from the base)
- 60 wild places: no find at all, also with everything below Y 0 hidden and plant ages masked
- Occupied bases: 6 of 6 after 5 minutes, 5 of 6 after 20 and 60 minutes at 60 % or more for "somebody is there" (the sixth 46 and 47 %), mostly 10 to 50 blocks off
- Left bases: only found where kelp, cane, cactus, cocoa or vines grow close by, not in plain grassland
- Places made while the recorder arrives: every new chunk is recognised, no find. This also holds for the half made chunks at the edge of what others explored
- Paper's own anti-xray, engine modes 1 and 2: 6 of 6 occupied bases, 8 to 25 blocks off, no find at wild and new places. It adds its ores behind the states read from disk (engine mode 2 and 3) or plain stone (mode 1) and swaps the ground. That is why ores and plain ground do not take part in reading the history

**In the game**: `../RadarProbe.java` joins the same server with the real client, visits places, writes down what the module says and takes screenshots.
