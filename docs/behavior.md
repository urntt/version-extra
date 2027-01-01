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

## Copper

- **26.4.1** (`ToolMaterial.COPPER`, `ArmorMaterials.COPPER`, `Items`): tools last for 190 uses, dig with a speed of 5 whatever stone digs, and hurt as much as stone's. Armor has 2, 4, 3, and 1 points from the head down, lasts for 121 to 176 damage, and can have trims. Horse armor gives 4 points. Nine nuggets are an ingot, and a furnace makes a nugget of a tool, a piece of armor, or horse armor.
- **Here.** `copper/Copper`, and `horse/HorseArmor` for what horses wear.
- **Different.** The enchantability of 13 and 8 is 26.4.1's, but hoes cannot be enchanted in 1.8.9. The horse armor's texture is recolored from 1.8.9's diamond one, since 26.4.1's fits another model of a horse. The only block of copper is that of raw copper.
- **Measured.** Every recipe, the numbers of the tools and the armor, what a pickaxe digs, the points of horse armor on a horse, and which textures are drawn.

## Raw Ores

- **26.4.1** (the loot tables of iron and gold ore): both ores drop one raw piece, up to four times as much with Fortune, as coal does, and themselves with Silk Touch. A furnace makes ingots of raw ores and of the ores. Nine raw pieces are a block, which needs the ore's pickaxe.
- **Here.** `ore/RawOres` changes what the two ores drop when they break, also in explosions. This is always so and has no setting.
- **Different.** 1.8.9's maps lack the color of raw iron, so its block has that of sand. Raw copper has no ore that drops it.
- **Measured.** What mined ores drop with and without Silk Touch, 2.2 pieces on average in 3,000 tries with Fortune III, and what each pickaxe gets of the blocks.

## Concrete and Glazed Terracotta

- **26.4.1** (`ConcretePowderBlock`, `GlazedTerracottaBlock`): powder falls like sand, and becomes concrete when water touches it anywhere but from below, or when it falls into water. The pattern of glazed terracotta turns with the player who places it. Pistons push it but do not pull it, and slime blocks leave it where it is.
- **Here.** `concrete` and `block/BlockGlazedTerracotta`; `mixin/piston/PushOnlyMixin` for the pistons.
- **Different.** Concrete and powder are one block each, whose color is the metadata, like 1.8.9's wool. Resting powder does not let dust fall from it.
- **Measured.** All recipes, water on every side, powder that falls 5 and 70 blocks deep into water and ends at its surface, the four directions, and what pistons with and without a slime block do.

## Amethyst

- **26.4.1** (`BuddingAmethystBlock`, `AmethystClusterBlock`, `AmethystBlock`, `Entity.walkingStepSound`):
  - In every fifth random tick, budding amethyst makes something grow on one of its sides: from nothing to a small, a medium, and a large bud, and to a cluster. They shine with 1, 2, 4, and 5.
  - A cluster drops four shards for a pickaxe, more with Fortune, and two otherwise. Buds only drop with Silk Touch, budding amethyst never.
  - Everything that flies makes amethyst chime. So do steps, once a second at the most and louder the longer one walks.
- **Here.** `amethyst`; `projectile/BlockHits` tells blocks what hit them, and `mixin/amethyst/StepChimeMixin` counts the steps.
- **Different.** Buds only grow into air, not into water, which 1.8.9 cannot keep in a block with something else.
- **Measured.** How long each stage takes on average, the shapes on all six sides as numbers from 26.4.1's own classes, the drops, 8.8 shards on average with Fortune III, each kind of projectile, and when a walking player hears chimes, and how loud.

## Tinted Glass

- **26.4.1** (`TintedGlassBlock`): one can look through it, no light passes, and it drops without Silk Touch.
- **Here.** `block/BlockTintedGlass`.
- **Measured.** The light below it, from the sky and from glowstone, next to that below glass; and a torch on it.

## Barrel

- **26.4.1** (`BarrelBlock`, `BarrelBlockEntity`): it holds as much as a chest, opens to the side of the player who places it, and also with a block above it. It looks open while someone looks into it, except for spectators.
- **Here.** `barrel`; its window is a chest's.
- **Measured.** The six directions, the window, when it opens and closes and what one hears then, someone who is gone without closing it, spectators, and what is left of it after saving and breaking.

## Magma Block

