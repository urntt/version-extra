# Behavior of the content

How the content behaves in Minecraft 26.4.1, how this mod reproduces it in 1.8.9, where the two cannot be the same, and what the tests measure. Everything about the game was read in the decompiled code of the versions themselves. Names of 1.8.9 are MCP's (`stable_22`), those of 26.4.1 Mojang's.

What the content looks and sounds like comes from 26.4.1's files (see "Newer Sounds and Textures" in `README.md`), and until they are there from the mod's own drawings and similar sounds of 1.8.9 (`sounds.json`).

Forge keeps no statistics of mods' items in 1.8.9, so how often the content was crafted, used, and broken is not counted.

## Cooldowns

- **26.4.1** (`ItemCooldowns`): an item that has a cooldown cannot be used by its player until it is over, and a white shade over the item shows how much is left.
- **Here.** `cooldown/Cooldowns` counts on both sides, the server tells the player (`CooldownMessage`), and `client/item/CooldownOverlay` draws the shade over the hotbar and in containers.

## Shield

- **26.4.1** (`Items.SHIELD`, `BlocksAttacks`, `LivingEntity.applyItemBlocking`):
  - It lasts for 336 damage, is made of six planks and an iron ingot, and planks repair it. Crafted with a banner, it takes on the banner's color and patterns, unless it already has patterns.
  - Once it has been up for 5 ticks, it blocks all damage from within 90 degrees of where the head looks, measured without the height. It does not block damage that goes through armor, or that of anvils, cacti, fire, lava, and lightning.
  - Damage of 3 and more wears it by 1 plus the damage, rounded down. An axe in the attacker's hand keeps the player from raising it for 5 seconds.
  - A blocked hit neither hurts nor pushes the player, and does push the attacker. Blocked arrows bounce off, and burning ones do not set the player on fire. The skulls of a wither leave no effect.
- **Here.** `shield/ShieldBlocking` decides, called by the mixins in `mixin/combat`. 1.8.9 lets an attacker know less about the damage than 26.4.1, so `ExplosionOriginMixin` tells where an explosion was. The arms and the places in the hand, the interface, frames, and on the ground are those of 26.4.1's model files, turned into 1.8.9's frames (`client/shield/ShieldPlaces`).
- **Different.** 1.8.9 has 16 banner colors of its own, which the shield follows. There are no statistics for the damage that was blocked. The patterns whose textures 26.4.1 has are used; until they are there, 1.8.9's banner patterns are cut out for the front of the shield.
- **Measured.** The ticks from which the shield blocks, the angles, every kind of damage above, the wear for damage of 2.9, 3, and 10, the axe, arrows, explosions, skulls, and breaking. The places of the model agree with 26.4.1's transforms within 0.0001 blocks.

## Elytra

- **26.4.1** (`Items.ELYTRA`, `LivingEntity.travelFallFlying`, `Player.tryToStartFallFlying`, `LocalPlayer.aiStep`):
  - It is worn on the chest and lasts for 432 damage, one for every 20 ticks of gliding. At the last point it neither breaks nor carries anyone. Two of them repair each other, and phantom membranes do.
  - Pressing jump in the air spreads the wings, unless the player is in water, rides, flies, levitates, or is on a ladder. The ground, water, riding, creative flight, levitation, and ladders end the flight, vines do not.
  - In every tick, the flight takes a quarter of gravity's pull off at a level view, turns falling into speed ahead, turns speed into height while looking up, and turns the movement towards the view. Then it slows down by 1 % sideways and 2 % upwards.
  - Flying into a wall hurts by ten times the speed that was lost, minus 3. While the player falls slower than 0.5 blocks per tick, the fall distance is at most 1.
  - Gliding players are 0.6 blocks high, with the eyes at 0.4. They may move faster before the server calls it wrong: 300 instead of 100 for the square of the distance in a tick.
  - They may not get into a block by more than 0.00001 blocks. 1.8.9 allows 0.0625, which slow gliding stays below in a chunk that has not arrived yet.
  - The body lies down within 10 ticks and leans towards where it moves, the head looks ahead, the arms and legs swing less the faster the player is, and the wings spread. The wings show the player's cape, if they have one.
