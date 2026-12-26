# Between mod and server

Everything the mod and a server say to each other beyond Minecraft's own protocol. It is all optional in both directions: a
server that knows none of this gets nothing, and a player without the mod misses no part of the game.

## Rules

- Messages are Fabric custom payloads in the play phase. Each side sends only on channels the other side listens on.
- Every message begins with a version byte, which is `1` everywhere. The mod ignores a message with a version it does not know, and
  skips what a newer server adds at the end of `areas` and `effect`.
- A server asks for the channel, never for the version number of the mod.
- Published messages do not change. [`PayloadTest`](../src/test/java/com/lullvane/client/network/PayloadTest.java) holds each one to its
  bytes. Something new gets a new channel.

Types are Minecraft's: numbers are big endian, `varint` as in its protocol, `string` a varint length in bytes and then UTF-8. A
`rectangle` is four shorts: x, y, width, height, in GUI units from the top left corner of the menu.

## From the mod to the server

| Channel | After the version byte | When | Since |
|---|---|---|---|
| `lullvane:keys` | varint count (at most 64), then for each key: string binding (64), string key (64), string label (48) | After joining and when a binding changes | 2.0.0 |
| `lullvane:sprint` | boolean pressed | Once after joining, then when the sprint key changes on a mount | 2.0.2 |
| `lullvane:hello` | string version of the mod (32) | Once after joining | 2.0.4 |
| `lullvane:area_click` | varint container id, varint area id, byte mouse button (0 left, 1 right), boolean Shift | On a click on an area the server has named | 2.0.4 |
| `lullvane:idle` | boolean, always false: the camera is back in the player's eyes | When the player or the game ended what `lullvane:idle` began | unreleased |

The first three have a switch in the mod's settings. A server must treat all five like any other word of a client: as a claim.

## From the server to the mod

| Channel | After the version byte | Since |
|---|---|---|
| `lullvane:hotspots` | byte count, then for each hotspot: short slot, rectangle that takes the mouse, rectangle that lights up, two spare shorts | 2.0.0 |
| `lullvane:areas` | varint container id, varint count (at most 256), then for each area: varint length in bytes, and in it varint id, rectangle that takes the mouse, rectangle that lights up, int fill and int edge (ARGB, 0 for none), string tooltip (a text component as JSON, or empty) | 2.0.4 |
| `lullvane:effect` | string name, float strength from 0 to 1, varint ticks. The only name so far is `shake` | 2.0.4 |
| `lullvane:idle` | boolean: the camera may go round the player, who stands still, or has to come back at once | unreleased |

A **hotspot** stands for a slot: a left click on it is a click on that slot. It belongs to the menu that is open when it arrives, or to
the next one within a second. An **area** names its menu, and the server decides what a click does.

## Tags on items

A server plugin marks an item in its persistent data (`PublicBukkitValues` in the item's custom data), and the mod draws accordingly.

| Tag | On | What the mod does |
|---|---|---|
| `lullvane:saddle` | The item of an item display that rides a mount | Draws the riders of that mount turned and leaned like the display |
| `lullvane:worn` | The head item of a marker armour stand that rides a player | Draws the item exactly on the body of that player |
| `lullvane:zoom` (float) | The item in the main hand | Slows the mouse by that factor, as for a spyglass. The shot is the same |
