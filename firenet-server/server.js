// FireNet: friends, chat, Firecoins, store and cosmetics for the FireClient launcher and mod.
// No dependencies. Run: node server.js   (DEV_AUTH=1 skips Mojang verification for local testing)
import http from 'node:http';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { CATALOG, byId } from './catalog.js';
import { clientRoutes } from './client-routes.js';
import { attachVoice } from './voice.js';
import { blockedWord } from './chat-filter.js';

// Wings, emotes, name effects and 3D hats are store items too (added here so catalog.js stays as it is). Price 0 = free for everyone.
const EMOTE_DESC = 'Hold G in game and pick it from the emote wheel. Everyone with FireClient sees it.';
const EXTRA_ITEMS = [
  // wings: id, name, price, desc
  ...[
    ['phoenix', 'Phoenix Wings', 400, 'Blazing feathers that shimmer from gold to flame.'],
    ['angel', 'Angel Wings', 500, 'Pure white feathers with golden tips.'],
    ['dragon', 'Dragon Wings', 700, 'Crimson membrane wings on bony fingers.'],
    ['crystal', 'Crystal Wings', 600, 'Sharp icy crystal plates.'],
    ['butterfly', 'Butterfly Wings', 350, 'Fluttering pink and violet wings.'],
    ['shadow', 'Shadow Wings', 800, 'Dark bat wings with a purple glow.'],
  ].map(([id, name, price, desc]) => ({ id: 'wing_' + id, type: 'wings', name, price, desc })),
  // emotes: id, name, price
  ...[
    ['wave', 'Wave', 0], ['dance', 'Dance', 0], ['clap', 'Clap', 40], ['cheer', 'Cheer', 60], ['bow', 'Bow', 60],
    ['flex', 'Flex', 80], ['sit', 'Sit', 40], ['shrug', 'Shrug', 50], ['salute', 'Salute', 60], ['laugh', 'Laugh', 80],
    ['headbang', 'Headbang', 100], ['point', 'Point', 40], ['robot', 'Robot', 120], ['dab', 'Dab', 100], ['think', 'Think', 40],
    ['facepalm', 'Facepalm', 60], ['hug', 'Hug', 80], ['kick', 'Kick', 90], ['jumpingjack', 'Jumping Jack', 100], ['nod', 'Nod', 30],
    ['shake', 'No', 30], ['boxing', 'Boxing', 110], ['guitar', 'Air Guitar', 130], ['march', 'March', 70], ['stretch', 'Stretch', 50],
    ['zombie', 'Zombie', 120], ['sitchill', 'Sit Chill', 50],
  ].map(([id, name, price]) => ({ id: 'emote_' + id, type: 'emote', name, price, desc: EMOTE_DESC })),
  // name effects: id, name, price, desc
  ...[
    ['rainbow', 'Rainbow', 100, 'Your whole name cycles through the rainbow.'],
    ['rainbow_wave', 'Rainbow Wave', 200, 'A rainbow that rolls along your name.'],
    ['gradient', 'Gradient', 120, 'Smooth wave between your two colors.'],
    ['pulse', 'Pulse', 80, 'Your name breathes between two colors.'],
    ['neon', 'Neon', 200, 'Flickering neon glow.'],
    ['sparks', 'Sparks', 250, 'White sparks twinkle in your name.'],
    ['glitch', 'Glitch', 300, 'Letters glitch in your second color.'],
    ['fire', 'Fire', 400, 'Burning orange-yellow flames.'],
  ].map(([id, name, price, desc]) => ({ id: 'namefx_' + id, type: 'namefx', name, price, desc })),
  // 3D hats: id, name, price, desc
  ...[
    ['crown', 'Royal Crown', 900, 'A shiny gold crown with a red gem.'],
    ['wizard', 'Wizard Hat', 700, 'Pointy and full of stars.'],
    ['tophat', 'Top Hat', 600, 'Distinguished.'],
    ['catears', 'Cat Ears', 500, 'Nyaa! Ears that twitch.'],
    ['halo', 'Halo', 800, 'Floating, slowly spinning light.'],
    ['devil', 'Devil Horns', 650, 'A little mischief.'],
    ['santa', 'Santa Hat', 550, 'Ho ho ho!'],
    ['party', 'Party Hat', 450, "Let's celebrate!"],
    ['viking', 'Viking Helmet', 850, 'For glory!'],
    ['flame', 'Flame Crown', 1000, 'A crown of living fire.'],
    ['propeller', 'Propeller Cap', 600, "Spins when you move... and when you don't."],
    ['bunny', 'Bunny Ears', 500, 'Long ears that wobble.'],
  ].map(([id, name, price, desc]) => ({ id: 'hat3d_' + id, type: 'hat', name, price, desc })),
  // more name effects
  ...[
    ['ocean', 'Ocean', 250, 'Deep blue to turquoise waves.'],
    ['sunset', 'Sunset', 250, 'Pink-red to golden hour.'],
    ['toxic', 'Toxic', 300, 'Glowing acid green.'],
    ['ice', 'Ice', 300, 'Frosty blue with glittering sparks.'],
    ['gold', 'Gold', 500, 'A shine sweeps across golden letters.'],
    ['candy', 'Candy', 350, 'Pink and cyan, taking turns.'],
    ['matrix', 'Matrix', 400, 'Green code glitches.'],
    ['storm', 'Storm', 450, 'Grey clouds with lightning flashes.'],
    ['blood', 'Blood', 350, 'Pulsing deep red.'],
    ['galaxy', 'Galaxy', 500, 'Shifting purple and blue space.'],
    ['police', 'Police', 400, 'Red and blue lights.'],
    ['aurora', 'Aurora', 450, 'Northern lights green to blue.'],
  ].map(([id, name, price, desc]) => ({ id: 'namefx_' + id, type: 'namefx', name, price, desc })),
];
for (const it of EXTRA_ITEMS) {
  if (!byId[it.id]) { CATALOG.push(it); byId[it.id] = it; }
}
// hats are 3D models bundled in the mod now (ids hat3d_*): the old image hats leave the shop
for (let i = CATALOG.length - 1; i >= 0; i--) {
  if (CATALOG[i].type === 'hat' && !CATALOG[i].id.startsWith('hat3d_')) { delete byId[CATALOG[i].id]; CATALOG.splice(i, 1); }
}
const FREE_IDS = () => CATALOG.filter(i => i.price === 0).map(i => i.id);
const ownedList = (u) => [...new Set([...u.owned, ...FREE_IDS()])];
const ownsItem = (u, id) => u.owned.includes(id) || byId[id]?.price === 0;

