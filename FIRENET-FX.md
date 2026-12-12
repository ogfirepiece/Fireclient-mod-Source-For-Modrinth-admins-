# FireNet: wings, emotes and nametag looks (new endpoints)

The mod calls these. Older FireNet servers just answer 404: the mod then shows wings, emotes and name effects only to you.
All requests are authenticated like the others (`Authorization: Bearer <token>`), bodies are JSON.

## POST /fx/set
Sent after sign-in and every time you change wings or name look in the menu (G).

    { "wings": "demo" | null, "tag": { "effect": "RAINBOW", "c1": 16755200, "c2": 16733525 } }

- (`wings` is ignored now: wings are equipped with `POST /cosmetics/equip` with type `"wings"`, which checks ownership.)
- `effect` is "" (none) or one of RAINBOW, RAINBOW_WAVE, GRADIENT, PULSE, NEON, SPARKS, GLITCH, FIRE.
- `c1`, `c2` are 0xRRGGBB integers. Store per user, return 200 `{}`.
- Validate `wings` against the wing ids you host (the mod ships "demo"); unknown ids can simply be stored, clients ignore ids they have no files for.

## POST /fx/emote
Sent when an emote starts or stops.

    { "id": "wave" }      start (store id and emoteAt = server time in ms)
    { "id": null }        stop (clear)

Return 200 `{}`. Suggested: clear an emote on the server after 5 minutes without a new one or when the user goes offline.

## POST /lookup (existing) - add four fields to each user object

    "wings": "demo" | null,
    "emote": "wave" | null,
    "emoteAt": 1763460000000,
    "tag": { "effect": "RAINBOW", "c1": 16755200, "c2": 16733525 } | null

`emoteAt` must change every time the user starts an emote (even the same one again): the mod starts the animation
whenever it sees a new (emote, emoteAt) pair. The mod calls /lookup about every 1.5 s while you are in a world.

## Shop (added in v1.5.35)
`server.js` adds six wings (`wing_<id>`, type `wings`) and 14 emotes (`emote_<id>`, type `emote`) to the catalog. Price 0 = free for everyone.
`/fx/emote` rejects emotes the user does not own (403). `/lookup` returns wings without the `wing_` prefix.

## Pets (v1.5.48)
`POST /fx/set` now also carries `"pet": "dog|-1|-1|santa|13904426|100|0"` (empty string = no pet; max 80 chars).
Store it per user and return it as `"pet"` in each `/lookup` user object. Without this other players just don't see your pet; you always see your own.