- **26.4.1** (`MagmaBlock`): who walks or stands on it is hurt by 1, except for those who sneak, who wear boots with Frost Walker, and who cannot burn. It gives a light of 3 and is drawn as bright as in the sun. Fire on it never goes out, rain on it turns into smoke, and only mobs that cannot burn appear on it. Water above it becomes a column of bubbles that pulls everything down.
- **Here.** `magma/BlockMagma`, and `mixin/client/magma` for the rain. The column and the enchantment are version-forge's, which `compat/VersionForge` tells about the block: there is a column with Bubble Columns as in 26.4.1.
- **Different.** Mobs do not avoid it, since 1.8.9 decides by the block's material where they walk, and there is none for what is solid and hurts.
- **Measured.** What it is made of, its hardness, its light, and what digs it; the health that a pig, one with Fire Resistance, a magma cube, and a player who stands or sneaks lose on it; the message about who dies; 400 updates of fire on magma, netherrack, and stone; who appears on it; the rain; and the picture at night. With version-forge, also how fast an item sinks above it, and magma and campfires under boots with Frost Walker.

## Observer

- **26.4.1** (`ObserverBlock`): when the block before it changes, it gives a signal for 2 ticks behind it, 2 ticks later. One that a piston has moved does as well.
- **Here.** `observer/BlockObserver`. 1.8.9 only tells blocks of changes that matter to redstone and plants, so `Observers` tells observers about all others, called where a chunk changes a block (`mixin/observer`).
- **Different.** 1.8.9 calculates some shapes when it draws them, such as where fences and wires connect, and keeps the notes of note blocks apart from the block. Observers do not see these.
- **Measured.** The signal tick by tick for a plant that grows, one that grows twice at once, one that stays, and one that is gone; changes at the other five sides and further away; what is powered; chains; moved ones; and how redstone wire connects.

## Blast Furnace and Smoker

- **26.4.1** (`AbstractFurnaceBlockEntity`, `BlastFurnaceMenu`, `SmokerMenu`): they take 100 ticks for an item instead of 200, and fuel lasts half as long. The blast furnace takes ores and what is made of metal, the smoker food.
- **Here.** `furnace/TileEntityFastFurnace`. What a furnace does with an item comes from 1.8.9's recipes, also those of other mods, and `FastFurnace` decides what each of the two takes: ores by their names in Forge's dictionary.
- **Different.** The blast furnace is made with stone, because 1.8.9 lacks smooth stone. A burning one is the same block with another state, so nothing that is in it moves when the fire goes out.
- **Measured.** Which of all items of the game each takes, the ticks for one and two items and what is left of the coal, how the progress falls without fuel, which slots hoppers reach, comparators, saving, shift-clicks, and smoke and sounds.

## Campfire

- **26.4.1** (`CampfireBlock`, `CampfireBlockEntity`): four pieces of food cook on it without fuel for 600 ticks each, and then fall down. They give no experience. It is lit when it is placed, goes out by water and shovels, and starts again with flint and steel, fire charges, and burning projectiles. It hurts who stands on it by 1, except for those who wear boots with Frost Walker, breaks into two charcoal, and its smoke rises for 80 to 129 ticks, or for 280 to 329 with hay below.
- **Here.** `campfire` for both sides, `client/campfire` for the food and the smoke.
- **Different.** It cannot stand in water, which 1.8.9 cannot keep in a block with something else: a water bucket puts it out and is empty then. Bees do not exist.
- **Measured.** What lights it and puts it out, dispensers, burning and other arrows, the food tick by tick, the damage and that nobody burns, the drops, where the food is drawn, and how long the smoke lasts.

## Stonecutter

- **26.4.1** (`StonecutterBlock`, `StonecutterMenu`, `StonecutterScreen`): it makes one of several results out of one block, two in the case of slabs, and shows them as buttons.
- **Here.** `stonecutter/Stonecutting` lists the recipes of 26.4.1 whose blocks 1.8.9 has, in the order in which 26.4.1 shows them.
- **Measured.** Every block of the game with its results, the window with clicks beside and on the buttons, shift-clicks with a full inventory, and that both sides agree.

## Bundle

- **26.4.1** (`BundleItem`, `BundleContents`, `BundleMouseActions`, `ClientBundleTooltip`):
  - A bundle holds what weighs as much as one stack. An item weighs as much as it takes of its own stack, and a bundle a sixteenth more than what is in it. Shulker boxes do not go in.
  - With a bundle at the mouse, the left button takes what is in a slot, and the right one puts the last stack down. With something at the mouse, the left button puts it into a bundle, and without anything, the right one takes the last stack out. The wheel chooses another stack.
  - Whoever uses it drops its stacks, the second after 10 ticks and one every 2 ticks from then on.
  - Its tooltip shows what is in it, at most twelve stacks, and how full it is. So does the bar below the icon, which is red once it is full. What is in a burning bundle falls out.