const __dir = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.PORT || 8787);
const DEV_AUTH = process.env.DEV_AUTH === '1';
const SECRET = process.env.FIRENET_SECRET || (() => {
  const f = path.join(__dir, 'data', 'secret.txt');
  if (!fs.existsSync(f)) { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, crypto.randomBytes(32).toString('hex')); }
  return fs.readFileSync(f, 'utf8').trim();
})();
const DB_FILE = process.env.FIRENET_DB || path.join(__dir, 'data', 'db.json');
export const CLAIM_AMOUNT = 5;
export const CLAIM_COOLDOWN_MS = Number(process.env.CLAIM_COOLDOWN_MS ?? 30 * 60 * 1000);
export const WHEEL_PRIZES = [
  { won: 10, weight: 120 },
  { won: 1, weight: 60 },
  { won: 5, weight: 40 },
  { won: 100, weight: 12 },
  { won: 1000, weight: 6 },
  { won: 2000, weight: 2 },
];
export const WHEEL_COOLDOWN_MS = Number(process.env.WHEEL_COOLDOWN_MS ?? 7 * 24 * 3600_000);
function rollWheel() {
  const total = WHEEL_PRIZES.reduce((s, p) => s + p.weight, 0);
  let r = Math.random() * total;
  for (const p of WHEEL_PRIZES) { r -= p.weight; if (r < 0) return p.won; }
  return WHEEL_PRIZES[0].won;
}
const ONLINE_MS = 45_000;

// ---------------------------------------------------------------- storage
let db = { users: {}, friends: {}, requests: [], messages: [], nextMsg: 1 };
if (fs.existsSync(DB_FILE)) { try { db = { ...db, ...JSON.parse(fs.readFileSync(DB_FILE, 'utf8')) }; } catch (e) { console.error('db read failed', e); } }
let saveTimer = null;
function save() {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    fs.mkdirSync(path.dirname(DB_FILE), { recursive: true });
    const tmp = DB_FILE + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(db));
    fs.renameSync(tmp, DB_FILE);
  }, 200);
}
export function flush() { if (saveTimer) { clearTimeout(saveTimer); saveTimer = null; } fs.mkdirSync(path.dirname(DB_FILE), { recursive: true }); fs.writeFileSync(DB_FILE, JSON.stringify(db)); }

