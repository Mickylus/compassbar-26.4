# Compass Bar

A client-side Fabric mod for Minecraft 26.4 that adds a compass bar to the top of the screen, together with waypoints you can create, edit and share.

![Compass Bar overview](docs/modrinth/compass-bar-overview.png)

## Features

- **Compass bar**: a thin bar at the top of the screen that scrolls as you turn. It shows N / E / S / W (north in red), a tick every 15°, and it fades out towards the edges.
- **World spawn**: a house icon points to the world spawn while you are in its dimension. You can hide it from the bar, and show it again from the waypoint list.
- **Waypoints**: each waypoint has a name, X / Y / Z coordinates, one of 12 icons (diamond, star, skull, flag, bed, pickaxe, tree, portal, chest, sword, mountain, heart) and a colour from the 32-colour DB32 palette. White keeps the icon's original grey look.
- **Focus label**: when you look straight at a marker, its name and distance appear under the bar.
- **Off-screen arrows**: markers behind you appear as small arrows at the ends of the bar, showing which way to turn.
- **Waypoint manager**: press **B** to see the spawn and every waypoint in your current dimension, sorted by distance. From there you can:
  - add a new waypoint (it starts at your position, and you can edit the coordinates)
  - edit a waypoint
  - delete a waypoint (click twice to confirm)
  - share it in chat as `Name: x | y | z`
- **Boss bars** are moved down a little so they don't cover the compass.
- **Languages**: English and Italian.

## Controls

| Key | Action |
|-----|--------|
| `B` | Open the waypoint manager |

You can rebind it in **Options → Controls → Key Binds → Compass Bar**.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.4.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 26.4.
3. Put the Compass Bar jar and Fabric API in your `mods` folder.

The mod only runs on the client: it works in singleplayer and on any server, including vanilla servers, and the server doesn't need it.

## Where waypoints are saved

Waypoints are stored on your computer, one file per world or server:

```
.minecraft/config/compassbar/waypoints/sp_<world folder>.json   (singleplayer)
.minecraft/config/compassbar/waypoints/mp_<server address>.json (multiplayer)
```

Each waypoint belongs to the dimension it was created in, so Nether waypoints only show up in the Nether.

## Building from source

Requirements: JDK 25.

```sh
./gradlew build        # builds the mod jar into build/libs/
./gradlew test         # runs the unit tests
./gradlew runClient    # starts a development client with the mod
```

## Customising the textures

All sprites are small PNGs in `src/main/resources/assets/compassbar/textures/gui/sprites/`:

- `hud/`: compass bar background, spawn icon, centre marker, edge arrows
- `hud/icons/`: the 12 waypoint icons (9×9)
- `widget/`: buttons, panel and button icons for the waypoint manager

Waypoint icons are drawn in white and greys so the game can tint them. If you redraw them, keep that palette so colours still apply correctly. The bar background, buttons and panel are nine-slice sprites; their `.mcmeta` files set the borders.

## License

[MIT](LICENSE) © 2026 Mickylus
