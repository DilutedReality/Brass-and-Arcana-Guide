<p align="center"><img src="docs/logo.png" width="160" alt=""></p>

# Brass & Arcana: Guide

**The in-game guide of the Brass & Arcana modpack: press ' for a searchable guide to the pack's mods.**

Brass & Arcana has over 200 mods. This guide puts what a player needs to know in one place: how to build an airship, which Cataclysm metals work as Tinkers materials, what the pack changed and which key does what. Open it anywhere, type a word, and the matching pages show up.

## What it does
- **Over 40 pages in 9 sections:** Getting Started, Create & Machines, Airships & Sailing, Tinkers' Construct, Magic, Bosses & Combat, Food & Farming, World & Exploration, and Storage & Everyday Tools.
- **Search:** type in the box at the top left. Enter opens the top result.
- **Only pages for mods you have:** a page about a mod the game doesn't have is left out, together with its search words and links. Without Trickster, for example, its two pages don't show.
- **Open it anywhere:** press ' (apostrophe), or use the Guide button in the pause menu. The key can be changed in Controls.
- **See also:** each page links to related pages. The Trickster page also links to that mod's GitHub and Discord; a web link opens only after the game asks you.
- **One key layout for the pack:** it gives many of the pack's mods new default keys, so they don't fight over the same key. Only keys you never changed are moved, and only once (again if `options.txt` was deleted or replaced); a key you change later stays yours. A few rarely used keys are left without a key, among them Minecraft's Save and Load Hotbar Activator (C and X, creative mode) and Iris' Reload Shaders. Set them again in Controls if you use them; while the Guide is installed, Reset in Controls brings back this layout.
- **Siege machines keep their keys:** while you ride a Medieval Siege Machines machine, F and I go to the machine only. Before, firing or opening it also swapped your hands or used Tinkers' leggings.

## For other modpacks
The pages are read from `assets/gg_guide/guide/guide.json`, so a resource pack can replace them with your own pack's guide. The file has two lists:
- `categories`: `id`, `name` and `color` (hex, for example `"FFC857"`).
- `entries`: `id`, `category`, `title`, `keywords` (extra search words), `text` (the page's lines) and `see` (ids of related pages). An entry can also have `mods` (mod ids): the page then only shows when all of them are installed.

In `text`, a line starting with `# ` is a heading, `- ` is a bullet, and `> Label | https://...` is a web link. An empty line is a gap. Put `?modid ` in front of a line to show it only when that mod is installed, or `?!modid ` to show it only when it isn't.

The key layout is made for the Brass & Arcana modpacks. In another pack it gives new default keys to the mods on its list that are installed, for example Quark, Mekanism, PneumaticCraft and TACZ. Keys you changed stay yours. It also leaves Minecraft's Save and Load Hotbar Activator keys and Iris' Reload Shaders key without a key.

## Requirements
- Minecraft 1.21.1 with NeoForge 21.1.
- Players' games only: it is not needed on the server.
- No other mod is required.

## Tested with
NeoForge 21.1.265 and 21.1.268, with no other mods and with the whole Brass & Arcana pack.

## Credits
Made for the Brass & Arcana modpack. MIT licence.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## Pictures
The guide opens on its welcome page: sections and topics on the left, the page on the right.

![](docs/screenshots/1-welcome.jpg)

Searching for "ignitium" finds every page that mentions it.

![](docs/screenshots/2-search.jpg)

A page with steps: building your first airship.

![](docs/screenshots/3-airships.jpg)

## Bug reports
Please report problems in the [issues](https://github.com/DilutedReality/Brass-and-Arcana-Guide/issues): say what you did, and add your `latest.log`. A mistake on a page counts too: name the page.

## The source
The mod's code is in `src/main/java/gg/guide`:
- `GgGuide`: the mod's entry point. It only loads in players' games.
- `GuideClient`: the Open Guide key and the Guide button in the pause menu.
- `GuideData`: reads `assets/gg_guide/guide/guide.json` through the game's resources, so a resource pack can replace it, and searches it.
- `GuideScreen`: the screen, with the search box and topic list on the left and the page on the right.
- `KeybindDefaults`: the pack's key layout. It sets new default keys for the listed mods and moves each key once, and again when `options.txt` was deleted or replaced, only if the player never changed it. Moved keys are remembered in `config/gg_compat_fixes-keybinds.txt`.
- `SiegeMountKeys`: while riding a Medieval Siege Machines machine, F and I go to the machine only.

The pages are in `src/main/resources/assets/gg_guide/guide/guide.json`.

## Building
The repository uses NeoForge's ModDevGradle (based on the official 1.21.1 MDK). You need Java 21.

1. Run `gradlew.bat build` on Windows (`./gradlew build` on Linux or macOS). The first build downloads Gradle, NeoForge 21.1.265 and Minecraft 1.21.1.
2. The jar is written to `build/libs/gg-guide-1.21.1-<version>.jar`.

The Guide compiles against Minecraft 1.21.1 with Mojang's names and NeoForge only, which Gradle gets by itself. It needs no other mod to compile, so there is nothing to put in a `libs/` folder. The jar's manifest has `Implementation-Title: gg_guide` and the version. When you change the version, change it in both `gradle.properties` (`mod_version`) and `neoforge.mods.toml`.