const presence = new Map(); // uuid -> { at, source, server, name }
const challenges = new Map(); // serverId -> expiry

const normUuid = (u) => String(u || '').replace(/-/g, '').toLowerCase();
const validUuid = (u) => /^[0-9a-f]{32}$/.test(u);
function user(uuid, name) {
  let u = db.users[uuid];
  if (!u) { u = db.users[uuid] = { uuid, name: name || uuid.slice(0, 8), coins: 0, owned: [], cape: null, shield: null, hat: null, wings: null, tag: null, emote: null, emoteAt: 0, pet: '', lastClaim: 0, lastWheel: 0, claimSession: null, created: Date.now() }; save(); }
  if (name && u.name !== name) { u.name = name; save(); }
  return u;
}
const isOnline = (uuid) => { const p = presence.get(uuid); return !!p && Date.now() - p.at < ONLINE_MS; };

// ---------------------------------------------------------------- tokens
const b64 = (b) => Buffer.from(b).toString('base64url');
function sign(payload) { const body = b64(JSON.stringify(payload)); return body + '.' + crypto.createHmac('sha256', SECRET).update(body).digest('base64url'); }
function verify(token) {
  const [body, sig] = String(token || '').split('.');
  if (!body || !sig) return null;
  const good = crypto.createHmac('sha256', SECRET).update(body).digest('base64url');
  if (sig.length !== good.length || !crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(good))) return null;
  try { const p = JSON.parse(Buffer.from(body, 'base64url').toString()); return p.exp > Date.now() ? p : null; } catch { return null; }
}

// ---------------------------------------------------------------- http helpers
class HttpError extends Error { constructor(status, msg) { super(msg); this.status = status; } }
const rateBuckets = new Map();
function rateLimit(key, max, windowMs) {
  const now = Date.now(); const b = rateBuckets.get(key) || { n: 0, t: now };
  if (now - b.t > windowMs) { b.n = 0; b.t = now; }
  b.n++; rateBuckets.set(key, b);
  if (b.n > max) throw new HttpError(429, 'Too many requests');
}
async function readJson(req) {
  let size = 0; const chunks = [];
  for await (const c of req) { size += c.length; if (size > 64 * 1024) throw new HttpError(413, 'Body too large'); chunks.push(c); }
  if (!chunks.length) return {};
  try { return JSON.parse(Buffer.concat(chunks).toString()); } catch { throw new HttpError(400, 'Invalid JSON'); }
}
function send(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, { 'Content-Type': 'application/json', 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'Authorization, Content-Type' });
  res.end(body);
}
function auth(req) {
  const h = req.headers.authorization || '';
  const p = verify(h.startsWith('Bearer ') ? h.slice(7) : '');
  if (!p) throw new HttpError(401, 'Not signed in');
  return user(p.uuid, p.name);
}

// ---------------------------------------------------------------- mojang verification
async function mojangHasJoined(name, serverId) {
  const url = `https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${encodeURIComponent(serverId)}`;
  const r = await fetch(url);
  if (r.status !== 200) return null;
  const j = await r.json();
  return { uuid: normUuid(j.id), name: j.name };
}

// ---------------------------------------------------------------- views
function publicProfile(u) {
  return { uuid: u.uuid, name: u.name, cape: u.cape, shield: u.shield, hat: u.hat ?? null, online: isOnline(u.uuid), server: presence.get(u.uuid)?.server || null, source: isOnline(u.uuid) ? presence.get(u.uuid).source : null };
}
const areFriends = (a, b) => (db.friends[a] || []).includes(b);
function addFriend(a, b) { for (const [x, y] of [[a, b], [b, a]]) { const l = (db.friends[x] ||= []); if (!l.includes(y)) l.push(y); } }

// ---------------------------------------------------------------- routes
const routes = [];
const route = (method, p, fn) => routes.push({ method, p, fn });

route('GET', '/health', async () => ({ ok: true, time: Date.now() }));

route('POST', '/auth/challenge', async (req) => {
  rateLimit('chal:' + req.socket.remoteAddress, 30, 60_000);
  const serverId = crypto.randomBytes(16).toString('hex');
  challenges.set(serverId, Date.now() + 60_000);
  return { serverId };
});

