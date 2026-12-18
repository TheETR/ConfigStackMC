# ConfigStackMC

<p align="center">
  <a href="https://github.com/TheETR/ConfigStackMC/releases/latest">
    <img src="https://img.shields.io/github/v/release/TheETR/ConfigStackMC?style=for-the-badge&logo=github&label=Latest%20Release" alt="Latest GitHub release">
  </a>
  <a href="https://github.com/TheETR/ConfigStackMC/releases">
    <img src="https://img.shields.io/github/downloads/TheETR/ConfigStackMC/total?style=for-the-badge&logo=github&label=Downloads" alt="GitHub release downloads">
  </a>
  <a href="#-compatibility">
    <img src=".github/compatibility-badge.svg" alt="Minecraft versions">
  </a>
  <a href="https://github.com/TheETR/ConfigStackMC/actions/workflows/release.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/TheETR/ConfigStackMC/release.yml?branch=main&style=for-the-badge&logo=githubactions&label=Release%20Build" alt="Release workflow status">
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Paper-server%20plugin-2E7DDE?style=for-the-badge" alt="Paper server plugin">
  <img src="https://img.shields.io/badge/Fabric-singleplayer%20%2B%20server%20mod-DB8A00?style=for-the-badge" alt="Fabric singleplayer and server mod">
  <img src="https://img.shields.io/badge/Java-25-B07219?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 25">
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-3DA639?style=for-the-badge" alt="MIT License">
  </a>
</p>

<p align="center">
  <strong>Change the max stack size of any Minecraft item, in game or with one simple config file.</strong>
  <br>
  by <a href="https://github.com/TheETR">TheETR</a>
</p>

---

ConfigStackMC is a Paper and Spigot plugin and a Fabric mod that changes how many items fit in one stack. Let ender pearls, snowballs, eggs, potions or totems stack to 64, raise blocks and ingots to 99, go up to 1,000,000 with the Fabric mod, or lower anything you like. You can set sizes item by item, by category or by item tag, and modded items work the same way. Change them in game with `/cs set` or the `/cs menu` settings panel, and the config file is updated for you.

It runs on Paper, Spigot and Purpur servers from Minecraft 1.13 up (1.8.8 to 1.12.2 in testing), and as a Fabric mod in singleplayer and on Fabric servers from 1.14.4 up. Items you leave out of the config keep their normal stack size.

By default, the included config uses vanilla values, so installing ConfigStackMC does **not** change gameplay until you edit it.

<p align="center">
  <a href="#-demo">Demo</a> •
  <a href="#-download">Download</a> •
  <a href="#-which-file-should-i-use">Which file?</a> •
  <a href="#-configuration">Configuration</a> •
  <a href="#-commands">Commands</a> •
  <a href="#-troubleshooting">Troubleshooting</a>
</p>

---

## 🎬 Demo

<p align="center">
  <img src="assets/ConfigStackMC-demo.gif" alt="ConfigStackMC item stack size demo">
</p>

---

## 📦 Download

Every Minecraft version has its own release on the **Releases** page:

**https://github.com/TheETR/ConfigStackMC/releases**

Find the release whose title has your Minecraft version, for example `ConfigStackMC v1.4.0, MC 1.21.4 (latest)`. Minecraft versions that work with exactly the same files share one release, so `ConfigStackMC v1.4.0, MC 1.21–1.21.1 (latest)` is the one for both 1.21 and 1.21.1. Every release also lists its Minecraft versions in the notes, like `1.21` `1.21.1`, so the search box on the Releases page finds them.

`(latest)` marks the newest ConfigStackMC version. Releases of older ConfigStackMC versions stay up for anyone who needs them. Releases marked `[Legacy]` are from before every Minecraft version had its own release.

Each release contains:

| File | Use it for | Where it goes |
| --- | --- | --- |
| `ConfigStackMC-...-paper-mc....jar` | Paper servers | `plugins/` |
| `ConfigStackMC-...-fabric-mc....jar` | Fabric singleplayer or Fabric multiplayer servers | `mods/` |
| `SHA256SUMS.txt` | Optional checksum verification | Nowhere; only for checking downloads |

> You only need the jar that matches your setup. The source code archives are there for developers who want to build the project themselves.

---

## 🧩 Which file should I use?

