# Commu vNext - Variables, Conditions, Sessions, Denizen + PAPI

This redesign keeps the workflow focused on:
- attach `CommuTrait`
- assign a stable `key`
- attach assignments
- resolve pages by quest stage, variables, and presets

## What this stage adds
- line-by-line dialogue playback with delays
- session timeout and option timeout
- page variants resolved by conditions
- standalone `variables.yml`
- standalone `conditions.yml`
- standalone `actions.yml`
- block browser GUI for condition/action presets
- PlaceholderAPI expansion: `%commu_*%`
- Denizen variable read/write bridge

## Commands
- `/commu attach`
- `/commu key <key>`
- `/commu assign add <type> <id> [priority]`
- `/commu choose <number>`
- `/commu var get <player> <variable> [npcKey] [questId]`
- `/commu var set <player> <variable> <value> [npcKey] [questId]`
- `/commu var add <player> <variable> <amount> [npcKey] [questId]`
- `/commu gui` opens the block browser root
- `/commu gui conditions`
- `/commu gui actions`
- `/commu sentinel ensure|addtarget|removetarget|addignore|removeignore|forgive`

## PlaceholderAPI
Supported examples:
- `%commu_var_emily_affection__emily%`
- `%commu_var_guard_faction_reputation%`
- `%commu_quest_stage_newcomer_intro%`

Format for variables:
- `%commu_var_<variable>%`
- `%commu_var_<variable>__<npcKey>%`
- `%commu_var_<variable>__<npcKey>__<questId>%`

## Denizen
Use plugin commands for writes and reads, or listen for the emitted custom event:
- `commu:var_query`
- `commu:page_open`
- `commu:page_close`

`/commu var get` will also emit `commu:var_query` with:
- player
- variable
- value
- npc_key
- quest_id

See `src/main/resources/examples/denizen-bridge.example.dsc`.


Stage 3.1 additions: quest/system message styles and admin quest commands (/commu quest info|reset|remove|stage|complete).


## Experimental ProtocolLib per-player nameplates

This branch adds an experimental per-player overhead-name layer. When `ProtocolLib` is installed and `nameplates.dynamic-per-player=true`, Commu hides the Citizens default nameplate using a scoreboard team and spawns a client-side armor-stand nameplate per player. Configure per-NPC display rules in `npcs.yml` under `display.dynamic-nameplate` and `display.overhead-name.modes`. This is an experimental layer and should be tested on a staging server first.


## Build note

This package uses `net.dmulloy2:ProtocolLib:5.4.0` from Maven Central and targets Java 17.
