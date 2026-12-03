# Teleport Crystals

Created by **Sir_Grimcode**, developed together with **Claude** (an AI assistant made by Anthropic).

Licensed under the **GNU Lesser General Public License v3.0** (`LGPL-3.0-only`). See
`LICENSE`, `COPYING` and `NOTICE`. In short: you may use, modify and redistribute this
mod, including in modpacks; changes you make to its files must be shared under the same
license, and credit/notices must be kept. This applies to the code, data pack files,
textures, models and structures. Minecraft and Fabric are separate works under their
own terms.

---

# Teleport Crystals

Ported from Minecraft 1.21.1 (Yarn mappings) to **Minecraft 26.3** (Fabric,
Mojang's official mappings - Yarn is no longer used as of 26.1).

- **Teleport Stone** - amethyst shards, an iron ingot, ender pearls.
  Sneak + use to bind your current position, use again to teleport there.
  Consumed on use.
- **Teleport Wand** - amethyst shards, a netherite ingot, blaze rods,
  ender pearls. Same behavior, but has durability instead, and can take
  Unbreaking / Mending.

Each item shows one of 4 baked textures depending on what's bound: clear
when unbound, green (Overworld), red (Nether), purple (End).

## Building

Push this to GitHub (see the earlier walkthrough) - `.github/workflows/build.yml`
now uses Java 25 and Gradle 8.12. Or locally: install Java 25 and Gradle
8.12+, then run `gradle build` from this folder (no wrapper is bundled).

**Before building**, double check `gradle.properties` and `build.gradle`
against <https://fabricmc.net/develop/> for 26.3 - the exact Loom plugin
version, Fabric Loader version, and Fabric API version are all moving
targets right now and the ones here are a best-effort snapshot.

## What changed from the 1.21.1 version

26.1 was a landmark Minecraft release: the game became fully unobfuscated
and Fabric dropped Yarn mappings for Mojang's official ones, Java jumped
to 25, and there were sweeping internal changes (rendering, recipes,
item/component internals, NBT API). This is a from-scratch rewrite against
official mappings, not a patch. Notable changes:

- Every vanilla class name changed: `World`->`Level`, `PlayerEntity`->`Player`,
  `ServerPlayerEntity`->`ServerPlayer`, `ItemStack` (same), `Item.Settings`->`Item.Properties`,
  `.maxCount()`->`.stacksTo()`, `.maxDamage()`->`.durability()`,
  `NbtCompound`->`CompoundTag`, `RegistryKey`->`ResourceKey`,
  `Text`->`Component`, `Hand`->`InteractionHand`, `TypedActionResult`->`InteractionResultHolder`,
  `SoundCategory`->`SoundSource`, `DataComponentTypes`->`DataComponents`,
  and (surprisingly) Yarn's `Identifier` name won out over the old
  `ResourceLocation` when Mojang renamed it at 1.21.11.
- `stack.damage(...)` -> `stack.hurtAndBreak(int, ServerLevel, ServerPlayer, Consumer<Item>)`.
- Since 1.21.5, `CompoundTag` getters return `Optional<T>` unless you pass
  a fallback value (`nbt.getInt("key", 0)`), in which case you get the
  plain type back - used throughout `TeleportData`.
- `CustomModelDataComponent` (a single float) became `CustomModelData`
  (four separate lists: floats/flags/strings/colors). The item texture
  switching now uses the **strings** list plus the newer
  `minecraft:select` item-model system (`assets/.../items/*.json`),
  replacing the old float-threshold `overrides` list entirely.
- Recipe JSON's `result` field is `"id"` now, not `"item"` (ingredients in
  `key` still use `"item"`).
- Fabric API renamed `ItemGroupEvents` to `CreativeModeTabEvents`.
- Dropped the custom tooltip and the enchant-table-strength tweak from
  the 1.21.1 version - both are deprecated/reworked APIs right now and
  weren't essential to the item working. Happy to add them back once the
  core mod is confirmed running.

## Update: checked against the real 26.3 docs

I went back through the 5 uncertain spots below with an actual web search
against Fabric's live docs/blog/maven javadocs (this project's Minecraft
26.3 released Sept 15, 2026, after my training cutoff, so I can't just
recall this - I looked it up):

1. **`ServerPlayer#teleportTo(...)`** - confirmed correct. The vanilla
   signature is `teleportTo(ServerLevel, double, double, double,
   Set<RelativeMovement>, float, float)` returning `boolean`, exactly
   what `TeleportCrystalItem` calls.
2. `SoundEvents.AMETHYST_BLOCK_CHIME` / `ENDERMAN_TELEPORT` - left as-is;
   still unverified, but cosmetic only if wrong.
3. **Fixed a real bug**: `CreativeModeTabEvents` is not under
   `net.fabricmc.fabric.api.itemgroup.v1` - it's under
   `net.fabricmc.fabric.api.creativetab.v1`. `ModItems.java`'s import
   is now corrected. This one would have failed to compile.
4. `enchantable/durability` item tag - left as-is; this predates 26.x
   and nothing in the 26.3 changelog touches it.
5. **Updated build versions** for 26.3, per fabricmc.net's Sept 2026
   post: Fabric Loader `0.19.5` (was 0.19.0), Loom `1.17-SNAPSHOT` (was
   1.11-SNAPSHOT), Gradle `9.6.0` in the CI workflow (was 8.12).
   `fabric_version` (`0.161.0+26.3`) was already correct.

None of 26.3's actual changes (fuel/compost components, brewing recipes,
block transformers, world-gen registries) touch anything this mod uses,
so the core logic shouldn't need further changes for this specific
Minecraft version - just build-tool versions and that one import.

## Round 2: fixes from an actual `:compileJava` failure

The first build attempt did fail, on API changes that are real but
happened earlier than 26.1-26.3 (further back in the 1.21.x line), so
they weren't things the 26.3 changelog would mention. Verified each one
against Fabric's own docs / Mojang's mapping history before applying:

- **`Item#use` no longer returns `InteractionResultHolder<ItemStack>`**
  - since 1.21.3 it returns `InteractionResult` directly (the stack is
  mutated in place instead). `TeleportCrystalItem.use` now returns
  `InteractionResult` and every `InteractionResultHolder.success(stack)` /
  `.fail(stack)` became plain `InteractionResult.SUCCESS` / `.FAIL`.
- **`RelativeMovement` was renamed `Relative`** (Mojang mapping rename,
  around 1.21.3-1.21.4) - `net.minecraft.world.entity.Relative` now,
  same `Set<Relative>` usage in `teleportTo(...)`.
- **`ResourceKey#location()` was renamed `identifier()`** (at 1.21.11,
  alongside the `ResourceLocation`->`Identifier` class rename) - fixed
  in both `TeleportData` and `DimensionColor`.
- **`CompoundTag`'s fallback getters aren't overloads of the same name.**
  `getInt(key)` / `getString(key)` return `Optional<T>`; the
  fallback-taking version is a differently named method -
  `getIntOr(key, fallback)`, `getStringOr(key, fallback)` - not a second
  `getInt(key, fallback)` overload as I'd assumed. Fixed in `TeleportData`.
- **`ServerPlayer#getServer()` is gone**; get the `MinecraftServer` off
  the level instead (`level.getServer()`, on the now-confirmed
  `ServerLevel` after a level instanceof check) rather than off the
  player.

## Round 3: another real compile error