route('POST', '/auth/verify', async (req) => {
  rateLimit('ver:' + req.socket.remoteAddress, 20, 60_000);
  const { serverId, name, uuid } = await readJson(req);
  const exp = challenges.get(serverId);
  if (!exp || exp < Date.now()) throw new HttpError(400, 'Challenge expired');
  challenges.delete(serverId);
  let profile;
  if (DEV_AUTH) profile = { uuid: normUuid(uuid), name };
  else profile = await mojangHasJoined(String(name || ''), serverId);
  if (!profile || !validUuid(profile.uuid)) throw new HttpError(401, 'Minecraft verification failed');
  const u = user(profile.uuid, profile.name);
  return { token: sign({ uuid: u.uuid, name: u.name, exp: Date.now() + 24 * 3600_000 }), uuid: u.uuid, name: u.name, coins: u.coins };
});

route('GET', '/me', async (req) => { const u = auth(req); return { ...publicProfile(u), coins: u.coins, owned: ownedList(u), wings: u.wings ?? null, claimIn: Math.max(0, u.lastClaim + CLAIM_COOLDOWN_MS - Date.now()), wheelIn: Math.max(0, u.lastWheel + WHEEL_COOLDOWN_MS - Date.now()) }; });

// presence: heartbeat from the launcher ("app") and the in-game mod ("mod")
route('POST', '/presence', async (req) => {
  const u = auth(req);
  const { source = 'app', server = null } = await readJson(req);
  presence.set(u.uuid, { at: Date.now(), source: source === 'mod' ? 'mod' : 'app', server: server ? String(server).slice(0, 80) : null });
  return { ok: true };
});
route('POST', '/presence/offline', async (req) => { const u = auth(req); presence.delete(u.uuid); return { ok: true }; });

// Which of these players use FireClient? (fire icon next to their name) + their cosmetics
route('POST', '/lookup', async (req) => {
  auth(req);
  const { uuids = [] } = await readJson(req);
  const out = {};
  for (const raw of uuids.slice(0, 200)) {
    const id = normUuid(raw); const u = db.users[id];
    if (u && isOnline(id)) {
      const emoteLive = u.emote && Date.now() - (u.emoteAt || 0) < EMOTE_MAX_MS;
      out[id] = {
        cape: u.cape, shield: u.shield, hat: u.hat ?? null, source: presence.get(id).source,
        wings: u.wings ? u.wings.replace(/^wing_/, '') : null, tag: u.tag ?? null, emote: emoteLive ? u.emote : null, emoteAt: emoteLive ? u.emoteAt : 0,
        pet: u.pet || '' // encoded pet string, e.g. "dog|-1|-1|santa|13904426|100|0" (empty = no pet)
      };
    }
  }
  return { users: out };
});

// nametag look (effect must be owned, colors are free), pet, and emotes (must be owned). Wings go through /cosmetics/equip.
const EMOTE_MAX_MS = 5 * 60_000;
const NAME_EFFECTS = ['', 'RAINBOW', 'RAINBOW_WAVE', 'GRADIENT', 'PULSE', 'NEON', 'SPARKS', 'GLITCH', 'FIRE', 'OCEAN', 'SUNSET', 'TOXIC', 'ICE', 'GOLD', 'CANDY', 'MATRIX', 'STORM', 'BLOOD', 'GALAXY', 'POLICE', 'AURORA'];
const PET_RE = /^[A-Za-z0-9_|.-]{0,80}$/; // the mod sends e.g. "dog|-1|-1|santa|13904426|100|0"
const safeId = (v) => (typeof v === 'string' && /^[A-Za-z0-9_-]{1,40}$/.test(v)) ? v : null;
route('POST', '/fx/set', async (req) => {
  const u = auth(req); rateLimit('fx:' + u.uuid, 60, 60_000);
  const { tag, pet } = await readJson(req); // wings are equipped through /cosmetics/equip (needs ownership)
  if (pet !== undefined) { // only touched when the client sends it, so older mods do not wipe the pet
    const p = typeof pet === 'string' ? pet.trim() : '';
    u.pet = PET_RE.test(p) ? p : ''; // empty = no pet
  }
  if (tag && typeof tag === 'object' && NAME_EFFECTS.includes(String(tag.effect ?? ''))) {
    const eff = String(tag.effect ?? '');
    if (eff && !ownsItem(u, 'namefx_' + eff.toLowerCase())) throw new HttpError(403, 'You do not own this name effect');
    const c = (n, d) => Number.isInteger(n) && n >= 0 && n <= 0xFFFFFF ? n : d;
    u.tag = { effect: String(tag.effect ?? ''), c1: c(tag.c1, 0xFFAA00), c2: c(tag.c2, 0xFF5555) };
  } else u.tag = null;
  save(); return { ok: true };
});
route('POST', '/fx/emote', async (req) => {
  const u = auth(req); rateLimit('emote:' + u.uuid, 120, 60_000);
  const { id } = await readJson(req);
  const e = safeId(id);
  if (e && !ownsItem(u, 'emote_' + e)) throw new HttpError(403, 'You do not own this emote');
  u.emote = e; u.emoteAt = e ? Date.now() : 0; // emoteAt changes on every start, so replaying the same emote restarts it
  return { ok: true };
});

