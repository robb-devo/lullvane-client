# Contributing

Bugs and ideas are welcome in the [issues](https://github.com/robb-devo/lullvane-client/issues). For anything larger than a fix, please ask
there first.

What a change has to respect:

- **The mod stays optional.** Whatever it adds is comfort or looks, never something a player without it misses in the game, and never an
  advantage over others.
- **What it sends has a switch**, a line in the README, and a line in [PROTOCOL.md](docs/PROTOCOL.md).
- **Published messages do not change.** Older versions of the mod keep working with the server.
- **Shaders and other mods are left alone.**
- Texts exist in English and German.

`./gradlew build` compiles with all warnings as errors and runs the unit tests. `./gradlew runGametest` walks through every screen in the real
game. GitHub runs both for every push and pull request.