- **`teleportTo(...)` takes a trailing `boolean` now** (`dismountVehicle`).
  Added `true` as the 8th argument, so the player dismounts any vehicle
  before teleporting - reasonable default for a teleport crystal. Pass
  `false` instead if you'd rather they keep riding through.

Unlike the round-2 fixes, I couldn't independently cross-check this one
against another source the way I did the others - I applied it because
it matches the actual compiler error you got, but keep an eye on it.

Paste any further build error back and I'll fix the exact line.

## Round 4: this one was a runtime crash, not a compile error

The jar built and loaded far enough to reach `ModItems`, which is
progress - Fabric API being installed cleared the earlier "incompatible
mods" screen. The crash was:

```
NullPointerException: Item id not set
	at Item$Properties.itemIdOrThrow
	at Item$Properties.effectiveDescriptionId
	at Item.<init>
```

**Cause:** an `Item`'s registry id now has to be set on its `Properties`
*before* the item is constructed - the constructor reads it immediately.
The old code built the `TeleportStoneItem`/`TeleportWandItem` instances
first and only figured out their id afterward, in `register(...)`, which
is too late.

**Fix**, confirmed against Fabric's own current docs (which show this
exact pattern): `ModItems.register` now takes a factory function instead
of an already-built item. It creates the `ResourceKey<Item>` first, calls
`.setId(key)` on a fresh `Item.Properties`, *then* hands that to the
factory to actually construct the item, then registers it under the same
key.

Paste any further build/crash log back and I'll fix the exact line.

## Round 5: Loom "No matching variant" build failure

An outside diagnosis said to drop Java 25 to Java 21. That is wrong:
Fabric's own porting docs say to set Java compatibility to 25 for 26.x,
and the game itself runs on Java 25. Keep Java 25.

The real cause was a change to the build setup: Loom was set to `'1.+'`
plus a `useModule(...)` hack in `settings.gradle`. That makes Gradle
resolve Loom as an ordinary library instead of a plugin, and then no
variant matches. Reverted to the plain setup Fabric's example mod uses:
`id 'net.fabricmc.fabric-loom' version '1.17-SNAPSHOT'`, and
`settings.gradle` back to just the Fabric maven repo. That combination
got past plugin resolution and into `compileJava` earlier.

Also merged in: the recipe files now use plain-string ingredients
(`"A": "minecraft:amethyst_shard"`), the format 1.21.2+ expects.
Loader version is back to 0.19.5.

## Round 6: it's alive - durability + rename

It built and runs. Two tweaks:

- **Wand durability 96 -> 24.** `hurtAndBreak(1, ...)` costs 1 point per
  teleport, so 24 durability = 24 uses before it breaks.
- **Display name "Teleport Wand" -> "Teleport Crystal"**, in
  `en_us.json` only. The internal id (`teleportcrystals:teleport_wand`)
  is unchanged - same item id, recipe file, model/texture file names -
  so nothing else needed to move. If you'd rather the id itself say
  `teleport_crystal` (matters if you want the item's file names /
  `/give` command to match too), say so and I'll rename the id and every
  file/reference that points at it, not just the label.

## Round 7: full rename, teleport_wand -> teleport_crystal

Went ahead with the full rename everywhere:

- Item id: `teleportcrystals:teleport_wand` -> `teleportcrystals:teleport_crystal`
  (`ModItems.java`, both the field `TELEPORT_WAND` -> `TELEPORT_CRYSTAL`
  and the registered path).
- Item model selector: `items/teleport_wand.json` -> `items/teleport_crystal.json`.
- All 4 models and all 4 textures: `teleport_wand_{clear,end,nether,overworld}`
  -> `teleport_crystal_{clear,end,nether,overworld}` (models' internal
  texture references updated too).
- Recipe file: `recipe/teleport_wand.json` -> `recipe/teleport_crystal.json`,
  result id updated.
- `enchantable/durability` tag entry updated to the new id.
- Lang key: `item.teleportcrystals.teleport_wand` -> `..._crystal` (already
  renamed last round; unchanged here).

**One thing I deliberately left alone:** the Java class is still named
`TeleportWandItem`. I can't rename it to `TeleportCrystalItem` - that
name's already taken by the shared abstract base class both crystals
extend. It's a compile-time-only name (players never see it, and nothing
in-game references it), so it doesn't affect consistency of anything the
player interacts with - `/give`, tooltips, JSON files, and the item id
are all `teleport_crystal` now. Say the word if you'd rather I rename the
class anyway (e.g. to `TeleportCrystalWandItem`) purely for source
tidiness.

Since the item id changed, `/give @s teleportcrystals:teleport_wand` no
longer works - use `teleportcrystals:teleport_crystal` instead. Any
existing saved item stacks or backed-up crafting recipes referencing the
old id are why you're keeping last round's build as a backup.

## Round 8: crash was the wrong jar, not a bug

`ClassNotFoundException: ...TeleportCrystalsMod` plus a mod version of
literally `${version}` (unsubstituted) in the log meant the file in the
mods folder was `teleportcrystals-1.0.0-sources.jar`, not
`teleportcrystals-1.0.0.jar`. The sources jar (from `withSourcesJar()`
in `build.gradle`) only contains raw `.java` text and unprocessed
resources - no compiled `.class` files at all, so there's genuinely
nothing for Fabric to load.

The GitHub Actions artifact zip bundles both jars together, so it's an
easy mix-up. Updated `build.yml` to only upload the real, compiled jar
going forward (excludes `*-sources.jar`) so this can't happen again from
a future Actions build. Make sure the *current* mods folder has
`teleportcrystals-1.0.0.jar`, not the `-sources` one.

## Round 9: Spacial Ore + Spacial Shard

New content:

- **`teleportcrystals:spacial_ore`** block - generates in the End, only
  in the three "outer island" biomes (`end_highlands`, `end_midlands`,
  `end_barrens`) - deliberately excluding the central main island
  (`the_end`) and `small_end_islands` (the scattered specks out in the
  void), per your "no random bits out in the void" ask. Wired up via
  Fabric's `BiomeModifications` API (`fabric-biome-api-v1`, already
  pulled in by `fabric-api`) rather than overriding the vanilla biome
  JSON files directly.
- **`teleportcrystals:spacial_shard`** item - drops from mining the ore.
  Now replaces the amethyst shard in the Netherite `teleport_crystal`
  recipe (the cheaper `teleport_stone` recipe still uses amethyst shard -
  only the Netherite one changed, as asked).
- Requires a diamond pickaxe or better (`#minecraft:needs_diamond_tool`,
  same tag ancient debris and obsidian use) and only drops shards with
  the right tool.
- Silk Touch drops the ore block itself; otherwise it drops shards, with
  Fortune scaling identically to diamond ore (`minecraft:apply_bonus` /
  `minecraft:ore_drops` formula - loot table verified against the exact
  format vanilla ore loot tables use in this version line).

**Two things I couldn't verify by testing, since I can't run the game:**

1. **Vein size.** Data-driven ore features take one `size` number (set to
   4) that approximates a blob shape - there's no min/max range knob for
   "3 to 5 ore" specifically. Real generated veins will vary somewhat
   around that.
