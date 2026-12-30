# 1kHesi Auction Mod

Client-side Fabric mod for DonutSMP: auction browser, price history and watchlist.
Target: Minecraft Java 1.21.11, Fabric (works with Lunar Client's Fabric add-on), Java 21.

**Status:** the core logic is tested. The in-game code has not been compiled or run yet,
so expect the first build to possibly report errors.

## Build the jar

No install needed (GitHub):
1. Make a new GitHub repository and upload the contents of this folder, including `.github`.
   If the web uploader skips `.github`, use "Add file > Create new file", name it
   `.github/workflows/build.yml` and paste the file's text.
2. Open the Actions tab, wait for "build", and download the `onekhesi-auction-mod` artifact.
3. Unzip it. Use the jar without `-sources` in the name.

Or on your PC with JDK 21 and Gradle 9.2: run `gradle build`, then look in `build/libs/`.

## Install in Lunar Client

1. In the launcher pick version 1.21.11 with the Fabric add-on.
2. Open that profile's mods folder and drop the jar in. Lunar bundles Fabric API;
   on a plain Fabric install, add Fabric API yourself.

## Use

| Action | How |
| --- | --- |
| Open the browser | `K`, `/khah`, or the button on the `/ah` screen |
| Collect listings | Browse `/ah` normally. Each page you view is read |
| Search the server | Type `/ah <search>` yourself |
| Buy | In DonutSMP's own screen, by hand |
| Fix wrong parsing | Hover a listing in `/ah`, press `J` |

Row buttons: `H` show as hologram on your HUD (press again to remove), `★` watch, `~` price graph, `x` hide.

## First run check

The exact wording of DonutSMP's tooltips and chat messages was not confirmed, so the default
patterns are guesses. If `/ah` items do not show up in the browser:
1. Hover one and press `J`.
2. Open `config/onekhesi/tooltip-dump.txt`.
3. Edit `patterns` (or `screenTitleMatch`) in `config/onekhesi/config.json`, with the game closed.
   Or send the dump file to whoever maintains the mod.

## Limits

- Only listings shown on your screen are known. There is no full-market view.
- Price stats mostly use asking prices, not completed sales.
- Identical listings from one seller at one price count once.
- Time left is counted down from when the listing was last seen. It may already be sold.
- "Recently listed" is really "newest seen": the game does not show when something was listed.
- Fonts are Minecraft's built-in three. Price range presets are edited in `config.json`.

## Server rules

DonutSMP bans macros, including ones that manage auctions or markets, and mods that give an
unfair advantage. It publishes no allowed-mods list and staff do not pre-approve mods.
You use this at your own risk; read https://rules.donutsmp.net first.

This mod never clicks, buys, lists, refreshes, pages or sends any command. It has no alerts,
deal labels or slot highlights. That lowers the risk but does not guarantee staff will allow it.
The rules also forbid selling mods for in-game money.