- **Here.** `bundle/BundleClicks`, called by `mixin/bundle/BundleClickMixin` on both sides, `bundle/BundleChoice` for the wheel, and `client/bundle` for the tooltip and the icon. 1.8.9's tooltips only have lines of text, so empty lines keep the space free.
- **Different.** 1.8.9 calls it a drag when the mouse is let go over the slot where it was pressed with something at it, which 26.4.1 treats as a click; with a bundle at the mouse, this mod does so too. The number of items used is not counted.
- **Measured.** Every click above on both sides with its sounds, the weight of pearls, tools, and bundles in bundles, crafting results, the wheel and when a choice ends, which stacks the tooltip shows, the bar's width and color, the order in which stacks fall out, and burning bundles.

## Shulker Boxes

- **26.4.1** (`ShulkerBoxBlock`, `ShulkerBoxBlockEntity`, `ShulkerBoxMenu`):
  - A box holds as much as a chest and keeps it when it breaks: by hand, in explosions, and by pistons. In creative mode, only a box with something in it drops. The item lists five stacks and counts the others. One in fire lets everything fall out.
  - Its lid is away from the block that it was placed at. It takes 10 ticks to open by half a block, pushes whoever is in the way, and is solid. It does not open if a block is in the way.
  - Hoppers fill and empty it, dispensers place it, but nothing puts a box into a box.
  - All colors can be dyed into each other, and a cauldron washes the color off.
- **Here.** `shulker`. What is in the item is 1.8.9's `BlockEntityTag`, which the game itself puts into a placed block. 1.8.9 only looks at a block's shape in its own place and above it, so `OpenBoxes` adds the lids that go to other sides.
- **Different.** 1.8.9 has no shulkers, so shells are only there in creative mode and with commands. Washing is not counted.
- **Measured.** The six directions, everything that breaks it, both hoppers, dispensers above the ground and in the air, the piston, the lid tick by tick on both sides, a pig that is pushed to six sides and what the lid is to other things there, spectators, clicks in the window, the tooltip, and where the lid is drawn.

## Spyglass

- **26.4.1** (`SpyglassItem`, `AbstractClientPlayer.getFieldOfViewModifier`, `MouseHandler.turnPlayer`, `Hud.extractSpyglassOverlay`, `PlayerItemInHandLayer.renderItemHeldToEye`, `HumanoidModel.poseRightArm`):
  - For at most 1,200 ticks, one sees through it at a tenth of the field of view, and the mouse turns the player an eighth as far. A round picture grows to 1.125 of the shorter side of the screen, black is around it, and the hands and a pumpkin on the head are not drawn. Spell swirls within 3 blocks are not drawn either.
  - All of this is only so in first person. Others see the player hold it to the eye, with the arm at the height of the head.
- **Here.** `spyglass` for both sides, `client/spyglass` for the rest. In hands it has the newer game's shape, elsewhere a flat icon (`client/item/HeldShapes`).
- **Different.** The view follows 1.8.9's way of changing the field of view, half of the way in each tick. OptiFine's zoom key still works on top.
- **Measured.** The recipe, the field of view and how far a movement of the mouse turns the player before, during, and after, the picture's size, the hands, swirls 2 and 4 blocks away, sounds, where the item is in each view and at the eyes of others, and the arms for several directions of the head.

## Turtle Shell

- **26.4.1** (`Player.turtleHelmetTick`, `ArmorMaterials.TURTLE_SCUTE`): a helmet of five scutes with 2 points that lasts for 275 damage. Whoever wears it out of the water has Water Breathing for 200 ticks, without swirls, which runs out under water.
- **Here.** `turtle/ItemTurtleHelmet`.
- **Different.** 1.8.9 has no turtles, so scutes are only there in creative mode and with commands.
- **Measured.** The recipe and the numbers, the effect on land and tick by tick under water, that the player only holds their breath afterwards, and the armor's texture.

## Potion of the Turtle Master