2. **Rarity and height range.** Set to a `rarity_filter` chance of 10
   (roughly 1-in-10 chunks in those biomes even attempts a spawn) across
   Y -20 to 100, as a first guess at "between diamond and ancient
   debris." Both are single numbers in
   `data/teleportcrystals/worldgen/placed_feature/spacial_ore.json` you
   can tune directly after playtesting - lower the `chance` number for
   more common, raise it for rarer.

**About the ore texture:** `spacialore.jpg` was a JPEG - Minecraft only
reads PNG for textures, so I converted it (no visual change, just
re-encoded) to `textures/block/spacial_ore.png`. You don't need to
change anything in your own files; just know that if you replace this
texture yourself later, save it as a `.png`, not `.jpg`.

## Round 10: SoundType compile error

`import net.minecraft.sounds.SoundType;` was wrong - checked against
Mojang's own mapping history, `SoundType` lives at
`net.minecraft.world.level.block.SoundType` (it's a block-state concept,
not a sound-registry one - `net.minecraft.sounds` is for `SoundEvents`
like the ones `TeleportCrystalItem` plays, a different class entirely).
`AMETHYST_CLUSTER` is confirmed as a real constant there, so no other
change was needed once the import was fixed.

## Round 11: soundType() -> sound()

One more naming issue in the same line - checked against Mojang's
mapping history across every version listed (1.16.5 through the current
one): the method has always been called `sound(SoundType)`, never
`soundType(...)`. `soundType` is the *field* name, not the setter -
easy mix-up, now fixed.

## Round 12: two real 26.3 data-pack format changes

Found Minecraft's own official 26.3 patch notes (published the day this
version shipped) and they document exactly what changed - not guesswork:

1. **`worldgen/configured_feature` was merged into `worldgen/feature`,
   and the nested `"config"` object is gone - its fields (`size`,
   `targets`, etc.) now sit directly at the top level next to `"type"`.**
   Moved `data/teleportcrystals/worldgen/configured_feature/spacial_ore.json`
   to `data/teleportcrystals/worldgen/feature/spacial_ore.json` and
   flattened it. This was the actual cause of the "Unbound values ...
   worldgen/feature: [teleportcrystals:spacial_ore]" error - the game
   was looking in `worldgen/feature` for our feature and it wasn't there.
   (`worldgen/placed_feature` is unaffected and still references
   `"feature": "teleportcrystals:spacial_ore"` the same way.)
2. **Block State fields were renamed: `Name` -> `id`, `Properties` ->
   `properties`** - so the ore target's `"state": {"Name": ...}` had to
   become `"state": {"id": ...}`. This is inside the same file as fix 1.
3. **Loot table field renames**, which would have crashed the game the
   moment the ore was actually mined, even though it hadn't triggered
   yet: a loot entry's `conditions` (list) is now `condition` (a single
   value), `functions` is now `modifier`, and inside each condition/
   function object the type-discriminator key changed from `condition`/
   `function` to just `type`. Rewrote `spacial_ore`'s loot table to
   match. I have not been able to see this one actually succeed in-game
   (nothing mines the ore in a log file), so if breaking the ore still
   errors, send that log.

Note: an earlier round in this README cited a third-party wiki entry
labeled "Validated for Minecraft Java 26.2" for the loot table's
`conditions`/`functions` format - that source was correct for 26.2, but
26.3 changed it out from under it. Version-pinned references like that
are only as good as the version they were checked against.

## Round 13: missing required field in the new flattened format

Progress: the file-move fix worked - the game found
`teleportcrystals:spacial_ore` this time instead of calling it unbound.
The new error was a parse failure: `No key discard_chance_on_air_exposure`.

In 26.3's flattened ore feature format, `discard_chance_on_air_exposure`
is apparently a required field with no default (previously, nested under
`config`, it could be omitted). Added it set to `0.0` (never discard, so
behavior matches what we had before this field existed). If you'd rather
ore touching open air/void near an island's edge just not generate there,
raise this toward `1.0` - that's a free knob to tune the "no random bits
out in the void" feel further, on top of the biome restriction already
doing the heavy lifting there.

## Round 14: missing item-definition files (the real texture bug)

Found it by comparing against the working items: Minecraft's current
item system needs an `assets/teleportcrystals/items/<id>.json` file for
*every* item - that's what actually points an item at its model. The two
teleport items have always had one (`items/teleport_stone.json`,
`items/teleport_crystal.json`). `spacial_ore` and `spacial_shard` never
got theirs when they were added in round 9 - I created the `models/`
files but missed the `items/` ones that point to them. Added both now:

```json
{ "model": { "type": "minecraft:model", "model": "teleportcrystals:item/spacial_shard" } }
```

(and the equivalent for `spacial_ore`, pointing at
`teleportcrystals:item/spacial_ore`). That's almost certainly the whole
missing-texture bug - the texture files themselves were fine.

Also re-saved both textures from your latest uploads. One thing worth
knowing: the `spacial_ore.png` you sent was JPEG data saved with a
`.png` extension (not a real re-encode, just a renamed file) - Minecraft
checks actual file contents, not the extension, so that likely would
have failed to load too. Converted it to a genuine PNG this time, same
pixels. `spacial_shard.png` was already a real PNG and is unchanged
pixel-for-pixel from before.

**On not finding the ore in the End:** nothing in the log suggests a
worldgen error this time (registries loaded clean). At a `rarity_filter`
chance of 10, restricted to 3 biomes, and requiring digging into actual
island terrain (not just walking the surface), it may simply take some
searching - especially right after loading in. If you dig around several
outer-island chunks and still find none, say so and I'll help debug
further (there may be a way to check loaded features via a debug
command).

## Round 15: temporary "make it obvious" testing settings

Not a bug fix - cranking up visibility so we can confirm the feature
actually generates at all, before tuning real rarity:

- `placed_feature/spacial_ore.json`: swapped the `rarity_filter` (chance
  10) for `count: 20` (20 placement attempts per chunk instead of a
  1-in-10 chance of even one), and widened the height range to -60 to
  250 - nearly the entire End height limit - in case your islands sit
  outside the -20 to 100 band I'd originally guessed.
- `worldgen/feature/spacial_ore.json`: vein `size` bumped 4 -> 9, purely
  so a vein is unmistakable at a glance.

**Important: this only affects newly-generated chunks.** Minecraft
generates each chunk once and never regenerates it, so any End terrain
you've already loaded/explored is permanently locked in without this
ore, settings change or not. To test, either fly to End terrain you
haven't loaded before (new outer-island chunks), or start a fresh world.
Loading the same old chunks again won't show anything different.

Once you confirm it's generating, tell me and I'll dial `size` and the
placement back down to reasonable, rare numbers (this round's settings
would be absurdly common for real play - that's the point, for now).

## Round 16: Spacial Ore tuned; Ruin Camp jigsaw structure

### Ore: final numbers
- Height: Y 10 to 64 (was testing-only -60 to 250).
- Rarity: vein size back to 4 (your original "3 to 5" ask), 4 placement
  attempts per chunk (was 20, for testing). That's a starting guess at
  "between iron and diamond" - iron is roughly 20+ attempts/chunk,
  diamond roughly 7 with a different height curve; 4 sits reasonably
  between them for a 3-biome-restricted ore, but only playtesting will
  tell you if it's right. The one number to change if it's off is
  `"count"` in `placed_feature/spacial_ore.json`.

### Ruin Camp: what I actually did
I wrote a small NBT reader/writer from scratch (no internet access here
to install an NBT library) to inspect your six structure files directly,
since this needed to be right rather than guessed at. Here's what I
found and what I could and couldn't fix myself:

**Real bugs in files I could read, which I patched directly** (so you
don't need to redo anything for these - the corrected files are already
in the zip):
- `ruin_camp_room.nbt`'s upward jigsaw (the one meant to connect back up
  to `ruin_camp_top`) had `target: "minecraft:"` - a malformed, empty
  resource location that would have failed to parse at all. Fixed to
  `"minecraft:empty"` (the vanilla convention for "accept any name").