- **Here.** `glide/Gliding` moves the player on the side that controls them, and `glide/GlideState` keeps what belongs to the flight. The game's flag 7, which 1.8.9 does not use, tells everyone who glides. The client asks for the start with `StartGlideMessage`, and the server answers a start that it does not allow by ending the flight. Using an elytra swaps it with what is worn, unless that has the Curse of Binding of urntt/version-forge.
- **Different.** There are no phantom membranes, and no texture of its own for a player's wings, since 1.8.9's skins cannot have one; a cape is shown. There is no statistic for the distance. Small movements stop at 1.8.9's cutoff of 0.005, or at the one that version-forge's Velocity Cutoff is set to. Without version-forge, the camera goes to the lower eyes at once. Villager zombies show no wings.
- **Measured.** Four flights of 40 ticks (level, diving, climbing, and turning) end within 0.005 blocks of where the formulas of 26.4.1 lead, calculated apart from the mod. The angles of the wings after 1, 5, and 30 ticks and the corners of both wings are those that 26.4.1's own classes give.

### Rockets

- **26.4.1** (`FireworkRocketItem`, `FireworkRocketEntity`): used by a gliding player, a rocket pulls them along for as long as it burns: in every tick, the speed gets a tenth of the view's direction, and half of what is missing to one and a half of it. Rockets do not start from blocks then. A rocket with stars hurts everyone within 5 blocks when it explodes, by 5 and 2 for each star, less with the distance, and the player it is attached to in full. It explodes early where it meets an entity, or with stars also a block.
- **Here.** `glide/GlideRocket` is an entity of the mod's own that every client knows, since 1.8.9's rockets have no owner. It is not drawn, like 26.4.1's in the hand of its own player.
- **Different.** A rocket disappears if the world is saved and loaded before it burned out. 26.4.1 drops the leads that the player holds, 1.8.9's mobs keep them.
- **Measured.** The speed that a rocket gives at a pitch of -20 degrees, 0.6098 up and 1.5628 ahead; the ticks it burns; the damage with 0, 1, and 3 stars, near, far, and behind a wall.

## Totem of Undying

- **26.4.1** (`LivingEntity.checkTotemDeathProtection`, `DeathProtection.TOTEM_OF_UNDYING`): when a hit would kill someone who holds a totem, the main hand's or else the offhand's is used up. The holder has 1 health left, loses all effects, and gets Regeneration II for 45 seconds, Absorption II for 5, and Fire Resistance for 40. It does not help against damage that also kills in creative mode, such as the void.
- For 30 ticks, green and yellow sparks come from the holder, who hears a sound, and players see their own totem come close and turn for 40 ticks (`ScreenEffectRenderer.renderItemActivationAnimation`).
- **Here.** `totem/Totem`, at the point where 1.8.9 looks up the sound of dying. The server tells everyone who sees the holder with `TotemMessage`.
- **Different.** The sparks use the frames of 1.8.9's fireworks.
- **Measured.** The effects and their durations; mobs, the void, and a totem on the head; the number, colors, and movement of the sparks; and where the totem is drawn at four points of its way, within 0.001 blocks.

## Grindstone

- **26.4.1** (`GrindstoneBlock`, `GrindstoneMenu`):
  - It hangs from the ceiling, stands on the floor, or is mounted on a wall, facing the player. It needs nothing to hold on to.
  - One enchanted item loses its enchantments, and an enchanted book becomes a book. Curses stay.
  - Two items of the same kind become one, which lasts for what is left of both and 5 % of a new one. The higher level of each enchantment counts, though only curses are left. Two equal things that do not wear off but stack, such as books, become a stack of two.
  - What an anvil would ask for more each time starts anew: at 1, 3, 7, … for as many curses as are left, otherwise at nothing.
  - The least enchanting levels that the lost enchantments need are added up. Between half of that, rounded up, and nearly all of it comes out as experience.