- **26.4.1** (`Potions`, `PotionBrewing`): an awkward potion with a turtle shell gives Slowness IV and Resistance III for 400 ticks, for 800 with redstone, and Slowness VI and Resistance IV for 400 with glowstone dust.
- **Here.** `potion/ExtraPotion`. It is 1.8.9's own potion item, and three bits of the metadata that 1.8.9 does not use tell which potion it is.
- **Different.** Redstone and glowstone dust can take each other's place, as in all of 1.8.9's potions. Thrown potions last as long as others, as in 26.4.1.
- **Measured.** Every step of brewing and that no other item changes the potion, what it does to who drinks it, its tooltip in both languages, and the six kinds in the creative inventory.

## Spectral Arrow

- **26.4.1** (`SpectralArrow`): whoever it hurts glows for 200 ticks. It flies and hurts like a plain arrow, and leaves swirls in the air. Infinity does not spare it.
- **Here.** `arrow`. Bows shoot the first arrows of the offhand or the inventory, whichever kind they are.
- **Different.** 1.8.9 has no glowing. With version for 1.8.9, targets glow as far as that mod is set to it; without it, the arrow is only a yellow one.
- **Measured.** What a bow shoots, uses up, and lets others pick up in each mode and with Infinity, its speed, damage, and enchantments next to a plain arrow, the hit, the swirls in the air and in the ground, dispensers, and saving.

## Music Discs

- **26.4.1** (`JukeboxSongs`, `JukeboxPlayable`): eleven discs that 1.8.9 lacks, each with a comparator signal of its own. A ghast that is killed with its own fireball drops Tears, a small zombie that rides a chicken drops Lava Chicken when a player killed it, and nine fragments make the disc 5. The others lie in chests.
- **Here.** `record`. The discs are 1.8.9's own kind, so jukeboxes, hoppers, and other mods treat them as such. The music has up to three megabytes for each disc. Because of that, `client/assets/DiscMusic` only gets it when a jukebox is about to play it for the first time, and shows above the hotbar that it does so. If the player declined downloads and 26.4.1 is not installed, the jukebox stays silent and says why. From HD U L5 on, *OptiFine* does not ask a disc for its sound, as Forge does, so `JukeboxMusicMixin` tells the game.
- **Different.** Nothing new lies in chests, so nine of the discs and the fragments are only there in creative mode and with commands. 26.4.1's jukebox also takes discs from hoppers, gives a signal while it plays, lets go of notes, and plays several discs one after the other. 1.8.9's does not, with new and old discs.
- **Measured.** The signal of every disc, the recipe, both ways to get a disc from a mob and those that give none, the texts in both languages, the search for the music with each answer, a disc that is taken out meanwhile, and that the jukebox plays the file afterwards.

## Wind Charge

- **26.4.1** (`WindChargeItem`, `AbstractWindCharge`, `WindCharge`, `ServerExplosion`):
  - A breeze rod makes four. A thrown one flies on straight, at 1.5 blocks per tick plus the movement of the player, who then has to wait for 10 ticks. Dispensers shoot them too.
  - It hurts whom it hits by 1, and bursts there or at the block it hits. The burst reaches 2.4 blocks and pushes everyone away from its center: 1.22 times what an explosion does, less with the distance, behind walls, and with Blast Protection. It pushes no items, armor stands, and riders.
  - The burst presses buttons, moves levers, and opens and closes wooden doors, trapdoors, and fence gates that have no power. It breaks nothing.
  - A player whom it pushed only falls as deep as from where that happened.
  - Hit by hand after 5 ticks, it flies where the player looks and gets faster in each tick.
- **Here.** `wind`. `WindBurst` calculates the push and what happens to blocks, and `SoftFalls` keeps with the player from where they fall. The gusts are particles of the mod's own (`client/wind/Gust`).
- **Different.** There are no breezes in 1.8.9, so breeze rods are only there in creative mode and with commands. Copper doors and trapdoors, candles, and bells do not exist in 1.8.9 either.
- **Measured.** The throw while standing, walking, and jumping; the waiting; the flight through air and water; who is hurt, pushed, and gets angry; the push at five distances within 0.00001 of the formula, with armor and through grass and a wall; every block above, with and without power; a hit by hand; a throw at the ground, which lifts the player as high as the push leads to; a fall of ten blocks after a burst; dispensers and saving; the texture, the number of gusts, and the sounds.

## Potions of Wind Charging, Weaving, Oozing, and Infestation

