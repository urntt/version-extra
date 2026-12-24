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
  - The body lies down within 10 ticks and leans towards where it moves, the head looks ahead, the arms and legs swing less the faster the player is, and the wings spread. The wings show the player's cape, if they have one.
- **Here.** `glide/Gliding` moves the player on the side that controls them, and `glide/GlideState` keeps what belongs to the flight. The game's flag 7, which 1.8.9 does not use, tells everyone who glides. The client asks for the start with `StartGlideMessage`, and the server answers a start that it does not allow by ending the flight.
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
