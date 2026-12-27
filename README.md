# Lullvane Client

**This mod is purely optional.** [Lullvane](https://lullvane.com) is a Minecraft MMO network for Java Edition 1.21.1, and all of
it can be played with plain Minecraft: join `play.lullvane.com` and you miss no place, no item and no fight. The mod only
adds comfort and polish that a server cannot give a plain client. It is open source under the [MIT licence](LICENSE), down
to the last line, so anyone can read it, check it and build it.

**Get the pack:** download [Lullvane-Pack.mrpack](https://github.com/robb-devo/lullvane-client/releases/latest/download/Lullvane-Pack.mrpack)
and open it with the [Modrinth App](https://modrinth.com/app). That is all: the mod is already inside.

**Update:** put [lullvane-client-2.0.5.jar](https://github.com/robb-devo/lullvane-client/releases/download/v2.0.5/lullvane-client-2.0.5.jar)
into the `mods` folder of your profile and delete the older one there. Your settings stay as they are.

## In short

| It does | It does not |
|---|---|
| Show our menus, loading screens and settings | Unlock anything, or make you stronger or faster than others |
| Make the journal, mounts, armour and aiming feel smoother | Send your account, your chat, your files or your list of mods |
| Send [four small things](#what-it-sends), each with a switch | Contain analytics, ads or trackers |
| Load the server's resource pack a little earlier, with a switch | Download code or update itself |

![Title screen](docs/title.jpg)

## What it does

- The title screen shows the hub all around you, a button that joins Lullvane and how many players are online.
- On the way to Lullvane you see a photo of a place in the world, its name and a tip. Connections to other servers look
  as they always do.
- One window has the settings most people look for: four graphics profiles from "Max FPS" to "Cinematic", video options,
  language and menu.
- On the server, hints name the keys you really use, and the bookmarks beside the journal can be clicked on every page.
- Your sprint key also works on Lullvane's mounts. Minecraft itself keeps it from the server while you ride.
- Riders lean and roll with the mount they sit on, where Minecraft would draw them upright.
- Shoulder plates, wings and spikes of armour turn and lean exactly with the body that wears them.
- The camera trembles for a moment when something heavy comes down near you.
- Caves, mines and large halls have an echo, the longer the larger they are.
- Snow sprays up under running feet and keeps soft footprints, furrows and craters for a while.
- When you stand still for a while, the camera goes slowly round you until you move.
- The mouse is calmer while you look through the sights of a weapon.
- The server's current resource pack loads while you are still in the title screen, so joining is faster.
- Armour that shines in the dark keeps shining when a shader pack is on.

The mod speaks English and German. Title screen, panorama, loading screens and tips can be switched off one by one, and
Minecraft's own come back. The echo, the snow, the camera shake, the
camera round you while you stand idle, the calmer mouse and the early loading have their switches too.

| ![Loading screen](docs/loading.jpg) | ![Settings](docs/settings.jpg) |
|---|---|

## Install

You need [Fabric Loader](https://fabricmc.net/use/) 0.16.10 or newer and
[Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 1.21.1. Put the jar into your `mods` folder, or take the pack
from the top of this page, which brings everything.

[Mod Menu](https://modrinth.com/mod/modmenu) and [Iris](https://modrinth.com/mod/iris) are optional. With them, the
title screen links to your list of mods and the settings to the shader menu. The mod never changes your shaders.

## What it sends

Four things, and each has a switch under *Lullvane Settings > Menu & language*:

| What | When | To whom | Switch |
|---|---|---|---|
| A status request, the same one Minecraft's server list makes. The answer holds the player count. | Every 30 seconds while the title screen is open | `play.lullvane.com` | Player count |
| The keys you have bound to 27 of Minecraft's own controls, such as Sneak and Left Shift | After joining and when you change one | Servers that listen on the channel `lullvane:keys` | Your keys in hints |
| Whether you hold the sprint key | Once after joining, then when it changes while you ride | Servers that listen on the channel `lullvane:sprint` | Sprint key on mounts |
| The version of this mod | Once after joining | Servers that listen on the channel `lullvane:hello` | Version of this mod |

Fabric itself tells every server which channels your mods listen on, so a server can see that this mod is there even with all
four switched off.

When you click a bookmark or another button that the server has put beside one of its menus, it hears of that click, as it does
of every click in a menu.

The server needs the keys to write "Sneak [C]" instead of "Sneak [Shift]". It holds them in memory while you are online
and forgets them when you leave. It uses the version only to tell you about a newer one. The code is in
[`KeyBindingReporter`](src/main/java/com/lullvane/client/network/KeyBindingReporter.java),
[`SprintReporter`](src/main/java/com/lullvane/client/network/SprintReporter.java),
[`ModVersionReporter`](src/main/java/com/lullvane/client/network/ModVersionReporter.java) and
[`ServerStatusMonitor`](src/main/java/com/lullvane/client/server/ServerStatusMonitor.java). There are no analytics. Every
message is described byte for byte in [PROTOCOL.md](docs/PROTOCOL.md).

## What it downloads

Only the resource packs that `play.lullvane.com` sends to every player who joins. While the title screen is open, the mod
asks once in a while whether they have changed, and puts new ones into Minecraft's own cache
([`PackPreloader`](src/main/java/com/lullvane/client/server/PackPreloader.java)). The switch is *Load the resource pack ahead*.
Without it they come when you join, as with any server. The packs come over plain HTTP, from the address
the server gives to every player, and Minecraft checks them against the server's hash before it uses them. The mod never downloads code and never updates itself.

## Check it yourself

GitHub builds the files of a [release](https://github.com/robb-devo/lullvane-client/releases) from its source, in the open ([release.yml](.github/workflows/release.yml)). Nobody uploads
them by hand. Each release lists the SHA-256 of its files, and GitHub signs where they came from:

```
gh attestation verify lullvane-client-2.0.5.jar --repo robb-devo/lullvane-client
```

If you build the tag [`v2.0.5`](https://github.com/robb-devo/lullvane-client/tree/v2.0.5) as below, you should get the very same jar, byte for byte. The pack is
in [`pack`](pack): this mod, a few settings and a list of other people's mods, which your launcher loads from Modrinth.

## Build

```
./gradlew build
```

The jar lands in `build/libs`. Gradle itself has to run on Java 25, because Fabric Loom asks for it. The mod is built
with Java 21, which Gradle fetches if it is missing.

`./gradlew runGametest` starts the real game as a new player, clicks through every screen, checks what the mod sends and
saves pictures in `build/gametest/screenshots`. It ends by itself after a few minutes.

| Package | |
|---|---|
| `gui` | Drawing in real pixels, so the menus look the same at every GUI scale |
| `gui.screen`, `gui.widget` | Title screen, welcome screen, settings and what they are made of |
| `gui.loading` | Start-up, joining and the tips |
| `network` | The messages between mod and server, written down in [PROTOCOL.md](docs/PROTOCOL.md) |
| `menu` | Clickable places the server names beside its menus |
| `snow` | Powder in the air and tracks in the snow the server lays |
| `sound` | The echo of caves and halls |
| `server` | Address, joining, status request, loading the resource pack ahead |
| `graphics` | Graphics profiles, and which one suits the graphics card |
| `render` | Riders, worn armour parts, camera shake, the idle camera, aiming and the shine of armour under a shader pack |
| `mixin` | The places where Fabric API has no event for what we need |

Bugs and ideas are welcome in the [issues](https://github.com/robb-devo/lullvane-client/issues) or on
[Discord](https://discord.gg/7BWHJaZChb). [CONTRIBUTING.md](CONTRIBUTING.md) says what a change has to respect.

## How it was made

Code and texts were written with an AI assistant (Claude) under our direction. So was the script that draws the pixel
lettering of wordmark and icon. Every push is tested by the unit tests and by a walk through all screens in the real game.
The photos and the panorama are not generated: they are screenshots of our world, taken in the game with
[Complementary Reimagined](https://modrinth.com/shader/complementary-reimagined) by EminGT.

## Licence

[MIT](LICENSE). It does not cover the name Lullvane and the logo, so please give your own version its own.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