- **26.4.1** (`Potions`, `WindChargedMobEffect`, `WeavingMobEffect`, `OozingMobEffect`, `InfestedMobEffect`): an awkward potion with a breeze rod, a cobweb, a slime block, or stone. Each effect lasts for 3 minutes, and neither redstone nor glowstone dust changes the potions.
  - Wind Charged: a burst of wind that reaches 6 to 10 blocks when the body disappears.
  - Weaving: two or three cobwebs on the ground around the body, for mobs only with the game rule `mobGriefing`. Whoever has it gets through cobwebs with a half instead of a quarter of the speed, and falls through them with a quarter instead of a twentieth.
  - Oozing: two slimes of the middle size, fewer when 24 are near already (the game rule `maxEntityCramming`). Slimes cannot have it.
  - Infested: each hit lets one or two silverfish out with a chance of 10 %. Silverfish cannot have it.
- **Here.** `potion/ExtraPotion` and `effect`. The effects have the numbers 36 to 39, as in 26.4.1.
- **Different.** The swirls around whoever has an effect are 1.8.9's, where 26.4.1 has particles of its own for these four. A player who comes back before their body is gone leaves everything behind at that moment.
- **Measured.** All steps of brewing and that nothing else changes the potions, the names in both languages, the pictures in the inventory, 40 deaths with each of the first three effects, the slimes with 0 to 30 others around, 600 hits on someone infested, the way through a cobweb, who cannot have an effect, a creeper that explodes, and players who come back at once and later.

## Mace and Heavy Core

- **26.4.1** (`MaceItem`, `Items.MACE`, `HeavyCoreBlock`):
  - A heavy core above a breeze rod makes a mace. It has 6 damage at 0.6 attacks a second, 500 uses, and breeze rods repair it. The core is a block half as wide as others.
  - Whoever falls more than 1.5 blocks and does not glide hits harder: by 4 for each of the first three blocks, by 2 for each of the next five, and by 1 for each further one.
  - Such a hit ends the fall, which then only counts from there. Everyone within 3.5 blocks of the target is pushed away, twice as hard after more than 5 blocks. Dust of the ground rises around the target, and again where the player lands.
  - Density adds 0.5 for each block and level. Breach lets armor take 15 % less for each level. Wind Burst throws the player up again, and is not offered by enchanting tables. A mace also takes Smite, Bane of Arthropods, and Fire Aspect from books, and at most one of Density, Breach, Smite, and Bane of Arthropods.
- **Here.** `mace`. `Smash` has the numbers of the hit, `Breach` works however the armor is calculated, also with version for 1.8.9's armor.
- **Different.** There are no trial chambers in 1.8.9, so heavy cores and Wind Burst are only there in creative mode and with commands. 1.8.9 has no attack cooldown; with that of version for 1.8.9, the mace is as slow as in 26.4.1.
- **Measured.** The damage after falls of 0 to 20 blocks, with and without Density, with critical hits, and with armor against each level of Breach; whom a hit pushes, how far, and who is left out; how high each level of Wind Burst throws the player and that they land unhurt; the sounds, the dust, what tables, books, and villagers offer, the shape of the core, and where the mace is in each view.

## Crossbow

- **26.4.1** (`CrossbowItem`, `ProjectileWeaponItem`, `AbstractArrow`, `FireworkRocketEntity`):
  - It is made of three sticks, two strings, an iron ingot, and a tripwire hook, and lasts for 465 uses. An arrow wears it by 1, a rocket by 3.
  - Holding right-click for 25 ticks loads an arrow, or a firework rocket from the other hand. The next click shoots, without waiting. Until then the item keeps what it is loaded with, and its tooltip says so.
  - An arrow flies at 3.15 blocks a tick and is always critical. A rocket flies straight on at 1.6, and bursts at whom it hits, or at a block if it has stars. It hurts everyone within 5 blocks it can see by up to 5, and 2 more for each star.
  - Quick Charge saves 5 ticks for each level. Multishot shoots two more, 10 degrees to each side, which cost nothing and which only players in creative mode can pick up. Piercing lets an arrow go through one more for each level, and does not go together with Multishot.
- **Here.** `crossbow`. `PiercingFlight` finds everyone on the way of an arrow, of whom 1.8.9 only hits one in each tick.
- **Different.** 1.8.9 has no offhand, so rockets are only loaded with that of version for 1.8.9. Arrows hurt as 1.8.9's do at this speed, whose critical ones add a random part.
- **Measured.** The recipe, how long each level takes to load and what is used up in each mode, the directions, speeds, and starting points of one and of three shots, the wear, who is hit by an arrow with each level and what happens at a block behind, arrows that hurt nobody, rockets with and without stars, saving, the enchantments, the sounds, the tooltip, the pictures and places in each view, and the arms.