- **Here.** `grindstone/Grinding` has the rules and `ContainerGrindstone` the window. The curses are version-forge's, found by the names that both games give them.
- **Different.** The outline is one box around all parts, as 1.8.9 draws it around stairs; what one bumps into and aims at has the parts. Nothing counts how often it was used.
- **Measured.** The shape in all twelve positions, as checksums that 26.4.1's own classes gave; where it ends up when placed; every rule above; the experience for a sword with known enchantments (17 to 33); each kind of click in the window; and what is given back when the window closes.

## Smithing Table

- **26.4.1** (`SmithingMenu`, `SmithingScreen`, `SmithingTransformRecipe`, `SmithingTrimRecipe`):
  - A template, a piece of equipment, and a material give the result. One of each is used up. All that belongs to the equipment stays: wear, enchantments, name, and trim.
  - Empty slots show in turn what could go there, for 30 ticks each, and tell it to the mouse. The arrow is crossed out when three things do not fit together.
  - An armor stand wears the result.
- **Here.** `smithing/SmithingRecipes` and `ContainerSmithing`, with `client/gui/SmithingScreen` and `ResultStand`.
- **Different.** The hints leave out spears and nautilus armor. What is no armor is in the stand's right hand, since 1.8.9's have no left one. Six templates cannot be copied, because 1.8.9 lacks the block for it: bolt, flow, silence, snout, spire, and ward.
- **Measured.** All upgrades, trims, what does not fit, the things that stay, the hints and their pictures over time, the armor stand, a click that takes everything and those that fill the table, and which templates can be copied.

## Netherite

- **26.4.1** (`ToolMaterial.NETHERITE`, `ArmorMaterials.NETHERITE`, `Items`):
  - Tools last for 2031 uses, dig with a speed of 9, and hurt by one more than those of diamond. Armor has the points of diamond's, a toughness of 3 for each piece, lasts longer (407 for a helmet), and takes 10 % off a push for each piece, also for horses.
  - Dropped netherite, scrap, and debris do not burn and float on lava. Worn armor is not worn off by fire.
  - A block of it and ancient debris need a diamond pickaxe or a better one, and withstand explosions (1200).
- **Here.** `netherite/Netherite`. Horse armor is the next kind after 1.8.9's three. `Wearers` gives the resistance as an attribute, which 1.8.9 only lets items have that are held.
- **Different.** 1.8.9 makes the resistance a chance to not be pushed at all; with version-forge's newer Knockback, it makes pushes weaker. Armor toughness, the damage of the newer game, and the sound of putting it on only exist in version-forge, which `compat/VersionForge` tells about netherite. Hoes cannot be enchanted in 1.8.9. The horse armor's texture is recolored from 1.8.9's diamond one, since 26.4.1's fits another horse.
- **Measured.** The numbers of each tool and piece of armor, how fast a tool digs and what it can dig, the damage and the wear, floating in lava three blocks deep (2.7 blocks above the ground after some seconds, next to an iron ingot that burns), lava and a cactus against a helmet and boots, the points of armor on a horse, and the resistance of a player and a horse.

## Armor Trims

- **26.4.1** (`ArmorTrim`, `EquipmentLayerRenderer`, `PalettedPermutations`): a trim is a pattern and a material. The pattern's gray picture gets the colors of the material, and is drawn over the armor and on its icon, where all patterns look the same. Armor with a trim of its own material gets darker colors. The tooltip names both in the color of the material.
- **Here.** `trim/ArmorTrim` keeps it in the item as `Trim:{material:"minecraft:iron",pattern:"minecraft:coast"}`, as the first versions with trims did. `client/trim/TrimPictures` recolors the pictures, `WornTrims` keeps those on worn armor, and `TrimmedModel` adds a layer to the icons. `ExactColor` lets a tooltip have colors that 1.8.9's color codes lack.
- **Different.** Only vanilla's armor and netherite can have trims, since the patterns do not fit to other mods' shapes. Until 26.4.1's pictures are there, each pattern is a simple drawing.
- **Measured.** The pictures of two trims pixel by pixel, their order on a player with four pieces of armor, enchanted and not, the icons with every material, and the lines of the tooltip with their colors.

