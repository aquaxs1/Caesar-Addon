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
- `LampStats` counts natural light below Y 0

**In the game**: `../RadarProbe.java` joins the same server with the real client, visits places, writes down what the module says and takes screenshots.