## Trident

- **26.4.1** (`TridentItem`, `ThrownTrident`, `LivingEntity.checkAutoSpinAttack`):
  - It has 9 damage at 1.1 attacks a second and 250 uses, and nothing repairs it but another trident.
  - After right-click was held for 10 ticks, letting go throws it at 2.5 blocks a tick. It hurts the first one it hits by 8 and falls down there. Water hardly slows it down. Only its owner can pick it up, for a minute.
  - Loyalty brings it back once it hit something, also through walls, the faster the higher the level. Channeling calls lightning onto whom it hits, in a thunderstorm and under the sky. Impaling adds 2.5 for each level against what lives in water.
  - Riptide throws the player instead of the trident, in water or rain only. For 20 ticks they hit the first one they touch by 8, and lie as low as someone who glides. It does not go together with Loyalty and Channeling.
- **Here.** `trident`. `EntityTrident` flies by itself, but is an arrow for whatever asks. `SpinAttack` moves the player on their own client and on the server.
- **Different.** 1.8.9 has no drowned, so tridents are only there in creative mode and with commands. Of what lives in water, it only has squids and guardians. Riptide does not swim as version for 1.8.9 does. In the offhand, the spin uses the enchantments of the main hand's item.
- **Measured.** Stabs at each kind of creature, the throw and the flight through air and water, whom it hurts and where it falls, who can pick it up and when it is gone, the way back at each level on both sides, lightning in every weather, saving, how far each level of Riptide throws the player from the ground and in the air, whom the spin hits and what ends it, the shape and the places in each view, the arms, and the whirl.

## Spears

- **26.4.1** (`Items`, `Item.Properties.spear`, `PiercingWeapon`, `KineticWeapon`, `AttackRange`, `Player.stabAttack`):
  - There are seven, of two sticks and the material at an angle, and of netherite in a smithing table. They have 1 to 5 damage and as many uses as tools of their material.
  - *A stab* with left-click hits everyone in a line that is an eighth of a block wider to each side than they are, from 2 to 4.5 blocks away, to 6.5 in creative mode, and further by as much as the player moves ahead in a tick. Nobody nearer is hit, and no block is mined. The next stab is possible after 13 ticks with wood, 15 with stone, 18 with copper, 19 with iron and gold, 21 with diamond, and 23 with netherite. It is never critical.
  - *Held out* with right-click, a spear hits everyone it touches as long as its holder is fast enough. It does not slow them down. What counts is how fast they move, or what they ride, in the direction in which they look:

    | Spear | Starts after | Throws riders off, from which speed | Pushes from 5.1 blocks a second | Hurts from 4.6 faster than the target | Damage for each block a second |
    | --- | --- | --- | --- | --- | --- |
    | Wood | 15 ticks | 100 ticks, 14 | 200 ticks | 300 ticks | 0.7 |
    | Stone | 14 | 90, 13 | 180 | 275 | 0.82 |
    | Copper | 13 | 80, 12 | 165 | 250 | 0.82 |
    | Iron | 12 | 50, 11 | 135 | 225 | 0.95 |
    | Gold | 14 | 70, 13 | 170 | 275 | 0.7 |
    | Diamond | 10 | 60, 10 | 130 | 200 | 1.075 |
    | Netherite | 8 | 50, 9 | 110 | 175 | 1.2 |

    The damage is rounded down, and 1 is added for the player. The same target is only touched again after 10 ticks.
  - *Lunge* throws the player to where they look with each stab, without the height, by 0.458 blocks a tick for each level. Each time costs one more use, and one point of food or saturation for each level. It needs at least 7 points of food, and does not work in water, on a mount, and while gliding.
- **Here.** `spear`. `Stab`, `Charge`, and `Lunge` have the three ways to use it, `SpearHit` what a hit does. 1.8.9's server does not know how a player moves, so `KnownMotion` keeps the way of each movement that a client tells, and `Momentum` what 26.4.1's server would think of the player's motion.
- **Different.** 1.8.9's attacks have no cooldown, but a spear waits for its own in any case. The push is that of 1.8.9's attacks. As in 26.4.1, Lunge replaces the player's motion, so it also stops a fall.
- **Measured.** For every spear the damage, the uses, and the waiting; whom a stab reaches at the edges of the line, through a row of targets, behind walls, and beside a trapdoor; strength, enchantments, thorns, fireballs, and who cannot be hit; from and to which tick each spear does what, and at which speeds; mounts; clicks, blocks, and running into someone; Lunge at each level and everything that prevents it; how long others see a stab; the sounds; the recipes; and the spear and the arms in each view at 6 moments of a stab and 9 of holding it out, within 0.001 blocks of 26.4.1's formulas.