// friends
route('GET', '/friends', async (req) => {
  const u = auth(req);
  const friends = (db.friends[u.uuid] || []).map(id => publicProfile(user(id)));
  const incoming = db.requests.filter(r => r.to === u.uuid).map(r => ({ from: publicProfile(user(r.from)), at: r.at }));
  const outgoing = db.requests.filter(r => r.from === u.uuid).map(r => ({ to: publicProfile(user(r.to)), at: r.at }));
  return { friends, incoming, outgoing };
});
route('POST', '/friends/request', async (req) => {
  const u = auth(req); rateLimit('fr:' + u.uuid, 20, 60_000);
  const { name } = await readJson(req);
  const target = Object.values(db.users).find(x => x.name.toLowerCase() === String(name || '').toLowerCase());
  if (!target) throw new HttpError(404, 'No FireClient user with that name (they must have used FireClient once)');
  if (target.uuid === u.uuid) throw new HttpError(400, "You can't add yourself");
  if (areFriends(u.uuid, target.uuid)) throw new HttpError(400, 'Already friends');
  if (db.requests.some(r => r.from === u.uuid && r.to === target.uuid)) throw new HttpError(400, 'Request already sent');
  const reverse = db.requests.findIndex(r => r.from === target.uuid && r.to === u.uuid);
  if (reverse >= 0) { db.requests.splice(reverse, 1); addFriend(u.uuid, target.uuid); save(); return { status: 'friends' }; }
  db.requests.push({ from: u.uuid, to: target.uuid, at: Date.now() }); save();
  return { status: 'sent' };
});
route('POST', '/friends/accept', async (req) => {
  const u = auth(req); const { uuid } = await readJson(req); const from = normUuid(uuid);
  const i = db.requests.findIndex(r => r.from === from && r.to === u.uuid);
  if (i < 0) throw new HttpError(404, 'No such request');
  db.requests.splice(i, 1); addFriend(u.uuid, from); save(); return { ok: true };
});
route('POST', '/friends/decline', async (req) => {
  const u = auth(req); const { uuid } = await readJson(req); const id = normUuid(uuid);
  db.requests = db.requests.filter(r => !((r.from === id && r.to === u.uuid) || (r.from === u.uuid && r.to === id))); save(); return { ok: true };
});
route('POST', '/friends/remove', async (req) => {
  const u = auth(req); const { uuid } = await readJson(req); const id = normUuid(uuid);
  db.friends[u.uuid] = (db.friends[u.uuid] || []).filter(x => x !== id);
  db.friends[id] = (db.friends[id] || []).filter(x => x !== u.uuid); save(); return { ok: true };
});