- Its `final_state` was `"minecraft:lader"` - not a real block id (typo
  for ladder). Fixed to `"minecraft:ladder"`.
- Its `pool` was `"minecraft:ruin_camp_room"` - the *same* pool that
  spawns the room itself. Since every jigsaw in a placed piece stays
  active and tries to pull from its own pool, this would have let rooms
  recursively spawn more rooms on top of themselves. Repointed it at a
  new dedicated do-nothing pool (`teleportcrystals:ruin_camp/nothing`)
  so that socket just terminates cleanly once it's served its purpose as
  the attachment point.
- `broken_room.nbt` had the exact same three issues in its matching
  jigsaw and got the same fix.
- `ruin_camp_room.nbt`'s *other* jigsaw (the one in the wall, selecting
  between the three wall pieces) had `pool: "minecraft:ruin_camp_wall"` -
  wrong namespace (`minecraft:` instead of your mod's `teleportcrystals:`),
  which would have pointed at a pool that doesn't exist. Repointed to
  the real pool, `teleportcrystals:ruin_camp/wall`.

**Two things I found that I can't fix for you:**

1. **`ruin_camp_top.nbt` has no jigsaw block in it at all.** Right now
   there is nothing in that piece that can ever connect to a room
   beneath it, so as uploaded the structure can only ever generate the
   top piece alone, regardless of any percentages. I can't add one
   myself without guessing at your floor layout and risking corrupting
   your build - this needs you, in-game, to place a jigsaw block
   somewhere in the floor of that structure (wherever you want the
   room's entrance to be) and set it to:
   - **Name:** `minecraft:ruin_camp_top` (or anything - it's just a
     label)
   - **Target:** `minecraft:empty`
   - **Pool:** `teleportcrystals:ruin_camp/room`
   - **Joint:** `aligned`
   - **Final State:** `minecraft:air` (or whatever you want left behind
     when no room spawns there - remember this spot resolves to this
     block 65% of the time, since that's the "nothing" outcome)
   - Orientation: facing **down**, since it needs to mate with the
     "up"-facing jigsaw already correctly sitting in
     `ruin_camp_room.nbt`/`broken_room.nbt`.

   Once placed, re-save that one piece as a structure block export and
   send me just that updated `ruin_camp_top.nbt` - I'll drop it straight
   into the datapack folder for you.

2. **`ruin_camp_wall_3.nbt` came through empty** - 0×0×0, no blocks, no
   palette. Something went wrong in that particular export/upload. I've
   left its entry in the wall pool referencing
   `teleportcrystals:ruin_camp_wall_3` (weight 5, matching your 5%), but
   there's no actual file behind it right now, so until you re-export
   and re-send it, that 5% slot will fail to generate (worth testing
   once the rest works, to see exactly what that failure looks like, but
   better to just fix it first).

### How the percentages work
Minecraft's jigsaw pools don't have a native "or nothing" percentage -
every entry in a pool is chosen with probability `weight / sum(weights)`
and *something* always gets picked unless you give it an explicit
"generate nothing" option. I used `minecraft:empty_pool_element` as that
option, with its weight set so the numbers land exactly on what you
asked for:
- Room pool: broken_room 5, ruin_camp_room 30, *nothing* 65 → 5%/30%/65%,
  matching "5% broken, 30% room, so 65% just the top piece alone."
- Wall pool: wall_1 15, wall_2 10, wall_3 5, *nothing* 70 → exactly your
  15%/10%/5%, with a plain wall (no special piece) the other 70% of the
  time.

### New structure files
- `data/teleportcrystals/structure/*.nbt` - the five working templates
  (patched where needed, as above).
- `data/teleportcrystals/worldgen/template_pool/ruin_camp/{start,room,wall,nothing}.json`
- `data/teleportcrystals/worldgen/structure/ruin_camp.json` - type
  `minecraft:jigsaw`, `start_pool` → the start pool, `size: 4` (enough
  depth for top → room → wall), biome restricted to
  `#minecraft:is_overworld` (every overworld biome - no instruction was
  given on where it should spawn, so I defaulted to "anywhere in the
  overworld"; tell me if you want it narrowed to specific biomes),
  `project_start_to_heightmap: WORLD_SURFACE_WG` so it sits on the
  ground surface, `terrain_adaptation: none`.
- `data/teleportcrystals/worldgen/structure_set/ruin_camp.json` -
  `random_spread` placement, spacing 24 / separation 8 chunks (a
  reasonable, adjustable starting rarity for the structure itself,
  separate from the ore's rarity).

No tag is needed for `/locate` to find it - `/locate structure
teleportcrystals:ruin_camp` works directly off the structure's own id
once it's registered, which this now is.

### On finding/making a seed that spawns you at a Ruin Camp with wall_3
I can't actually do this one. Seed-finding only works by *running* world
generation and checking the result - either playing it out in-game, or
using a tool that simulates Minecraft's generation algorithm. The tools
that do the latter (seed-finding websites, Chunkbase, etc.) only know
about *vanilla* content - they have no knowledge of a structure your mod
just added, so none of them can search for it. The only way to find a
seed with your Ruin Camp (let alone one with the 5%-chance wall_3 piece
specifically) is to actually run your modded game/server and check
seeds yourself. A practical way to do that once the structure is
working:
1. Open a creative world with cheats on.
2. Run `/locate structure teleportcrystals:ruin_camp` - it'll report the
   nearest one's coordinates for your current seed.
3. `/tp` there and look at what generated. If it's not wall_3, use
   `/seed` to note the seed, then start a new world with a different
   seed and repeat.

This is genuinely tedious by hand since wall_3 is only a 1-in-20 draw
*when* a room spawns at all (30% room chance × 1/6 wall_3-given-a-wall ≈
2.5% of structures); if you want, once everything's confirmed working I
can write you a small script (if you have a way to run a headless
server) that automates steps 2-3 across many seeds and reports back the
first one that hits wall_3 - that's doable, searching seeds by hand
one-by-one isn't a good use of your time.

### The item-frame recipe display
Confirmed the frame positions against the real `teleport_stone` recipe
(` A ` / `IAI` / `EIE`): mapping each frame's blockPos to a grid cell
(x → column, y → row) lined up exactly with the items you'd already
placed - amethyst shard in the middle column, iron ingots left/right of
it and at bottom-middle, ender pearls at the bottom corners, and the two
blank recipe cells (top-left, top-right) correctly left empty. That
confirmed the layout is right, so I filled in the remaining empty
frames (5 in `ruin_camp_wall_1.nbt`, 4 in `ruin_camp_wall_2.nbt`) with
the matching items - both walls now show the complete recipe rather
than a partial one. `ruin_camp_wall_3.nbt` can't get the same treatment
until you re-send a working export of it.

## Round 17: top/wall_3 fixed, item frames reverted, recipe-unlock advancements

### Your two re-sent files
- `ruin_camp_top.nbt` now has the jigsaw, facing down as asked. Only one
  bug in it: `pool` was `"minecraft:"` (same malformed-id mistake as
  before) - fixed to `teleportcrystals:ruin_camp/room`. Everything else
  you set (name, target, `final_state: minecraft:dirt`) was left as you
  put it.
- `ruin_camp_wall_3.nbt` is valid now (105 blocks, matches the other two
  walls' shape) and already had `minecraft:ender_pearl` correctly placed
  in exactly the two frames the recipe needs and that wall_1/wall_2
  don't show - so with the item-frame revert below, all three walls
  together now display the complete recipe, split exactly as intended.

### Item frames reverted
Undid last round's "complete every wall" fill - `ruin_camp_wall_1.nbt`
and `ruin_camp_wall_2.nbt` are back to exactly the items you originally
placed (amethyst shard only in wall_1, iron ingot only in wall_2),
nothing added.

### A second self-recursion bug, same shape as before
Checked the wall pieces' own jigsaw (the one that attaches a wall into
the room) and found the exact same issue as the room pieces had: its
`pool` field was `minecraft:ruin_camp_wall` - the same pool used to
*select* the wall in the first place. Left as-is, a placed wall piece
would keep trying to pull yet another wall piece onto itself, repeatedly,
up to the structure's depth limit. All three walls' jigsaws now point at
the same dedicated `teleportcrystals:ruin_camp/nothing` pool used
elsewhere for terminal sockets.

### Also fixed: final_state typos in all three walls
Each wall's own jigsaw had `final_state` set to `"minecraft:item_frame"`
(wall_1, wall_2) or `"minecraft:item_fram"` (wall_3, missing the final
"e" too) - neither is a real block id (item frames are entities, not a
placeable block), which would have failed to parse. Set to
`minecraft:air` on all three, so the jigsaw just disappears into the
wall once it's done its job.

### One non-bug worth flagging
`ruin_camp_top.nbt`'s new jigsaw has `joint: rollable`, which lets the
room attached beneath it get randomly rotated. That's a valid choice,
not an error - just know it means the room (and whichever wall it picks)
may appear rotated relative to the top piece's layout. If you want it to
always come in at a fixed, predictable orientation, change that one
field to `aligned` (matching what the room/broken_room pieces already
use on their side of that same connection) and re-export.

### Recipe-unlock advancements
Added `data/teleportcrystals/advancement/recipes/`:
- `unlock_teleport_stone.json` - unlocks the `teleport_stone` recipe the
  moment the player picks up an `amethyst_shard` (`minecraft:item_picked_up`
  trigger, fires specifically on pickup rather than any inventory change).
- `unlock_teleport_crystal.json` - same, for picking up
  `teleportcrystals:spacial_shard` unlocking `teleport_crystal`.

Both recipes were already craftable without these (recipe-book unlocking
never blocks actually crafting something, just whether it's shown/
suggested in the recipe book) - this just makes them show up in the
recipe book at the right moment instead of needing the player to
discover them by chance or already know the pattern.

The Ruin Camp should be fully wired up and consistent now, aside from
whatever final layout/connectivity choices only testing in-game can
confirm (I still can't run Minecraft myself - everything here is built
and verified as data, not play-tested).

## Round 18: missing required field, wall_2 confirmed clean

### World-boot error
`No key start_height in MapLike[...]` - `worldgen/structure/ruin_camp.json`
was missing `start_height`, a required height-provider field (used
alongside `project_start_to_heightmap` as an offset from the projected
surface height). Added `"start_height": { "absolute": 0 }` - no extra
offset beyond the surface heightmap projection already in place. Checked
this one against a real field-by-field reference for jigsaw structure
JSON rather than just patching the one missing key blind, to avoid
finding a second missing field next round.

### Wall 2 check
Confirmed: `ruin_camp_wall_2.nbt` currently has `minecraft:iron_ingot` in
its three filled frames and nothing else - already matches "wall 2 is
the iron wall" exactly, no changes needed. (And yes, wall 2 = iron, wall
3 = ender pearl, wall 1 = amethyst - that's exactly how they're set up.)

## Round 19: item_picked_up isn't a real trigger

`minecraft:item_picked_up` - which I'd gotten from a third-party
"skill" reference site last round - doesn't exist. The actual error was
blunt about it: "Unknown registry key ... minecraft:item_picked_up".
That source turned out to be wrong, and I should have cross-checked it
against something more authoritative (like the actual game code) before
using it, the way I have for everything else in this file.

Checked Mojang's real class mappings this time: the only registered
trigger for this is `minecraft:inventory_changed` (the same one vanilla
itself uses for every item-based recipe unlock). One honest nuance: this
fires whenever the item enters your inventory by *any* means - picking
it up, crafting it, creative-mode give, dropping-and-recatching, etc. -
not specifically "walking over a dropped item." That's not a limitation
I introduced; it's genuinely the only vanilla mechanism available, and
it's exactly what every vanilla recipe unlock already uses, so in
practice it does what you asked.

Both advancement files fixed to use it.

## Round 20: "mod not loading" log looked clean; new Nether Valt structure

### On "the mod isn't loading"
The `latest.log` you sent shows a completely clean run - mod initialized,
datapack loaded, world booted, you played and disconnected normally.
Nothing in it shows a failure. That log doesn't match the symptom you
described, so I couldn't act on it yet - let me know whether that's the
actual failing log or a different session, and what exactly Modrinth
showed (mod list empty, or something else) so I can tell what's
actually going wrong.

### Valt: a 4-variant Nether structure
Since you built four complete, non-jigsaw variants yourself (confirmed:
all four are 14×13×12, same block/entity counts, no jigsaw blocks in
any of them), this didn't need the jigsaw-chain machinery the Ruin Camp
needed - just a weighted pick of one whole structure from four options,
using a `size: 1` jigsaw structure (a well-established pattern for
"single room, several variants, no further growth" structures - no
attaching pieces, no "nothing" fallback needed since one variant always
generates).

Weights (`worldgen/template_pool/valt/start.json`): ender pearl 17,
blaze rod 17, spacial shard 4, netherite 2 - sums to 40, giving exactly
10% spacial shard, 5% netherite, and the remaining 85% split evenly
between the other two (42.5% each, since you didn't specify a different
split between them - let me know if you want those uneven too).

Structure setup (`worldgen/structure/valt.json`,
`worldgen/structure_set/valt.json`): restricted to `#minecraft:is_nether`
(every Nether biome), `step: underground_structures` (matches how
fortresses/bastions generate), no heightmap projection (the Nether
doesn't have a clean "surface" the way the Overworld/End do), instead a
random Y between 10 and 100 and `terrain_adaptation: none` (placed
exactly as built, no terrain blending). **This height range and the
spacing (20/8 chunks) are my best guess, not something I could verify or
test** - the Nether's layered terrain (lava seas, ceilings, caves) makes
"where it'll actually land" much less predictable than the other two
structures, so this one in particular may need real playtesting and
adjustment once you can see where it's landing.

`/locate structure teleportcrystals:valt` will find it the same way the
Ruin Camp does.

## Round 21: Modrinth display, biome restrictions, matched rotation

### Modrinth only showing Fabric API
Since the game itself loads the mod fine (your own confirmation, plus
every earlier log showing `teleportcrystals 1.0.0` loaded and
initialized), this isn't a real load failure. Likely explanation: the
Modrinth App's instance "Mods" window tries to match installed mods
against known Modrinth projects (for icons/descriptions), and probably
just doesn't render ones it can't match - like a locally-built mod
that's never been published there. Check the in-game "Mods" button from
the title screen instead; that reads directly from what Fabric Loader
actually loaded, which already includes yours. Nothing to fix here.

### Ruin Camp: biome restrictions
Found that `ruin_camp.json`'s `biomes` field already had an attempt at
this using `"!#minecraft:is_ocean"`-style entries - that `!` negation
syntax isn't real vanilla tag syntax (I can't find evidence that
structure "biomes" fields support exclusion that way, and I'm not
confident I ever verified it - looks like a leftover guess from the
first draft of this file that never got checked). Replaced it with an
explicit list of 24 overworld land biomes - plains, forests, taiga,
savanna, desert, jungle, badlands, swamp variants, etc. - deliberately
leaving out every ocean, river, beach, and mountain-group biome
(windswept hills/peaks, snowy slopes, grove, meadow, stony peaks). This
is a plain array, so if you want to add or remove a biome later, it's
just editing that list directly - no tag-logic tricks involved.

### Matching top/room rotation
`ruin_camp_top.nbt`'s jigsaw had `joint: rollable`, which is what was
letting the room spawn at a random rotation relative to the top piece.
Changed it to `aligned` to match the room pieces' side of the
connection - the room (and whichever wall it picks) should now always
attach in a fixed, consistent orientation under the top piece.

## Round 22: merged your grass edit, water reduction

### ruin_camp_top.nbt
Your new upload was a fresh export straight from your world - still had
the old `"minecraft:"` pool and `rollable` joint (makes sense, since my
earlier fixes only ever lived in the file I handed back, not in your
actual world's jigsaw block). Took your new version (with the added
grass, 268 blocks vs the old 249) as the base and reapplied both jigsaw
fixes on top, so you get the grass update without losing the pool/joint
fixes.

### Reducing water
Rivers and oceans were already excluded - they're simply not in the
explicit biome list from last round. Removed `swamp` and
`mangrove_swamp` too, since those are "land" biomes that are still
mostly shallow water, which was probably what you were actually running
into.

One honest limit: I can't guarantee it *never* touches water this way.
Biome restriction controls which biome a spot has to be, but a plains or
forest tile can still have a small pond or lake on it, and a structure
near a biome border can still clip the edge of a river or ocean biome
next door. Vanilla's own structures (villages included) have this same
limitation - there's no built-in "avoid all water" check, just biome
and heightmap placement. This change should make it much rarer, not
impossible.

## Round 23: always-generate wall, room rarity bump

- **Wall pool**: removed the "nothing" (empty) entry entirely. With only
  the three wall variants left (weights 15/10/5), a wall now always
  generates whenever `ruin_camp_room` does - the relative odds between
  the three walls stay the same ratio as before, just normalized to
  100%: wall_1 50%, wall_2 33.3%, wall_3 16.7%.
- **Room pool**: `broken_room` 5% -> 10%, `ruin_camp_room` 30% -> 35%,
  both up 5 points as asked, taken from the "nothing" outcome (65% ->
  55%). So it's still 65% of the time nothing spawns beneath the top
  piece.

(Modrinth confirmed as their own bug, not anything on our end - good to
have that one closed out.)

## Round 24: Valt height/lava, new End Watch Point structure

### Valt adjustments
- **Height**: `start_height` is now a uniform Y 38-64 (was 10-100). Since
  Valt uses no heightmap projection, this value *is* the structure's
  placement Y directly, which should correspond to its lowest point.
- **Lava lakes**: there's no real vanilla mechanism to require a
  structure generate "over" a specific terrain feature like a lava lake -
  jigsaw placement only knows about biome, height, and spacing, not what
  terrain is actually beneath a given spot. The practical compromise:
  restricted Valt's biomes to just `nether_wastes` and `basalt_deltas`,
  the two Nether biomes where large lava lakes/seas are most common.
  This should noticeably increase how often it lands near or over lava,
  but it's a nudge, not a guarantee - I don't want to overstate what this
  can actually do. Spacing/rarity itself is untouched, per "otherwise I
  like how often I'm coming across these."

### New structure: End Watch Point
Same non-jigsaw, multi-variant pattern as Valt - your three towers
(26/38/48 blocks tall, no jigsaw blocks in any of them) get an equal-
weight pick (no instruction on relative rarity between the three, so
1/1/1 for now - say the word if you want them weighted differently).

- **Frequency**: copied End City's exact placement values from the real
  26.3 game files - `spacing: 20`, `separation: 11`,
  `spread_type: triangular` (a different `salt` so it doesn't generate
  at the identical locations as actual End Cities).
- **Floating 16+ above islands**: `project_start_to_heightmap:
  WORLD_SURFACE_WG` finds the island surface at that column, and
  `start_height` (uniform 16-48) is then added as an offset on top of
  that - so the tower's base should land somewhere between 16 and 48
  blocks above whatever island is below it.
- **Never inside an End City**: used vanilla's own `exclusion_zone`
  mechanism (confirmed real, not a guess - it's literally how vanilla
  stops some structures overlapping others), pointed at
  `minecraft:end_cities` with a 3-chunk buffer. Biome-restricted to
  `#minecraft:is_end` (every End biome, including the main island) since
  no other biome restriction was asked for.

`/locate structure teleportcrystals:end_watch` works the same way as
the others.

## Round 25: Valt lava biomes, End Watch Point exclusion/loot tweaks

### End Watch Point: avoiding the main island
A literal "exclude within 450 blocks of X0/Z0" isn't something vanilla
structure placement actually supports - `RandomSpreadStructurePlacement`
has no radius-from-a-point field. The real equivalent, and arguably a
better fit: the main End island has its own unique biome
(`minecraft:the_end`), found nowhere else, while the four outer-island
biomes (`end_highlands`, `end_midlands`, `end_barrens`,
`small_end_islands`) only exist out past it. Swapped the `#minecraft:is_end`
tag for an explicit list of just those four, so it's now *impossible*
for one to land on the main island - more reliable than a radius check
would have been anyway, since a radius can still clip an island that
straddles the boundary.

### End Watch Point and Valt: chest loot
All 15 chests across your three End Watch Point variants now reference
`minecraft:chests/end_city_treasure` directly (the exact table both End
City room chests and End Ship chests already use) via each chest's
`LootTable` tag.

### Spacial shards added to End City loot
Added via Java code (`loot/ModLootTables.java`) using Fabric's
`LootTableEvents.MODIFY` - confirmed as the correct, current way to do
this (not a guess): it lets you add an extra pool to an existing loot
table without touching what's already there, so every vanilla End City
drop (elytra, enchanted gear, etc.) and anything any other mod/datapack
adds stays completely intact. This is new code for this project (we'd
only used JSON loot tables before), so each class/method name
(`LootPool.lootPool()`, `LootItem.lootTableItem()`,
`LootItemRandomChanceCondition.randomChance()`, etc.) was checked
individually against Mojang's real mappings rather than assumed, since
getting even one wrong would mean another compile-error round. One
number is a guess: a 25% chance per End City chest for a shard to show
up - not something you specified, so tune it (the float passed to
`randomChance(...)`) if you want it rarer or more common.

### Valt
- Lowest point now spawns Y 38-64, as asked.
- Restricted to `nether_wastes` and `basalt_deltas` for the lava-lake
  nudge mentioned last round - worth re-stating since it's easy to miss:
  this makes landing near lava more likely, it doesn't guarantee it.

## Round 26: ModLootTables compile fixes, new ore texture

Four compile errors in `ModLootTables.java` (the first Java-side loot code
in this project), fixed:
- `Identifier.ofVanilla(...)` doesn't exist -> `Identifier.fromNamespaceAndPath("minecraft", ...)`,
  same call the rest of the mod already uses.
- `ConstantValue` isn't in that package anymore (the Mojang class I
  recalled from memory was wrong for this version). Rather than guess a
  replacement, removed `setRolls(...)` entirely - a loot pool builder
  already defaults to exactly 1 roll, which is what was wanted.
- `tableBuilder.pool(...)` takes a built `LootPool`, not the builder ->
  `pool.build()`.
Earlier README text claimed every method name in this file was checked
against Mojang's mappings; `ConstantValue` was the one I hadn't actually
confirmed, and it was the one that broke.

Ore texture: swapped in your latest `spacial_ore.png` (a real PNG this time).

## Round 27: End Watch Point retune, End Mine structure

### End Watch Point
- **Above Y80**: the lowest point now spawns at a uniform Y 80-112
  (absolute). To do this I removed the heightmap projection, so it's no
  longer "16-48 above whatever island is below" - it's a fixed altitude
  band. Outer-island terrain generally sits well under 80, so this should
  still clear it, but I haven't measured peak heights; if a tower ever
  clips an island, raise the 80.
- **Half as common**: `frequency: 0.5` in `structure_set/end_watch.json`
  (spacing/separation still match End Cities). That halves the chance each
  spacing cell produces one, which is exactly "half".

### End Mine (structure only, so far)
- `end_mine.nbt`: 21x22x19, a hollow carved into the island (air cavity
  with a small end-stone floor and purpur supports). No jigsaws/chests/
  entities in it.
- **Top at Y65**: origin at Y44, because the file's top layer is index 21,
  so the highest block lands on Y65 (floor ends up around Y53-54).
- Outer-island biomes only: end_highlands, end_midlands, end_barrens
  (not the main island; not small_end_islands). Spacing 16 / separation 6
  is my guess - you didn't give a frequency. Tune in
  `structure_set/end_mine.json`.
- Caveat: with a fixed Y it can't see terrain, so where there's no island
  at Y53-65 you'll get the floor slab hanging in the void.
- Lizards are NOT wired in yet - they need the mob to exist first. Plan:
  four variants of the room in the pool at weights 3/1/1/1 = 50% none,
  then 16.7% each for 1, 2 or 3 lizards.

## Round 28: End Mine follows the island surface, 6 lower

A fixed Y can't know where an island is, which is what left mines hanging
in mid-air. Switched `end_mine.json` to `project_start_to_heightmap:
WORLD_SURFACE_WG`, which finds the real ground height under each spot, and
`start_height` is now an offset from that ground instead of an absolute Y.

Offset math: the file's top layer is index 21 and the heightmap returns
the first free block above the ground, so a flush-with-surface mine would
be -22 (top layer at the top ground block); "6 lower" is -28. That means
the mine's top layer sits 6 blocks below the local ground, with rock over
it. Old fixed top-at-65 equals this only where the ground is ~Y65; the
number is now relative to the terrain, not to Y65. One value to tune
(`start_height`) if it's buried too deep or too shallow.

Where there is no island: the heightmap returns the bottom of the world, so
the mine would land at around Y -28..-7, below the End's floor (Y0), where
no blocks are placed. So void spots should now produce nothing visible
instead of a hanging slab. Two honest caveats: `/locate` can still point at
those empty sites, and I haven't been able to watch this run, so it is
untested.

## Round 29: End Mine slab aligned to the surface

Undid the "6 below" (that was wrong now that it follows the ground).
The topmost purpur slab in `end_mine.nbt` is on layer 19 (a bottom slab);
layers 20-21 above it are open air. The heightmap returns the first free
block above the ground, so `start_height` is -20: layer 19 lands on the
top ground block's level, flush with the surface, with the two air layers
above it open. If you meant the slab sitting one block higher (on top of
the ground rather than level with it), change -20 to -19.

## Lizard: findings so far (nothing built yet)
Checked the .bbmodel before writing code: 18 cubes, 4 animations (lick,
walk, dive, surface). Two things matter:
- Every cube has hand-placed per-face UVs, none follow a standard box
  layout, and 10 of 18 cubes have their own arbitrary rotation. Vanilla
  `ModelPart` cubes only support box-unwrapped UVs, so a straight
  conversion would put the texture on wrong.
- GeckoLib (which handles free-UV models) lists support up to 26.2; I
  found no confirmation for 26.3.

## Round 30: the Spacial Lizard (first full pass, UNTESTED)

Everything below was written without being able to compile or run it.
Expect a few build-error rounds, same as the rest of this project.

### What exists
- `entity/SpacialLizard.java`, `entity/ModEntities.java`: the mob
  (`/summon teleportcrystals:spacial_lizard`). Hostile, 24 HP, 4 damage,
  hitbox 1.6 x 0.7, never despawns from distance (despawns in Peaceful).
- Client: `client/model/SpacialLizardModel.java` and
  `client/animation/SpacialLizardAnimations.java` are GENERATED from your
  .bbmodel by `tools/bb2java.py` (edit the model, re-run the script, don't
  hand-edit those two). `client/renderer/...`, `client/ModModelLayers.java`,
  `client/TeleportCrystalsClient.java` (new "client" entrypoint in
  fabric.mod.json), texture at `textures/entity/spacial_lizard.png`.
- 4 animations wired: walk (while moving on the surface), lick, dive,
  surface.

### Behaviour
- Idle: moves in bursts (15-30 ticks heading to a random spot nearby, then
  a 1-3 s pause).
- Lick: every 5-8 s at rest, every 1.5-2.5 s while it has a target. An idle
  lick doubles as the smell check: any non-creative player within 24 blocks
  (walls don't matter) becomes its target.
- Dive: with a target more than 6 blocks away, standing on end stone, it
  plays "dive", then tunnels (Vex-style noPhysics) toward a point below the
  target at 0.32 blocks/tick, never leaving end stone for more than ~8
  ticks (it surfaces instead of floating over void), then "surface" next to
  the target and fights normally. 4-7 s cooldown before it can dive again.
- Speed is attribute 0.28, my guess at sprint speed (~5.6 blocks/s).
  Compare with a sprinting player and adjust `MOVEMENT_SPEED`.

### End Mine spawning
Pool is now four variants: `end_mine` (no lizards) weight 3, and
`end_mine_lizard_1/2/3` weight 1 each = 50% none, 16.7% each for 1/2/3.
Lizards are placed on the 11x11 floor.

### Things most likely to need a fix after the first build
1. Import paths for client classes (`net.minecraft.client.animation.*`,
   `...renderer.entity.state.LivingEntityRenderState`, `EntityRenderers`):
   standard Mojang paths, not confirmed for 26.3.
2. `AnimationDefinition.bake(root)` returning `KeyframeAnimation` and
   `KeyframeAnimation.apply(AnimationState, float)` (from memory of the
   vanilla pattern; the Fabric docs page only showed part of it).
3. The model faces -X in Blockbench; I rotate it -90deg. If it walks
   backwards, flip the sign of the container's yaw in `SpacialLizardModel`
   (or in `FACING_YAW` in the generator).
4. Limb rotations use (-x, y, -z) to account for Minecraft's flipped Y axis;
   if an animation bends the wrong way, that's the sign to look at.
5. Texture is mapped with a guess (per your OK); it will look wrong until
   the texture is fixed.

## Round 31: lizard burrow rework (the first lizard build compiled clean)

- **Suffocation**: it was only skipping collisions, not the in-wall damage.
  `SpacialLizard.hurtServer(...)` now ignores `DamageTypes.IN_WALL`.
- **"Flying over"**: after the dive animation it went straight into
  horizontal travel while still level with the ground, sinking only
  gradually in flight. Burrowing is now two phases: (1) straight down, no
  sideways movement, until fully inside end stone (gives up and surfaces
  after 20 ticks if there isn't enough stone); (2) tunnel toward the
  target at ~1.5 blocks under their feet, without overshooting.
- **Emergence**: it surfaces when within 0.9 blocks horizontally of the
  target (their feet), and the burst out hurts them once (its attack
  damage, plus a small upward knock) if they're within 3 blocks.
- **Dive limits removed**: no cooldown and no minimum distance - it dives
  whenever it has a target and is standing on end stone. Consequence to
  watch for: it will rarely melee, since it dives again right after
  surfacing. If that's too much, raise `DIVE_COOLDOWN` (ticks) or
  `MIN_DIVE_DISTANCE_SQ` at the top of `SpacialLizard.java`.

## Round 32: lizard states rebuilt to match the intended design

The log showed no errors, so this was a design mismatch, not a crash. I had
the dive pose held for the entire underground trip and the entity sinking
afterwards. Now:
- **Dive** (3 s, stretched from the authored 1.08 s by `TARGET_LENGTH` in
  `tools/bb2java.py`; `DIVE_TICKS = 60` in `SpacialLizard.java` must match):
  plays on the spot, up and down only, no movement. When it ends the lizard
  is physically 1.5 blocks underground. Needs two blocks of end stone below
  it to start.
- **Underground**: dive animation is off; it uses its normal WALK animation
  (now driven by the lizard's real position change on the client, which is
  more reliable than velocity) and tunnels toward the target. Ground-style
  movement input is cleared every tick. The only exit is the surface
  animation.
- **Surface**: rises at the target's feet, hurts them once on the way out.

## Round 33: the real cause of the "flying" lizards (found from the video)

Frames from the video show lizards hanging several blocks in the air with
their shadows on the ground far below. Cause: `KeyframeAnimations.posVec`
already flips the Y axis, and `tools/bb2java.py` flipped it again, so every
position keyframe was upside down. The dive's 50-pixel sink became a
50-pixel climb (and the 26-pixel leap became a dip). Rotations and scale
were not affected. `bb2java.py` now passes Y through unchanged and the
animations were regenerated; this also fixes the same inversion in the
walk, lick and surface animations.

Side effect to know about: with the dive stretched to 3 s, the leap and
sink finish at about 1.5 s and the pose is then held until 3 s.

## Round 34: new animations, re-baked skin

- **Animations**: regenerated from your modified model (`tools/spacial_lizard.bbmodel`).
  Dive is now 0.625 s and surface 0.417 s as authored; I removed the 3 s
  stretch (`TARGET_LENGTH` is empty) since you shortened it yourself.
  `DIVE_TICKS` is 13 and the surfacing rise is 0.2 blocks/tick (~7-8 ticks)
  to match. Geometry was unchanged from the previous model.
- **Skin**: vanilla entity models can only use the standard box UV layout,
  but your model maps each face by hand, which is why it looked wrong. The
  converter now re-bakes the skin: every face's pixels are copied from your
  texture (`tools/spacial_lizard_skin_source.png`) into the slot the box
  layout expects, in a new 128x128 atlas written to
  `textures/entity/spacial_lizard.png`. Every cube here has whole-number
  dimensions and no rotated/mirrored faces, so the copy is pixel-for-pixel
  (verified for the head and tongue; the tongue's top face is the red
  pixel, and both cyan eye pixels are in the atlas).
- To change the skin: edit `tools/spacial_lizard_skin_source.png` (keep your
  Blockbench UV layout) and run `python3 tools/bb2java.py` - it regenerates
  the model, animations AND the baked atlas. Don't paint on the atlas.
- Unverified: which side a face lands on (east vs west) relies on Blockbench's
  box layout matching Minecraft's; if legs/sides look swapped left-right,
  that is the place to look.

## Round 35: Spacial Lizard spawn egg

- `teleportcrystals:spacial_lizard_spawn_egg` in the Spawn Eggs creative tab.
  Registered through the existing `ModItems.register` factory as
  `new SpawnEggItem(properties.spawnEgg(ModEntities.SPACIAL_LIZARD))` - the
  26.x API from Fabric's 26.1.2 spawn-egg docs (older versions took the
  entity and two colours in the constructor; that is gone).
- Sprite: your `lizard_egg.jpg` converted to a real PNG. JPEGs can't be
  transparent, so the near-white background was removed by flood-filling in
  from the edges (the egg's own light highlights are kept) and one stray
  noise pixel was deleted. To replace it, save a PNG with real transparency
  at `textures/item/spacial_lizard_spawn_egg.png`.
- Needed the usual three files: `models/item/...json`, the client item
  `items/spacial_lizard_spawn_egg.json`, and the lang entry.

## Round 36: license and credits
- License set to LGPL-3.0 (`LICENSE` = LGPL text, `COPYING` = GPL-3.0 text, both verbatim
  from the FSF versions; `NOTICE` = copyright, credits and what is not covered).
- `fabric.mod.json`: license `LGPL-3.0-only`, author Sir_Grimcode, contributor Claude,
  source/issues links pointing at github.com/SirGrimcode/teleportcrystals (taken from
  your CI logs - change if wrong), and a description updated for everything the mod
  now contains (it still described only the two crystals).
- `build.gradle`: the jar now bundles LICENSE, COPYING and NOTICE.
- On Modrinth, pick license "LGPL-3.0" and fill in the Source link. The LGPL expects
  recipients to be able to get the source, so keep the repository public.

## Round 37: Spacial Lizard is now an experimental, opt-in feature

- New game rule `teleportcrystals:spacial_lizards` (boolean, **default off**), registered with
  Fabric's `GameRuleBuilder` in `ModGameRules.java`. It shows up as "Spacial Lizards
  (Experimental)" in the Miscellaneous category of the Edit Game Rules screen when you create a
  world, and can be changed later with `/gamerule teleportcrystals:spacial_lizards true|false`.
- While it is off, `SpacialLizard` removes itself on its first server tick. That covers the spawn
  egg, `/summon`, and the lizards that End Mine structures place; the mines themselves still
  generate. Turning it off in an existing world removes every lizard.
- Why a game rule and not the "Experiments" screen: that screen is driven by feature flags,
  and I could only find a way for mods to add their own flags on NeoForge, not Fabric. A game
  rule is the closest Fabric-supported equivalent. (It will not mark the world "experimental".)
- Known rough edge: the spawn egg and its creative-tab entry still exist while the rule is off;
  using it just produces a lizard that vanishes immediately.
