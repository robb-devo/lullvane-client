# Changelog

## Unreleased: Minecraft 26.4.1

- The mod runs on Minecraft 26.4.1 and needs Fabric Loader 0.20.1, Fabric API for 26.4.1 and Java 25, which the launcher brings along.
  It does the same as before, and the messages between mod and server stay as they are, byte for byte.
- The resource packs it loads ahead have new file names on the server.
- The pack brings the 26.4.1 versions of its mods and Complementary Reimagined r5.10.1. CIT Resewn, Legendary Tooltips, Iceberg and
  Prism have none yet and are left out. Mod Menu now needs Text Placeholder API, so that one is new.

## 2.0.6

- Snow on Lullvane gives way: powder sprays up where players, monsters and mounts run, land and strike, feet and paws leave prints
  with a rim of pushed snow, hard landings leave craters, and the server's own tracks and furrows lose their steps. All of it fills up
  slowly. It is only drawn, on this computer; the server's snow stays as it is. It has a switch.

## 2.0.5

- Caves, mines and large halls have an echo, the longer the larger they are. It fades when you step outside, and music and menus
  stay as they are. It works on every server and in single player, and it has a switch. Where another mod brings an echo of its own,
  such as Sound Physics Remastered, ours stays off.
- When you stand still for a while and nothing is going on, the camera draws back and goes slowly round you, until you press a key or
  move the mouse. The server says when; without the mod it moves the camera itself, less finely. It has a switch.
- Riders and worn armour parts cost less to draw, because their items are no longer copied in every frame.
- The messages between mod and server are written down in [PROTOCOL.md](docs/PROTOCOL.md).

## 2.0.4

- Shoulder plates, wings and spikes of Lullvane's armour sit exactly on the body, and lean and roll with it in the
  saddle. Without the mod they stay upright on a mount that leans.
- The bookmarks beside the journal can be clicked on every page. The server now names such areas for any of its menus, so a
  new button there needs no new version of the mod.
- The camera trembles for a moment when something heavy comes down near you. It never turns your aim, and it has a switch.
- The mouse is calmer while you look through the sights of a weapon, as it is with a spyglass. It has a switch.
- While the title screen is open, the mod loads Lullvane's current resource pack in the background, so that joining is
  faster. It has a switch.
- The mod tells a Lullvane server its version, so that the server can say when there is a newer one. It has a switch.
- Messages from a newer server that this version does not know are ignored.

## 2.0.3

- Riders stay in the saddle when a mount leans, climbs or rolls over. Minecraft draws every passenger upright.
- In first person the view goes round with a roll. It has a switch under *Menu & language*.

## 2.0.2

- Your sprint key works on Lullvane's mounts, whichever key it is. Minecraft tells a server about it on foot, but not
  while you ride. It has a switch under *Menu & language*.

## 2.0.1

- The photos also appear when you join through `lullvane.com` instead of `play.lullvane.com`, and the Join button uses
  that entry of your server list too.
- The mod installs on Minecraft 1.21.1 only, the version it is made for. 2.0.0 also let itself be installed on later
  1.21 versions.

## 2.0.0

The first public version. Earlier ones only came with our own modpack; this one is a rewrite.

- On the way to Lullvane you see a photo of a place in the world, a new one on every trip. It stays while the server's
  resource pack loads, and the bar shows how far that is.
- New photographs of the hub behind the menus.
- The start-up screen glides into the title screen.
- Other servers keep Minecraft's own connection screens.
- The keys for the server's hints have a switch.
- Armour that shines in the dark keeps shining when a shader pack is on.
- Pictures are read in the background, so the menus don't stutter.
- `./gradlew runGametest` walks through every screen of the mod in the real game.
