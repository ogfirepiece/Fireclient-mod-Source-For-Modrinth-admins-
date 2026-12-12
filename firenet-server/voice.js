// FireNet voice relay (no dependencies). Pairs the two people of a phone call and forwards their audio frames.
// Put this file next to server.js. server.js calls attachVoice(server) once; nothing else to install.
//
// The "room" is the random call id (32 hex chars) only the two callers know, so no extra login is needed.
// Frames (audio + video) are relayed as they are, never stored or decoded. A room holds 2 people; if a third connects
// (a client reconnecting), the oldest connection is replaced. Leaving does not kick the other person: call signals end the call.
// If you use a reverse proxy (nginx / Cloudflare / Caddy), it must allow WebSocket upgrades on /voice.
import crypto from 'node:crypto';

const GUID = '258EAFA5-E914-47DA-95CA-C5AB0DC85B11';
const ROOM_RE = /^[a-f0-9]{16,64}$/;
const MAX_FRAME = 60000;              // bytes; audio frames are ~320, video frames (small JPEGs) a few KB
const MAX_ROOMS = 2000;
const MAX_CALL_MS = 3 * 60 * 60 * 1000;
const rooms = new Map();              // room -> Set<socket>

function frame(opcode, payload) {     // server -> client frames are not masked
  const len = payload.length;
  let head;
  if (len < 126) head = Buffer.from([0x80 | opcode, len]);
  else { head = Buffer.alloc(4); head[0] = 0x80 | opcode; head[1] = 126; head.writeUInt16BE(len, 2); }
  return Buffer.concat([head, payload]);
}

export function attachVoice(server) {
  server.on('upgrade', (req, socket, head) => {
    let url;
    try { url = new URL(req.url, 'http://x'); } catch { return socket.destroy(); }
    if (url.pathname !== '/voice') return socket.destroy();

    const room = url.searchParams.get('room') || '';
    const key = req.headers['sec-websocket-key'];
    const members = rooms.get(room) || new Set();
    const bad = !key || !ROOM_RE.test(room) || (!rooms.has(room) && rooms.size >= MAX_ROOMS);
    if (bad) { socket.write('HTTP/1.1 400 Bad Request\r\nConnection: close\r\n\r\n'); return socket.destroy(); }
    while (members.size >= 2) {          // a reconnecting client replaces its own stale connection
      const oldest = members.values().next().value;
      members.delete(oldest);
      oldest.destroy();
    }

    const accept = crypto.createHash('sha1').update(key + GUID).digest('base64');
    socket.write('HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ' + accept + '\r\n\r\n');
    socket.setNoDelay(true);
    socket.setTimeout(60_000, () => socket.destroy());     // pings below keep a quiet (muted) call alive
    members.add(socket);
    rooms.set(room, members);

    let buf = head && head.length ? Buffer.from(head) : Buffer.alloc(0);
    let parts = [];
    let partsLen = 0;
    const ping = setInterval(() => { if (!socket.destroyed) socket.write(frame(0x9, Buffer.alloc(0))); }, 20_000);
    const limit = setTimeout(() => socket.destroy(), MAX_CALL_MS);

    const forward = (payload) => {
      const out = frame(0x2, payload);
      for (const other of members) if (other !== socket && !other.destroyed) other.write(out);
    };

    const parse = () => {
      while (buf.length >= 2) {
        const fin = (buf[0] & 0x80) !== 0;
        const opcode = buf[0] & 0x0f;
        const masked = (buf[1] & 0x80) !== 0;
        let len = buf[1] & 0x7f;
        let off = 2;
        if (len === 126) { if (buf.length < 4) return; len = buf.readUInt16BE(2); off = 4; }
        else if (len === 127) { if (buf.length < 10) return; len = Number(buf.readBigUInt64BE(2)); off = 10; }
        if (!masked || len > MAX_FRAME) return socket.destroy();      // clients must mask; frames stay small
        if (buf.length < off + 4 + len) return;
        const mask = buf.subarray(off, off + 4);
        const data = Buffer.from(buf.subarray(off + 4, off + 4 + len));
        for (let i = 0; i < len; i++) data[i] ^= mask[i & 3];
        buf = buf.subarray(off + 4 + len);

        if (opcode === 0x8) { socket.write(frame(0x8, Buffer.alloc(0))); return socket.end(); }
        if (opcode === 0x9) { socket.write(frame(0xA, data)); continue; }
        if (opcode === 0xA) continue;
        // 0x2 binary, 0x0 continuation (text frames are ignored)
        if (opcode === 0x2 || opcode === 0x0) {
          parts.push(data); partsLen += len;
          if (partsLen > MAX_FRAME) { parts = []; partsLen = 0; return socket.destroy(); }
          if (fin) { const whole = Buffer.concat(parts); parts = []; partsLen = 0; forward(whole); }
        }
      }
    };

    socket.on('data', (chunk) => { buf = buf.length ? Buffer.concat([buf, chunk]) : chunk; parse(); });
    socket.on('error', () => socket.destroy());
    socket.on('close', () => {
      clearInterval(ping);
      clearTimeout(limit);
      members.delete(socket);
      if (members.size === 0 && rooms.get(room) === members) rooms.delete(room);
    });
    if (buf.length) parse();
  });
}
