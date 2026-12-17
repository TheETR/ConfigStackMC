# Changelog

## 1.4.0

Change stack sizes in game, without opening the config file.

- `/cs set <amount>` sets the item in your hand, `/cs set <item> <amount>` any item (also from the console), and `+8` or `-8` changes a size by that much.
- `/cs set category <name> <amount>` and `/cs set tag <tag> <amount>` change whole groups of items.
- `/cs reset`, `/cs undo` (up to 20 steps), `/cs limit`, `/cs list`, `/cs search` and `/cs info` with the item in your hand.
- `/cs menu` opens a settings panel: a chest where clicks change sizes, with pages, categories, undo and reload. On Fabric it is made by the server, so players don't need the mod for it.
- Tab completes item names, categories, tags and fitting amounts.
- Every change is written to the config file with its comments kept, and applied right away.
- New permission `configstack.edit` (operators by default) for changing sizes. On Fabric, changing sizes needs the same rights as `/gamerule`; reading them is open to everyone.