## Dragon's Breath

- **26.4.1** (`PotionBrewing`): in a brewing stand, it turns splash potions into lingering ones, and leaves a glass bottle.
- **Here.** `brewing/LingeringRecipe` asks version-forge for the lingering potion. Without that mod, or while its Lingering Potions are 1.8.9's, dragon's breath does nothing. 1.8.9 puts the empty bottle in the place of all that is left, so `BrewingStandMixin` drops the bottle while there is more.
- **Different.** 26.4.1 fills it from the clouds of the dragon's breath, which 1.8.9 does not have.
- **Measured.** Three splash potions at once with one and with two bottles of dragon's breath, a lingering potion that stays what it is, and the same without version-forge's Lingering Potions.

## World Height

- **26.4.1** (`DimensionType`, `overworld.json`): the overworld has blocks from -64 to 319, the Nether and the End from 0 to 255. Everything asks the world for these numbers. 1.8.9 has 0 and 256 written in its code.
- **Here.** `height/HeightRange` has the numbers, and `Heights` tells those of a world. On a server they follow from the dimension, and on a client from what `ServerHeights` knows of the server: whether it has this mod, or what a newer one said. The mixins in `mixin/height` and `mixin/client/height` put them in the place of 1.8.9's 0 and 256:
  - *Chunks* keep 24 sections instead of 16. Those below 0 come after all others in a chunk's lists, so that other mods find the old ones where they always were (`Sections`, `TallChunk`).
  - *Saves.* The new sections, the heights of columns, and what still has to happen there are saved beside 1.8.9's data (`SavedSections`), since vanilla could not load a chunk that has them in its own lists.
  - *Packets.* A chunk with something at the new heights has a flag that says so and 32 bits for its sections instead of 16 (`ChunkBytes`). All others are sent just as 1.8.9 sends them. Sections without blocks but with light of their own are sent, too, which 1.8.9 leaves out. 1.8.9 sends up to ten chunks in one packet, which full ones may only just fit into; a packet has as many sections as before, so fewer of the full ones (`SentChunksMixin`).
  - *The rest* is light, blocks that fall, grow, freeze, spread, or are pushed, beacons, portals, commands, where mobs spawn, walk, and teleport to, maps, the void, and what the client draws.
  - *OptiFine* draws the world with code of its own. `core/MixinPlugin` chooses the mixins for it (`mixin/client/height/vanilla` and `optifine`). From HD U L5 on, it finds out how high the world goes and draws nothing above that, but expects 256 until it knows.
- **Nothing is generated there.** Bedrock stays at 0 to 4. The world makes its trees as 1.8.9 does; those that grow later use the new heights (`Growth`).
- **Newer servers.** ViaForge leaves out what is below 0 and above 255 where it translates from 1.17 to 1.16. `client/compat/viaforge/NewerHeights` lets single changes pass there. The sections of whole chunks, for which 1.8.9's packets have no room, come as a chunk of their own with a place far outside of every world (`FarChunks`), which `FarSections` puts into the real one before the game sees it.
- **Different.**
  - Mobs only try to spawn below 0 in chunks where something is there, so that they do not get rarer everywhere else.
  - New Nether portals are only made at 0 and above. Portals that are lower are found.
  - The colored beam of a beacon below 0 needs up to four seconds to show a changed glass.
  - A server whose `max-build-height` is below 256 keeps it.
  - On newer servers, worlds are shown from -128 to 383 at the most, and flower pots at the new heights look empty.
- **Measured.** Blocks, their data, light, biomes, and entities at all heights after they were saved, loaded, sent, and changed one by one and many at once; that a chunk is the same as vanilla's if it has nothing there; each of the rules above at the lowest and the highest place; what is drawn there; old worlds; a server with the mod and one without it; and the same on Mojang's server of 1.21.11, whose flat world begins at -64.