// chat: one shared stream, so the launcher and the mod show the same conversations
const CALL_SIGNAL = '\u2063\u2063FCALL1|';
const MEDIA_PREFIX = '\u2063\u2063FMEDIA1|';  // hidden prefix the FireClient phone uses for call signals
const CHAT_COOLDOWN_MS = 1000;              // client waits 1.2 s; the server allows a little jitter
const lastChat = new Map();
const lastEquip = new Map();
route('POST', '/chat/send', async (req) => {
  const u = auth(req); rateLimit('chat:' + u.uuid, 40, 30_000);
  const { to, text } = await readJson(req); const target = normUuid(to);
  const body = String(text || '').trim().slice(0, 500);
  if (!body) throw new HttpError(400, 'Empty message');
  if (!areFriends(u.uuid, target)) throw new HttpError(403, 'You can only message friends');
  if (!body.startsWith(CALL_SIGNAL)) { // phone call signals are not chat: no filter, no cooldown
    const mm = body.startsWith(MEDIA_PREFIX) ? MEDIA_MSG.exec(body) : null;
    if (body.startsWith(MEDIA_PREFIX)) { // a photo / video message must point at a real upload of this sender to this friend
      const meta = mm ? mediaMeta(mm[1]) : null;
      if (!meta || meta.from !== u.uuid || meta.to !== target) throw new HttpError(400, 'Bad media message');
    } else if (blockedWord(body)) throw new HttpError(400, 'Message blocked by the chat filter');
    const now = Date.now();
    if (now - (lastChat.get(u.uuid) || 0) < CHAT_COOLDOWN_MS) throw new HttpError(429, 'Slow down a little');
    lastChat.set(u.uuid, now);
  }
  const m = { id: db.nextMsg++, from: u.uuid, to: target, text: body, at: Date.now() };
  db.messages.push(m); if (db.messages.length > 20000) db.messages.splice(0, db.messages.length - 20000); save();
  return { message: m };
});
route('GET', '/chat/inbox', async (req, url) => {
  const u = auth(req); const after = Number(url.searchParams.get('after') || 0);
  const msgs = db.messages.filter(m => m.id > after && (m.to === u.uuid || m.from === u.uuid)).slice(-200);
  return { messages: msgs, last: db.nextMsg - 1 };
});
route('GET', '/chat/history', async (req, url) => {
  const u = auth(req); const w = normUuid(url.searchParams.get('with'));
  const msgs = db.messages.filter(m => (m.from === u.uuid && m.to === w) || (m.from === w && m.to === u.uuid)).slice(-100);
  return { messages: msgs };
});

// Firecoins: 5 coins per game session when you press the button (30 min between claims)
route('POST', '/session/start', async (req) => {
  const u = auth(req); u.claimSession = crypto.randomBytes(8).toString('hex'); save();
  return { session: u.claimSession };
});
route('POST', '/coins/claim', async (req) => {
  const u = auth(req); const { session } = await readJson(req);
  if (!session || session !== u.claimSession) throw new HttpError(400, 'Start a game session first');
  const wait = u.lastClaim + CLAIM_COOLDOWN_MS - Date.now();
  if (wait > 0) throw new HttpError(429, `Come back in ${Math.ceil(wait / 60000)} min`);
  u.coins += CLAIM_AMOUNT; u.lastClaim = Date.now(); u.claimSession = null; save();
  return { coins: u.coins, gained: CLAIM_AMOUNT };
});

// Weekly Firecoin wheel: same session gate as the daily claim, one spin per WHEEL_COOLDOWN_MS (default 7 days).
route('POST', '/coins/wheel', async (req) => {
  const u = auth(req); const { session } = await readJson(req);
  if (!session || session !== u.claimSession) throw new HttpError(400, 'Start a game session first');
  const wait = u.lastWheel + WHEEL_COOLDOWN_MS - Date.now();
  if (wait > 0) throw new HttpError(429, `Come back in ${Math.ceil(wait / 3600000)}h`);
  const won = rollWheel();
  u.coins += won; u.lastWheel = Date.now(); u.claimSession = null; save();
  return { coins: u.coins, won };
});

// store
route('GET', '/store', async (req) => { const u = auth(req); return { coins: u.coins, items: CATALOG.map(i => ({ ...i, owned: ownsItem(u, i.id) })) }; });
route('POST', '/store/buy', async (req) => {
  const u = auth(req); rateLimit('buy:' + u.uuid, 30, 60_000);
  const { id } = await readJson(req); const item = byId[id];
  if (!item) throw new HttpError(404, 'Unknown item');
  if (ownsItem(u, id)) throw new HttpError(400, 'Already owned');
  if (u.coins < item.price) throw new HttpError(402, 'Not enough Firecoins');
  u.coins -= item.price; u.owned.push(id); save();
  return { coins: u.coins, owned: u.owned };
});
route('POST', '/cosmetics/equip', async (req) => {
  const u = auth(req); const { id, type } = await readJson(req);
  const nowEq = Date.now();
  if (nowEq - (lastEquip.get(u.uuid) || 0) < 1800) throw new HttpError(429, 'Wait a moment before changing cosmetics');
  lastEquip.set(u.uuid, nowEq);
  if (!['cape', 'shield', 'hat', 'wings'].includes(type)) throw new HttpError(400, 'Bad type');
  if (id === null || id === '') { u[type] = null; save(); return { cape: u.cape, shield: u.shield, hat: u.hat ?? null, wings: u.wings ?? null }; }
  const item = byId[id];
  if (!item || item.type !== type) throw new HttpError(400, 'Bad item');
  if (!ownsItem(u, id)) throw new HttpError(403, 'You do not own this item');
  u[type] = id; save(); return { cape: u.cape, shield: u.shield, hat: u.hat ?? null, wings: u.wings ?? null };
});