## Dragon's Breath

- **26.4.1** (`PotionBrewing`): in a brewing stand, it turns splash potions into lingering ones, and leaves a glass bottle.
- **Here.** `brewing/LingeringRecipe` asks version-forge for the lingering potion. Without that mod, or while its Lingering Potions are 1.8.9's, dragon's breath does nothing. 1.8.9 puts the empty bottle in the place of all that is left, so `BrewingStandMixin` drops the bottle while there is more.
- **Different.** 26.4.1 fills it from the clouds of the dragon's breath, which 1.8.9 does not have.
- **Measured.** Three splash potions at once with one and with two bottles of dragon's breath, a lingering potion that stays what it is, and the same without version-forge's Lingering Potions.

## World Height

- **26.4.1** (`DimensionType`, `overworld.json`): the overworld has blocks from -64 to 319, the Nether and the End from 0 to 255. Everything asks the world for these numbers. 1.8.9 has 0 and 256 written in its code.
- **Here.** `height/HeightRange` has the numbers, and `Heights` tells those of a world. On a server they follow from the dimension, and on a client from what `ServerHeights` knows of the server: whether it has this mod, or what a newer one said. The mixins in `mixin/height` and `mixin/client/height` put them in the place of 1.8.9's 0 and 256:
  - *Chunks* keep 24 sections instead of 16. Those below 0 come after all others in a chunk's lists, so that other mods find the old ones where they always were (`Sections`, `TallChunk`).
  - *Lost chunks.* Each section keeps its entities in a `ClassInheritanceMultiMap`, which goes through a list of classes that the client and the server of the player's own world share. In vanilla, a chunk is now and then lost when the other side adds to the list at that moment. Since taller chunks would lose it more often, `KnownClassesMixin` lets both use it at the same time.
  - *Saves.* The new sections, the heights of columns, and what still has to happen there are saved beside 1.8.9's data (`SavedSections`), since vanilla could not load a chunk that has them in its own lists.
  - *Packets.* A chunk with something at the new heights has a flag that says so and 32 bits for its sections instead of 16 (`ChunkBytes`). All others are sent just as 1.8.9 sends them. Sections without blocks but with light of their own are sent, too, which 1.8.9 leaves out. 1.8.9 sends up to ten chunks in one packet, which full ones may only just fit into; a packet has as many sections as before, so fewer of the full ones (`SentChunksMixin`).
  - *The rest* is light, blocks that fall, grow, freeze, spread, or are pushed, beacons, portals, commands, where mobs spawn, walk, and teleport to, maps, the void, and what the client draws.
  - *The sky* of 1.8.9 surrounds a player below the horizon, which is at 63, or at 0 in a flat world, with black. Where the world goes on below 0, it has the color of the fog there, as in 26.4.1 (`LowSkyMixin`).
  - *OptiFine* draws the world with code of its own. `core/MixinPlugin` chooses the mixins for it (`mixin/client/height/vanilla` and `optifine`). From HD U L5 on, it finds out how high the world goes and draws nothing above that, but expects 256 until it knows.
- **Nothing is generated there.** Bedrock stays at 0 to 4. The world makes its trees as 1.8.9 does; those that grow later use the new heights (`Growth`).
- **Newer servers.** ViaForge leaves out what is below 0 and above 255 where it translates from 1.17 to 1.16. `client/compat/viaforge/NewerHeights` lets single changes pass there. The sections of whole chunks, for which 1.8.9's packets have no room, come as a chunk of their own with a place far outside of every world (`FarChunks`), which `FarSections` puts into the real one before the game sees it.
- **Different.**
  - Mobs only try to spawn below 0 in chunks where something is there, so that they do not get rarer everywhere else.
  - New Nether portals are only made at 0 and above. Portals that are lower are found.
  - The colored beam of a beacon below 0 needs up to four seconds to show a changed glass.
  - A server whose `max-build-height` is below 256 keeps it.
  - On newer servers, worlds are shown from -128 to 383 at the most, and flower pots at the new heights look empty.