### I run a Paper server

Use the **paper jar**.

Players do **not** need to install anything. Only the server needs the plugin.

### I want this in singleplayer

Use the **fabric jar** in your local `mods/` folder.

Singleplayer does not load Paper plugins, so the Fabric version is the singleplayer option.

### I run a Fabric multiplayer server

Use the **fabric jar** on the Fabric server.

ConfigStackMC is designed to work on the logical server side. If your server setup allows vanilla or unmodded clients, players should not need ConfigStackMC just for this mod. If your modpack/server already requires Fabric clients for other mods, keep using the matching Fabric setup for that pack.

---

## ✅ Compatibility

| Platform | Minecraft versions | Notes |
| --- | --- | --- |
| Paper, Spigot, Purpur | 1.13 and newer | One plugin jar for all of them. |
| Paper, Spigot | 1.8.8 to 1.12.2 (Labs) | The same plugin, adapted by VersionLoom Labs. Still being tested, see below. |
| Fabric | 1.14.4 and newer | Each release's jar loads on the Minecraft versions named in it. Needs Fabric API. |

Every Minecraft version, and what is known about it: green loaded on a real server in a test, amber was built, purple was carried back to old versions by Labs.

<!-- versionloom:compatibility -->

![ConfigStackMC on each Minecraft version and loader](.github/compatibility.svg)