// ---------------------------------------------------------------- server
const MIME = { '.png': 'image/png' };
// Custom skies: every PNG in a skies folder is offered to the mod automatically (crimson.png -> "Crimson").
// Looked for in public/skies, skies, public/sky and sky (next to server.js).
const SKY_DIRS = ['public/skies', 'skies', 'public/sky', 'sky'].map(d => path.join(__dir, d));
const skyName = (id) => id.replace(/[_-]+/g, ' ').replace(/\b\w/g, c => c.toUpperCase());
function skyFiles() {
  const seen = new Map();
  for (const dir of SKY_DIRS) {
    let files = [];
    try { files = fs.readdirSync(dir); } catch { continue; }
    for (const f of files) if (f.toLowerCase().endsWith('.png') && !seen.has(f.slice(0, -4))) seen.set(f.slice(0, -4), path.join(dir, f));
  }
  return seen;
}
route('GET', '/skies', async () => {
  const files = skyFiles();
  return { items: [...files.keys()].sort().map(id => ({ id, name: skyName(id) })), searched: SKY_DIRS.map(d => path.relative(__dir, d)) };
});

// ---------------------------------------------------------------- media (phone camera: photos and videos up to 15 s)
// Upload body = [4 bytes thumbnail length][thumbnail JPEG][photo JPEG or Motion-JPEG AVI]. Only the sender and the receiver can fetch it.
const MEDIA_DIR = path.join(__dir, 'data', 'media');
const MEDIA_MAX_FILE = 6 * 1024 * 1024;
const MEDIA_MAX_THUMB = 60 * 1024;
const MEDIA_TTL_MS = 7 * 24 * 3600_000;
const MEDIA_MSG = /^\u2063\u2063FMEDIA1\|([a-f0-9]{24})\|(photo|video)\|(\d{1,9})\|(\d{1,6})$/;
const isJpeg = (b) => b.length > 4 && b[0] === 0xFF && b[1] === 0xD8;
const isAvi = (b) => b.length > 12 && b.toString('latin1', 0, 4) === 'RIFF' && b.toString('latin1', 8, 12) === 'AVI ';
fs.mkdirSync(MEDIA_DIR, { recursive: true });
function mediaMeta(id) {
  if (!/^[a-f0-9]{24}$/.test(id)) return null;
  try { return JSON.parse(fs.readFileSync(path.join(MEDIA_DIR, id + '.json'), 'utf8')); } catch { return null; }
}
function mediaCleanup() {
  const now = Date.now();
  let files = [];
  try { files = fs.readdirSync(MEDIA_DIR); } catch { return; }
  for (const f of files) {
    if (!f.endsWith('.json')) continue;
    const id = f.slice(0, -5);
    const meta = mediaMeta(id);
    if (!meta || now - meta.at > MEDIA_TTL_MS) for (const ext of ['.json', '.t', '.f']) fs.rm(path.join(MEDIA_DIR, id + ext), { force: true }, () => {});
  }
}
mediaCleanup();
setInterval(mediaCleanup, 3600_000).unref();
async function readBuffer(req, max) {
  let size = 0; const chunks = [];
  for await (const c of req) { size += c.length; if (size > max) throw new HttpError(413, 'File too large'); chunks.push(c); }
  return Buffer.concat(chunks);
}
async function mediaUpload(req, res, url) {
  const u = auth(req); rateLimit('media:' + u.uuid, 12, 10 * 60_000);
  const to = normUuid(url.searchParams.get('to'));
  const kind = url.searchParams.get('kind');
  const dur = Math.max(0, Math.min(15_000, Number(url.searchParams.get('dur') || 0) | 0));
  if (kind !== 'photo' && kind !== 'video') throw new HttpError(400, 'Bad kind');
  if (!areFriends(u.uuid, to)) throw new HttpError(403, 'You can only send to friends');
  const body = await readBuffer(req, MEDIA_MAX_FILE + MEDIA_MAX_THUMB + 4);
  if (body.length < 8) throw new HttpError(400, 'Empty upload');
  const tLen = body.readUInt32BE(0);
  if (tLen < 8 || tLen > MEDIA_MAX_THUMB || 4 + tLen >= body.length) throw new HttpError(400, 'Bad thumbnail');
  const thumb = body.subarray(4, 4 + tLen);
  const file = body.subarray(4 + tLen);
  if (!isJpeg(thumb)) throw new HttpError(400, 'Thumbnail must be a JPEG');
  if (file.length > MEDIA_MAX_FILE) throw new HttpError(413, 'File too large');
  if (kind === 'photo' ? !isJpeg(file) : !isAvi(file)) throw new HttpError(400, 'Unsupported file');
  const id = crypto.randomBytes(12).toString('hex');
  fs.writeFileSync(path.join(MEDIA_DIR, id + '.t'), thumb);
  fs.writeFileSync(path.join(MEDIA_DIR, id + '.f'), file);
  fs.writeFileSync(path.join(MEDIA_DIR, id + '.json'), JSON.stringify({ id, from: u.uuid, to, kind, size: file.length, dur, at: Date.now() }));
  send(res, 200, { id, size: file.length });
}
function mediaDownload(req, res, url) {
  const u = auth(req);
  const id = path.basename(url.pathname);
  const meta = mediaMeta(id);
  if (!meta || (meta.from !== u.uuid && meta.to !== u.uuid)) throw new HttpError(404, 'Not found');
  const f = path.join(MEDIA_DIR, id + (url.searchParams.get('part') === 'thumb' ? '.t' : '.f'));
  if (!fs.existsSync(f)) throw new HttpError(404, 'Not found');
  res.writeHead(200, { 'Content-Type': 'application/octet-stream', 'Cache-Control': 'private, max-age=3600', 'Access-Control-Allow-Origin': '*' });
  fs.createReadStream(f).pipe(res);
}

