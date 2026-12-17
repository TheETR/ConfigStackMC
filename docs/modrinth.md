# Modrinth page

What the ConfigStackMC project on Modrinth uses. The jars themselves are sent by the release workflow
(`[upload.modrinth]` in versionloom.toml) with their Minecraft versions, loaders and changelog.

| Field | Value |
| --- | --- |
| Name | ConfigStackMC |
| URL (slug) | `configstackmc` |
| Project type | Mod (Modrinth lists the Paper plugin files under the same project) |
| Summary | Change the max stack size of any item, in game or in one config file. Paper, Spigot and Fabric, from Minecraft 1.8.8 up. |
| Categories | Game Mechanics, Storage, Utility |
| Client side | Optional |
| Server side | Required |
| License | MIT |
| Source code | https://github.com/TheETR/ConfigStackMC |
| Issues | https://github.com/TheETR/ConfigStackMC/issues |
| Gallery | `assets/ConfigStackMC-demo.gif` |

## Description

Paste everything below the line into the project's Description.

---

**Change how many items fit in one stack.** Ender pearls, snowballs, eggs, potions and totems up to 64, blocks and ingots up to 99, or anything up to 1,000,000 with the Fabric mod. Or lower whatever you like.

### Change it in game

No need to open a file:

- `/cs set 16` sets the item in your hand
- `/cs set ender_pearl 64` sets any item, `+8` or `-8` changes it by that much
- `/cs set category potions 16` changes a whole group, `/cs set tag minecraft:wool 99` an item tag
- `/cs menu` opens a settings panel: a chest where left click is +1, right click -1, shift-click ±16 and Q removes the line. Click an item in your own inventory to add it.
- `/cs undo`, `/cs reset`, `/cs list`, `/cs search wool`, `/cs info`, all with Tab completion

Every change is written to the config with your comments kept and applied right away.

### Or in one simple file

```yaml
categories:
  potions: 16
tags:
  minecraft:wool: 99
items:
  ender_pearl: 64
  totem_of_undying: 4
```

43 ready-made categories (potions, buckets, signs, shulker boxes, music discs...) follow the items of your Minecraft version, item tags from mods and data packs work, and modded items work the same way.

### Where it runs

- **Paper, Spigot and Purpur** from Minecraft 1.13 up: one plugin jar for every version, up to 99 per stack (127 before 1.20.5). Minecraft 1.8.8 to 1.12.2 are in testing.
- **Fabric** from Minecraft 1.14.4 up, in singleplayer and on servers, up to 1,000,000 per stack. Needs Fabric API. Players without the mod can still join a Fabric server and use the settings panel; above 99 (127 before 1.20.5) they need the mod to see the real counts.

Items you leave out keep their normal stack size, so installing it changes nothing until you set something. Items with their own data (shulker boxes, tools, books) get a warning in the log when raised, and stacks of tools can't be enchanted together in an anvil.

Every jar is started on a real server before it is released, and a spread of versions from 1.14.4 to the newest is tested with a real game client moving items around.