| Minecraft | Paper, Spigot or Purpur server | Fabric (singleplayer or server) | Download |
| --- | --- | --- | --- |
| 26.4.1 | ✅ | ✅ | [v1.4.0-mc26.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.4) |
| 26.4 | ✅ | ✅ | [v1.4.0-mc26.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.4) |
| 26.3 | ✅ | ✅ | [v1.4.0-mc26.1.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.1.1) |
| 26.2 | ✅ | ✅ | [v1.4.0-mc26.1.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.1.1) |
| 26.1.2 | ✅ | ✅ | [v1.4.0-mc26.1.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.1.1) |
| 26.1.1 | ✅ | ✅ | [v1.4.0-mc26.1.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.1.1) |
| 26.1 | – | ✅ | [v1.4.0-mc26.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc26.1) |
| 1.21.11 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.10 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.9 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.8 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.7 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.6 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.5 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.4 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.3 | ✅ | ✅ | [v1.4.0-mc1.21.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.3) |
| 1.21.2 | – | ✅ | [v1.4.0-mc1.21.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.21.2) |
| 1.21.1 | ✅ | ✅ | [v1.4.0-mc1.20.5](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.5) |
| 1.21 | ✅ | ✅ | [v1.4.0-mc1.20.5](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.5) |
| 1.20.6 | ✅ | ✅ | [v1.4.0-mc1.20.5](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.5) |
| 1.20.5 | ✅ | ✅ | [v1.4.0-mc1.20.5](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.5) |
| 1.20.4 | ✅ | ✅ | [v1.4.0-mc1.20.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.4) |
| 1.20.3 | – | ✅ | [v1.4.0-mc1.20.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20.3) |
| 1.20.2 | ✅ | ✅ | [v1.4.0-mc1.20](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20) |
| 1.20.1 | ✅ | ✅ | [v1.4.0-mc1.20](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20) |
| 1.20 | ✅ | ✅ | [v1.4.0-mc1.20](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.20) |
| 1.19.4 | ✅ | ✅ | [v1.4.0-mc1.19.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.19.3) |
| 1.19.3 | ✅ | ✅ | [v1.4.0-mc1.19.3](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.19.3) |
| 1.19.2 | ✅ | ✅ | [v1.4.0-mc1.19](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.19) |
| 1.19.1 | ✅ | ✅ | [v1.4.0-mc1.19](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.19) |
| 1.19 | ✅ | ✅ | [v1.4.0-mc1.19](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.19) |
| 1.18.2 | ✅ | ✅ | [v1.4.0-mc1.18.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.18.2) |
| 1.18.1 | ✅ | ✅ | [v1.4.0-mc1.18](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.18) |
| 1.18 | ✅ | ✅ | [v1.4.0-mc1.18](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.18) |
| 1.17.1 | ✅ | ✅ | [v1.4.0-mc1.17](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.17) |
| 1.17 | ✅ | ✅ | [v1.4.0-mc1.17](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.17) |
| 1.16.5 | ✅ | ✅ | [v1.4.0-mc1.16.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16.2) |
| 1.16.4 | ✅ | ✅ | [v1.4.0-mc1.16.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16.2) |
| 1.16.3 | ✅ | ✅ | [v1.4.0-mc1.16.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16.2) |
| 1.16.2 | ✅ | ✅ | [v1.4.0-mc1.16.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16.2) |
| 1.16.1 | ✅ | ✅ | [v1.4.0-mc1.16.1](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16.1) |
| 1.16 | – | ✅ | [v1.4.0-mc1.16](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.16) |
| 1.15.2 | ✅ | ✅ | [v1.4.0-mc1.14.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.14.4) |
| 1.15.1 | ✅ | ✅ | [v1.4.0-mc1.14.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.14.4) |
| 1.15 | ✅ | ✅ | [v1.4.0-mc1.14.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.14.4) |
| 1.14.4 | ✅ | ✅ | [v1.4.0-mc1.14.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.14.4) |
| 1.14.3 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.14.2 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.14.1 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.14 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.13.2 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.13.1 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.13 | ✅ | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.12.2 | ✅ Labs | – | [v1.4.0-mc1.12.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.12.2) |
| 1.11.2 | ✅ Labs | – | [v1.4.0-mc1.11.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.11.2) |
| 1.10.2 | ✅ Labs | – | [v1.4.0-mc1.10.2](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.10.2) |
| 1.9.4 | ✅ Labs | – | [v1.4.0-mc1.9.4](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.9.4) |
| 1.8.8 | ✅ Labs | – | [v1.4.0-mc1.8.8](https://github.com/TheETR/ConfigStackMC/releases/tag/v1.4.0-mc1.8.8) |

<sub>✅ loaded on a real server in a test · ✓ built · Labs: carried back to this version by [VersionLoom Labs](https://github.com/TheETR/VersionLoom/blob/main/docs/labs.md)</sub>

<sub>Kept up to date by [VersionLoom](https://github.com/TheETR/VersionLoom).</sub>

<!-- /versionloom:compatibility -->

How big a stack can get depends on where ConfigStackMC runs. Larger sizes in the config are lowered to the limit, with a warning in the log.

| Where | Largest stack | Players need ConfigStackMC too? |
| --- | --- | --- |
| Paper, Spigot, Purpur on 1.20.5 and newer | 99 | No |
| Paper, Spigot, Purpur on 1.8.8 to 1.20.4 | 127 | No |
| Fabric, every version | 1,000,000 | Only for stacks above 99 (above 127 before 1.20.5) |

- **Paper and Spigot:** a plugin can't change the player's game, so it stays inside what the game itself can save and send: 99 from 1.20.5 on, and 127 before that. On 1.8.8 to 1.20.4 a player's game still shows at most 64 in chests, even when the stack holds more. Players' game clients there are also not told about changed stack sizes: stacks work, but while moving items a client can briefly show the vanilla amount until the server corrects it.
- **Fabric:** the mod changes how the game saves, sends and limits stacks, so a stack can hold up to 1,000,000. A player who joins without the mod can still play, but sees at most 99 (127 in their inventory and 64 in chests before 1.20.5) for bigger stacks. The server keeps the real count.
- **Removing the mod:** worlds saved with stacks above 99 (above 127 before 1.20.5) need ConfigStackMC to load them. Without it, those stacks are lost or cut down. Lower the sizes in the config and let the world save once before you remove the mod.
- **Minecraft 1.8.8 to 1.12.2 (Labs):** these servers still use the item names from before 1.13. Common renamed items such as `snowball` or `wooden_sword` work with their new names; other items go by their old Bukkit name in lower case, and `wool` covers every colour. Item tags don't exist there, so tag lines match nothing. On 1.8.8 the anvil protection for stacked items is off, because that server has no anvil event.

Pick the release made for your Minecraft version.

A successful build means the project compiled for that version. For an important server or world, test the new jar once before replacing your current setup.

---

## 🛠️ Paper installation

1. Download the `ConfigStackMC-...-paper-mc....jar` file from Releases.
2. Put it into your Paper server's `plugins/` folder.
3. Start or restart the server.
4. Open the generated config:

```text
plugins/ConfigStackMC/config.yml
```

5. Edit the stack sizes you want.
6. Run this command in game or console:

```text
/configstack reload
```

---

## 🧵 Fabric installation

Install Fabric Loader and Fabric API for the Minecraft version shown in the release notes, then download the `ConfigStackMC-...-fabric-mc....jar` file.

### Singleplayer

1. Put the Fabric jar into your local `mods/` folder.
2. Start the game once.
3. Open the generated config:

```text
config/configstackmc.yml
```

4. Edit the stack sizes you want.
5. Run:

```text
/configstack reload
```

### Multiplayer server

1. Put the same Fabric jar into the server's `mods/` folder.
2. Start or restart the server once.
3. Open the generated config:

```text
config/configstackmc.yml
```

4. Edit the stack sizes you want.
5. Run:

```text
/configstack reload
```

---

## ⚙️ Configuration

Paper config path:

```text
plugins/ConfigStackMC/config.yml
```

Fabric config path:

```text
config/configstackmc.yml
```

A fresh config changes nothing. Every example line starts with `#`; remove the `#` in front of the lines you want.

The config has three ways to pick items:

| Section | What it changes | Example |
| --- | --- | --- |
| `categories:` | A whole group of items, like every potion or every shulker box colour | `potions: 16` |
| `tags:` | Every item in a Minecraft, mod or datapack item tag, written without `#` | `minecraft:wool: 99` |
| `items:` | One single item | `ender_pearl: 64` |

```yaml
max-allowed-stack-size: 99
warn-dangerous-items: true

categories:
  potions: 16          # potion, splash potion and lingering potion
  shulker_boxes: 16    # the plain one and all 16 colours
  building_blocks: 99
  wool: 32             # smaller group, so wool gets 32 even though it is also a building block

tags:
  minecraft:logs: 99
  c:ingots: 99         # many Fabric mods put their ingots in this tag

items:
  ender_pearl: 64
  splash_potion: 4     # single items always win over categories and tags
```

When more than one line fits the same item:

1. A line under `items:` always wins.
2. Otherwise the smaller group wins, whether it is a category or a tag. `all_items: 64` together with `potions: 16` gives potions 16 and everything else 64.
3. If two groups are exactly the same size, the line further down the file wins.

### Categories

Type `/configstack categories` in game to see every category with the number of items it has in your Minecraft version, and `/configstack categories potions` to see exactly which items one contains. Categories follow the item names in the running game, so new colours and wood types join their category automatically.

| Category | Items |
| --- | --- |
| `all_items` | Every item, mod items included |
| `all_blocks` | Every item that places a block, mod blocks included |
| `potions` | Potion, splash potion, lingering potion |
| `soups` | Mushroom stew, rabbit stew, beetroot soup, suspicious stew |
| `throwables` | Ender pearls, snowballs, eggs |
| `arrows` | Arrows, spectral arrows, tipped arrows |
| `buckets` | The empty bucket and every filled bucket |
| `shulker_boxes`, `bundles`, `beds`, `banners`, `candles`, `dyes` | Every colour |
| `signs`, `boats`, `minecarts` | Every wood type or variant |
| `music_discs`, `spawn_eggs`, `pottery_sherds`, `smithing_templates`, `banner_patterns`, `horse_armor`, `harnesses` | Every one of them |
| `building_blocks` | Full building blocks: planks, logs, stone and its bricks, stairs, slabs, walls, glass, concrete, terracotta, wool, copper blocks |
| `planks`, `logs`, `stairs`, `slabs`, `walls`, `fences`, `fence_gates`, `doors`, `trapdoors`, `buttons`, `pressure_plates` | Every material |
| `glass`, `wool`, `carpets`, `concrete`, `terracotta`, `ores` | Every colour or variant |

Apart from `all_items` and `all_blocks`, categories only contain vanilla items. Use tags for mod items.

### Item id rules

- `ender_pearl` is treated as `minecraft:ender_pearl`.
- `minecraft:totem_of_undying` also works.
- Items not covered by any line stay completely vanilla.
- Invalid lines are skipped with a warning in the log instead of crashing the server or game.
- Stack sizes go from `1` to `max-allowed-stack-size`, and never above the limit of the server type (see [Compatibility](#-compatibility)).

### Modded items

On Fabric, modded items should work as long as you use their full item id:

```yaml
items:
  create:brass_ingot: 64
  farmersdelight:tomato: 32
  another_mod:custom_item: 16
```

The part before `:` is the mod id. Leaving it out makes ConfigStackMC treat the item as a normal `minecraft:` item.

To change many mod items at once, use their tags. Most Fabric mods share common tags like `c:ingots`, `c:ores` or `c:gems`:

```yaml
tags:
  c:ingots: 99
```

Paper does not have true Fabric/Forge mod items. Custom items added by Paper plugins are usually based on a vanilla material, so ConfigStackMC may only see the base item instead of that custom item by itself.

---

## ⌨️ Commands

You can change every stack size in game, without opening the config file. Each command writes the change to the config, keeps your comments, and applies it right away.

| Command | Permission | What it does |
| --- | --- | --- |
| `/cs set <amount>` | `configstack.edit` | Sets the stack size of the item in your hand |
| `/cs set <item> <amount>` | `configstack.edit` | Sets one item, also from the console. `+8` or `-8` changes it by that much |
| `/cs set category <name> <amount>` | `configstack.edit` | Sets a whole [category](#categories) |
| `/cs set tag <tag> <amount>` | `configstack.edit` | Sets every item in an item tag |
| `/cs reset [item]` | `configstack.edit` | Takes an item's line out of the config (the item in your hand without a name); `reset category <name>` and `reset tag <tag>` work too |
| `/cs menu` | `configstack.edit` | Opens the settings panel (below) |
| `/cs undo` | `configstack.edit` | Takes back the last change, up to 20 steps |
| `/cs limit [amount]` | `configstack.info` to see, `configstack.edit` to change | Shows or changes the top stack size (`max-allowed-stack-size`) |
| `/cs info [item]` | `configstack.info` | Shows an item's stack size and which config line set it (the item in your hand without a name) |
| `/cs list [page]` | `configstack.info` | Lists every line of the config that changes a stack size |
| `/cs search <text>` | `configstack.info` | Finds items by part of their name and shows their stack sizes |
| `/cs categories [name]` | `configstack.info` | Lists every category, or the items in one |
| `/cs reload` | `configstack.reload` | Reads the config file again after you edited it by hand |
| `/configstack`, `/stacks` | same permissions | Long forms of `/cs`; `/cs` alone shows the list of commands |

Every command completes with Tab: item names, categories, tags and fitting amounts. On Paper the permissions above work with any permissions plugin (`configstack.edit` and `configstack.reload` default to operators). On Fabric, reading is open to everyone and changing needs the same rights as `/gamerule`.

Examples:

```text
/cs set 16
/cs set ender_pearl 64
/cs set totem_of_undying +3
/cs set category potions 16
/cs info
/cs search wool
/cs undo
```

### 🎛️ Settings panel

`/cs menu` opens a chest with every item that has a custom stack size, each showing its size:

- **Left click** +1, **right click** -1, **shift-click** +16 / -16
- **Q** (drop key) takes the item's line out of the config
- **Click an item in your own inventory** to add it to the panel
- The bottom row switches to **Categories**, turns pages, and has **Undo** and **Reload**

The panel is an ordinary chest made by the server, so on Fabric players don't need the mod to use it.

> [!IMPORTANT]
> After a change, some existing stacks may not update instantly. Reopen the inventory, reconnect, or restart the server/singleplayer world if needed.

---

## 🎒 What ConfigStackMC changes

ConfigStackMC only changes the max stack size of configured items.

It does **not**:

- rename items
- change lore
- add enchantments
- repair or damage items
- merge different items together
- touch items that are not listed in the config

Minecraft still decides whether two item stacks are compatible. For example, two items with different custom data usually will not stack together even if their max stack size is higher.

---

## ⚠️ Notes about special items

Be careful when increasing stack sizes for items that can store special data, such as:

- shulker boxes
- bundles
- written books
- filled maps
- damaged tools
- armor
- weapons

ConfigStackMC does not block them, but stacking data-heavy items can have gameplay consequences. Keep `warn-dangerous-items: true` enabled if you want warnings in the log.

---

## 🧯 Troubleshooting

Most problems are caused by using the wrong jar or mixing versions.

- **Paper server:** use the jar with `paper` in its name and place it in `plugins/`.
- **Fabric:** use the jar with `fabric` in its name, place it in `mods/`, and make sure Fabric Loader and Fabric API match the Minecraft version shown in the release.
- **Config changes are not showing:** run `/configstack reload`, then reopen the inventory or reconnect. Existing stacks may need a server or world restart.
- **Still not loading:** check the first ConfigStackMC warning or error in the server/game log. It usually points directly to the problem.

Still stuck or found a bug? [Open an issue](https://github.com/TheETR/ConfigStackMC/issues/new) and include your Minecraft version, platform, ConfigStackMC version, and the relevant log or error message.

---

## 👨‍💻 For developers

Most users do not need to build this project. Download a jar from Releases instead.

Run the tests:

```bash
./gradlew :common:test --configure-on-demand -PjavaVersion=21
```

Build for a specific target manually:

```bash
./gradlew :paper:jar --configure-on-demand -PjavaVersion=21

./gradlew :fabric-legacy:build --configure-on-demand -PjavaVersion=21 \
  -PminecraftVersion=1.21.4 -PfabricLoaderVersion=0.18.6 -PfabricApiVersion=0.119.2+1.21.4
```

`javaVersion` is the Java version of the Minecraft version: 8 for 1.14–1.16, 16 for 1.17, 17 for 1.18–1.20.4, 21 for 1.20.5–1.21.11, and 25 for 26.1 and newer (use `:fabric:build` there). Building needs JDK 21, plus JDK 25 for 26.x.

The Fabric sources are shared by every Minecraft version. Where Minecraft changed something, the code has `//#if MC >= 1.19.3` … `//#else` … `//#endif` comment blocks, and `gradle/preprocess.gradle` keeps the right branch before compiling.

### How releases are made

Releases are made by [VersionLoom](https://github.com/TheETR/VersionLoom), set up in `versionloom.toml`. The **Release** workflow runs once a day, when `build.gradle`, `versionloom.toml` or the workflow change on `main`, or by hand.

1. **Check what is missing.** Asks Mojang, Paper, Fabric and this repository's releases which Minecraft versions have no release for the current plugin version yet. On a normal day nothing is missing and the run stops here, after a few seconds (GitHub bills it as one minute).
2. **Build.** Only when something is missing. The Paper jar is built once. Fabric jars are built in batches of up to 8 Minecraft versions per job, one after another, so that each job's setup is paid once per batch rather than once per version.
3. **Publish.** Releases are created from the oldest Minecraft version to the newest. A version joins the release of the version before it only if its Fabric jar is exactly the same code (and Paper is the same); otherwise it gets its own release. Release titles look like `ConfigStackMC v1.4.0, MC 1.21–1.21.1 (latest)`.

A run that stops halfway is not a problem: the next run sees what was published and only does the rest. A new hotfix whose Fabric API is not out yet waits up to two weeks, so it can join its sibling's release instead of being published without a Fabric jar. If Paper is missing for a version, the release is made with what exists, and the missing jar is added later automatically.

**New plugin version.** Raising `version` in `build.gradle` builds every supported Minecraft version again under the new number, oldest first. The releases of the old number stay, and lose the `(latest)` in their title. Releases made before this workflow existed can get a `[Legacy]` label once (the **legacy** option below), with a pointer to the new releases.

**By hand.** Run the workflow from the Actions tab. **rebuild** builds some existing releases again from the current code (for example `1.21.4,26.2`, or `all`). **dry_run** builds but changes no release; the run summary lists what would have changed. **legacy** labels releases from before this workflow (`dry-run` shows what would change, `apply` changes them).

Each release keeps a small hidden block in its notes with the plugin version, Minecraft versions, files and loaders. The next run reads it instead of rebuilding anything, and it is everything an upload to Modrinth would need.

Pull requests get a single **Check** job: a preview of what the daily check would do today, the shared code tests, the Paper jar, and the Fabric jar for every Minecraft version where the Fabric code or its Java version changes (the `[ci]` list in `versionloom.toml`) and for the newest version.

---

## 📜 License

ConfigStackMC is made by [TheETR](https://github.com/TheETR) and released under the [MIT License](LICENSE). You may use, change and share it, also in your own projects and on your own servers, as long as the license text stays with it.