export const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://x');
  try {
    if (clientRoutes(req, res)) return; // FireClient mod + launcher updates (/client/...)
    if (req.method === 'POST' && url.pathname === '/media/upload') return await mediaUpload(req, res, url);
    if (req.method === 'GET' && url.pathname.startsWith('/media/')) return mediaDownload(req, res, url);
    if (req.method === 'OPTIONS') { res.writeHead(204, { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'Authorization, Content-Type', 'Access-Control-Allow-Methods': 'GET,POST' }); return res.end(); }
    if (req.method === 'GET' && url.pathname.startsWith('/cosmetics/') && url.pathname.endsWith('.png')) {
      const id = path.basename(url.pathname, '.png');
      if (!byId[id]) throw new HttpError(404, 'Not found');
      const f = path.join(__dir, 'public', 'cosmetics', id + '.png');
      if (!fs.existsSync(f)) throw new HttpError(404, 'Not found');
      res.writeHead(200, { 'Content-Type': MIME['.png'], 'Cache-Control': 'public, max-age=86400', 'Access-Control-Allow-Origin': '*' });
      return fs.createReadStream(f).pipe(res);
    }
    if (req.method === 'GET' && url.pathname.startsWith('/skies/') && url.pathname.endsWith('.png')) {
      const id = path.basename(url.pathname, '.png');
      if (!/^[A-Za-z0-9_-]+$/.test(id)) throw new HttpError(404, 'Not found');
      const f = skyFiles().get(id);
      if (!f) throw new HttpError(404, 'Not found');
      res.writeHead(200, { 'Content-Type': MIME['.png'], 'Cache-Control': 'public, max-age=3600', 'Access-Control-Allow-Origin': '*' });
      return fs.createReadStream(f).pipe(res);
    }
    const r = routes.find(x => x.method === req.method && x.p === url.pathname);
    if (!r) throw new HttpError(404, 'Not found');
    send(res, 200, await r.fn(req, url));
  } catch (e) {
    const status = e instanceof HttpError ? e.status : 500;
    if (status === 500) console.error(e);
    send(res, status, { error: status === 500 ? 'Server error' : e.message });
  }
});
attachVoice(server); // phone call voice relay: wss://.../voice?room=<call id> (see voice.js)
if (process.argv[1] === fileURLToPath(import.meta.url)) {
  server.listen(PORT, () => console.log(`FireNet on :${PORT}${DEV_AUTH ? ' (DEV_AUTH, Mojang check OFF)' : ''}`));
  process.on('SIGINT', () => { flush(); process.exit(0); });
}
