// recorder bot: node rec.js <name> <port> <outfile> [view]  -> binary log for the offline test of the radar
const mc = require('minecraft-protocol')
const fs = require('fs')
const mcd = require('minecraft-data')('1.21.11')
const [,, name, port, out, view] = process.argv
const fd = fs.openSync(out, 'w')
const t0 = Date.now(); const T = () => (Date.now() - t0) / 1000
function rec(type, parts){ const h = Buffer.alloc(13); h[0] = type; h.writeDoubleBE(T(), 1); const b = Buffer.concat(parts); h.writeInt32BE(b.length, 9); fs.writeSync(fd, Buffer.concat([h, b])) }
const I = (...v) => { const b = Buffer.alloc(4 * v.length); v.forEach((x, i) => b.writeInt32BE(x | 0, i * 4)); return b }
const D = (...v) => { const b = Buffer.alloc(8 * v.length); v.forEach((x, i) => b.writeDoubleBE(x, i * 8)); return b }
const S = s => { const b = Buffer.from(String(s)); return Buffer.concat([I(b.length), b]) }
function maskOf(mask){ let r = 0n; mask.forEach((m, i) => { let v; if (typeof m === 'bigint') v = BigInt.asUintN(64, m); else { v = (BigInt(m[0] >>> 0) << 32n) | BigInt(m[1] >>> 0) } r |= v << BigInt(64 * i) }); return Number(r & 0x7FFFFFFn) }
const arrs = a => Buffer.concat([I(a.length), ...a.map(x => Buffer.from(x))])
const c = mc.createClient({ host: '127.0.0.1', port: +port, username: name, version: '1.21.11', auth: 'offline', checkTimeoutInterval: 600000 })
const settings = () => c.write('settings', {locale: 'en_us', viewDistance: +(view || 8), chatFlags: 0, chatColors: true, skinParts: 127, mainHand: 1, enableTextFiltering: false, enableServerListing: true, particleStatus: 'all'})
c.on('login', p => rec(1, [I(p.entityId, p.viewDistance, p.simulationDistance)]))
c.on('map_chunk', p => rec(2, [I(p.x, p.z, p.chunkData.length), p.chunkData, I(maskOf(p.skyLightMask), maskOf(p.emptySkyLightMask), maskOf(p.blockLightMask), maskOf(p.emptyBlockLightMask)), arrs(p.skyLight), arrs(p.blockLight),
  I(p.blockEntities.length), ...p.blockEntities.map(b => I(b.x, b.z, b.y, b.type))]))
c.on('spawn_entity', p => rec(3, [I(p.entityId), D(p.x, p.y, p.z), S((mcd.entities[p.type] || {}).name || p.type)]))
c.on('position', p => { rec(4, [D(p.x, p.y, p.z)]); c.write('teleport_confirm', {teleportId: p.teleportId}) })
c.on('block_change', p => rec(5, [I(p.location.x, p.location.y, p.location.z, p.type)]))
c.on('multi_block_change', p => rec(6, [I(p.chunkCoordinates.x, p.chunkCoordinates.y, p.chunkCoordinates.z, p.records.length), ...p.records.map(r => I(Number(BigInt(r) >> 12n), Number(BigInt(r) & 4095n)))]))
for (const [n, k] of [['rel_entity_move', 7], ['entity_move_look', 7]]) c.on(n, p => rec(7, [I(p.entityId), D(p.dX / 4096, p.dY / 4096, p.dZ / 4096)]))
c.on('sync_entity_position', p => rec(8, [I(p.entityId), D(p.x, p.y, p.z)]))
c.on('entity_destroy', p => rec(9, [I(p.entityIds.length, ...p.entityIds)]))
c.on('unload_chunk', p => rec(10, [I(p.chunkX, p.chunkZ)]))
c.on('update_view_distance', p => rec(11, [I(p.viewDistance)]))
c.on('simulation_distance', p => rec(12, [I(p.distance)]))
c.on('update_light', p => rec(13, [I(p.chunkX, p.chunkZ, maskOf(p.skyLightMask), maskOf(p.emptySkyLightMask), maskOf(p.blockLightMask), maskOf(p.emptyBlockLightMask)), arrs(p.skyLight), arrs(p.blockLight)]))
c.on('chunk_batch_finished', p => c.write('chunk_batch_received', {chunksPerTick: 20}))
c.on('kick_disconnect', p => { console.log('kicked', JSON.stringify(p)); process.exit(1) })
c.on('error', e => console.log('err', e.message))
c.on('login', () => { settings(); console.log('spawned') })
process.on('SIGTERM', () => { fs.closeSync(fd); process.exit(0) })