- **Measured.** Blocks, their data, light, biomes, and entities at all heights after they were saved, loaded, sent, and changed one by one and many at once; that a chunk is the same as vanilla's if it has nothing there; each of the rules above at the lowest and the highest place; what is drawn there, and the color of the sky below the horizon; old worlds; a server with the mod and one without it; and the same on Mojang's server of 1.21.11, whose flat world begins at -64.

## Newer Servers

ViaVersion, ViaBackwards, and ViaRewind, on the server, in a proxy, or in ViaForge, turn what 1.8.9 lacks into something that it has. The mod turns what it has itself back, only for the eyes and ears.

### What the Client Finds Out

- **Items.** ViaBackwards and ViaRewind keep the numbers that an item had in its data, one for each release that changed it (`VB|Protocol1_13To1_12_2|id`). `client/translated/ViaTags` takes the newest and looks it up in `original_items.json`, which has the numbers of the mod's items in the release that each step starts from. `OriginalItems` then builds the mod's item with the wear, the enchantments that had become lines of text (`OriginalEnchantments`), trims, and what is inside a bundle or a crossbow (`NewerNames`, with 1.8.9's names in `older_names.json`), and drops the name that ViaBackwards had added. Potions are found by the name of their kind, which ViaRewind leaves in the data.
- **Where they are shown.** The player's own stacks stay the server's, because the player's game acts on them. Each remembers the item that it was (`ShownStack`), which windows, hands, armor, names, and tooltips ask for. Others get the real item when the server tells what they hold, wear, or are. Such an item has the server's own in its data, which is what a packet to the server contains (`SentStackMixin`), for example when a player in creative mode picks it.
- **Wind charges** arrive as shulker bullets from older releases of ViaRewind and as wither skulls from newer ones, both with the number of whoever shot them. Skulls start with 0.1 blocks in a tick, bullets with 0.15, and wind charges with 0.7 or more, so what is faster than 0.45 when it appears is taken for a wind charge. Skulls and bullets get faster on their way, so the speeds that the server tells later say nothing. A skull that a wither has shot stays one, however fast it is.
- **Tridents** arrive as arrows. One whose shooter holds a trident at that moment is taken for one.

### What a Server With version Tells

`RealContent` hears the messages of [urntt/version](https://github.com/urntt/version) on the channel `version:content`, whose format `ContentMessage` describes there. The server first asks what the client has. The answer lists the names of the mod's entities, sounds, effects, and blocks, so the server needs no list of its own. Then it tells of each such thing next to the packet that the translation changes: entities with their owner, speed, and the looks of a trident; sounds, songs of jukeboxes, and gusts, which come instead of the ordinary packets; effects; and blocks, by sections of a chunk and one by one, with their properties as commands write them. `RealBlocks` puts them into the world without telling their neighbors. A block that somebody breaks is still there when the server tells of it, so its own sound and splinters are used.

- **Different.**
  - Undyed and purple shulker boxes have the same number. Newer releases of ViaVersion add another one that tells them apart; with older ones, purple boxes look undyed.
  - ViaRewind does not say whether a potion that 1.8.9 lacks is a lingering one, so these look like splash potions.
  - What the player's own items do is up to 1.8.9's idea of what the server sent. A shield of one's own cannot be raised, and a spyglass does not magnify.
  - Without the server's messages, wind charges that commands make slower than 0.45 stay as they were translated, and so do tridents whose thrower no longer holds one. A shulker bullet, or a skull that no wither in sight has shot, looks like a wind charge if it is already faster than that when the player gets there. An arrow from the offhand of someone who holds a trident looks like a trident.
  - Particles other than gusts, the food on campfires, and the windows of the newer blocks stay as they were translated.
  - ViaVersion leaves out blocks below 0 and above 255 for 1.8.9 clients, so these can only be shown where ViaForge translates.
- **Measured.** With Mojang's server of 1.21.11 and ViaForge: all 182 items and blocks of the mod that this release has, each with its name; a worn trident with three enchantments and a lore, a named mace, a broken elytra, a shield with a pattern, a loaded crossbow, a helmet with a trim, a full bundle, a potion, and a book; what the player and an armor stand hold and wear, what lies on the ground and hangs in a frame; that the server gets its own item back; that wind charges fly on with 0.7 and 1.5 blocks in a tick, with and without an owner, that shulker bullets and wither skulls stay what they are although they get faster, and that only the arrow of someone with a trident becomes a trident. With packets like those of older and newer releases of ViaRewind: what is a wind charge and what is not. With messages written out byte by byte: the answer, each kind of message, blocks that are unknown, too far away, or too high, and messages that make no sense.
