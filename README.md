# version-extra

## English

English | [中文](#中文)

A Forge mod for Minecraft: Java Edition 1.8.9 that adds content of newer Minecraft versions, such as the shield, the elytra, and the totem of undying.

It is the companion of [version for 1.8.9](https://github.com/urntt/version-forge), which brings newer behavior to 1.8.9 and lets players with and without it play together. Content cannot do that: everyone on a server needs to know its blocks and items. So it has a mod of its own, and each of the two works without the other. Both work together with [OptiFine](https://optifine.net/), tested with HD U M5.

**This mod is in development.** More content is planned, and there is no release yet; see [Installation](#installation).

**Contents:** [Content](#content) · [World Height](#world-height) · [Newer Servers](#newer-servers) · [Newer Sounds and Textures](#newer-sounds-and-textures) · [Risks](#risks) · [Installation](#installation) · [Development](#development) · [License](#license)

## Content

There is a table for each kind: [Equipment](#equipment), [Weapons](#weapons), [Materials and Armor](#materials-and-armor), [Blocks](#blocks), [Workstations and Storage](#workstations-and-storage), and [Potions and Music](#potions-and-music). An item's name leads to its details in [docs/behavior.md](docs/behavior.md).

Everything works as in Minecraft 26.4.1 unless noted. World generation stays 1.8.9's: nothing new is found in the world or in chests.

### Equipment

| Item | How to get it | What it does |
| --- | --- | --- |
| [Shield](docs/behavior.md#shield) | Six planks around an iron ingot. With a banner, it takes on the banner's color and patterns | Hold right-click to block everything that comes from the front: hits, arrows, explosions. Hits of 3 and more wear it off, and an axe disables it for 5 seconds |
| [Elytra](docs/behavior.md#elytra) | Creative mode and commands only | Wear it on the chest and press jump in the air to glide. It lasts for 432 seconds; two of them repair each other. A firework rocket used on the way pulls you along for a while |
| [Totem of undying](docs/behavior.md#totem-of-undying) | Creative mode and commands only | Saves you from dying once while it is in your hand, except in the void |
| [Turtle shell](docs/behavior.md#turtle-shell) | Five turtle scutes, which are only there in creative mode and with commands | A helmet that gives you ten more seconds of air under water |
| [Spyglass](docs/behavior.md#spyglass) | An amethyst shard above two copper ingots | Hold right-click to look far away |

### Weapons

| Item | How to get it | What it does |
| --- | --- | --- |
| [Spears](docs/behavior.md#spears) | Two sticks and wood, cobblestone, copper, iron, gold, or diamond at an angle. The one of netherite in a smithing table. Copper is only there in creative mode and with commands | Left-click stabs everyone in a line, from 2 to 4.5 blocks away. Hold right-click to hold it out while you run or ride: the faster you are, the harder it hits, and it throws others off their mounts |
| [Crossbow](docs/behavior.md#crossbow) | Three sticks, two strings, an iron ingot, and a tripwire hook | Hold right-click to load it, then click to shoot at any time. With version for 1.8.9, it also shoots firework rockets from the offhand |
| [Trident](docs/behavior.md#trident) | Creative mode and commands only | Hits hard, and almost as hard from afar: hold right-click and let go to throw it, and pick it up again |
| [Mace](docs/behavior.md#mace-and-heavy-core) | A heavy core above a breeze rod, which are both only there in creative mode and with commands | Slow, but hits the harder the deeper you fall, pushes everyone around away, and saves you from the fall |
| Enchantments for them | Enchanting tables and books. Wind Burst only in creative mode and with commands | Lunge for spears; Quick Charge, Multishot, and Piercing for crossbows; Loyalty, Riptide, Channeling, and Impaling for tridents; Density, Breach, and Wind Burst for maces |
| [Spectral arrow](docs/behavior.md#spectral-arrow) | An arrow between four glowstone dust makes two | Hurts like other arrows. With version for 1.8.9, it makes the target glow for 10 seconds |
| [Wind charge](docs/behavior.md#wind-charge) | A breeze rod, which is only there in creative mode and with commands, makes four | Bursts where it hits and throws everyone around away, almost without hurting. Throw it at your feet to jump high. It also moves wooden doors, trapdoors, fence gates, levers, and buttons |

### Materials and Armor

| Item | How to get it | What it does |
| --- | --- | --- |
| [Copper nugget, tools, armor, and horse armor](docs/behavior.md#copper) | Like those of iron, with copper ingots. The horse armor only in creative mode and with commands | Between stone and iron. Armor can have trims |
| [Raw iron and gold, and blocks of them](docs/behavior.md#raw-ores) | Iron and gold ore drop them, more with Fortune; the ores themselves only with Silk Touch. Nine make a block | Smelt them like the ores. Raw copper is only there in creative mode and with commands |
| [Netherite scrap, ingot, and block](docs/behavior.md#netherite) | Scrap from smelting ancient debris, an ingot from four scraps and four gold ingots, a block from nine ingots | The material for the best equipment. Things made of it float on lava and do not burn |
| [Netherite tools and armor](docs/behavior.md#netherite) | Diamond equipment with a netherite upgrade and a netherite ingot, in a smithing table | Better than diamond in everything. The enchantments and the wear stay. Each piece of armor resists a tenth of the knockback |
| [Netherite horse armor](docs/behavior.md#netherite) | Diamond horse armor, upgraded in the same way | Protects a horse better than diamond |
| [Smithing templates](docs/behavior.md#smithing-table) | Creative mode and commands only. Seven diamonds and a block copy most of them | Needed for each upgrade and each trim |
| [Armor trims](docs/behavior.md#armor-trims) | Armor with a template and a material, in a smithing table | 18 patterns in 11 colors, on the armor that you wear and on its icon |
| Ancient debris, amethyst shard, copper ingot, resin brick | Creative mode and commands only; shards also from clusters | Debris becomes scrap. Shards and copper make the things above, and all but debris are colors for trims |

### Blocks

| Item | How to get it | What it does |
| --- | --- | --- |
| [Concrete](docs/behavior.md#concrete-and-glazed-terracotta) | Four sand, four gravel, and a dye make eight blocks of powder, which water turns into concrete | Colorful blocks in 16 colors |
| [Glazed terracotta](docs/behavior.md#concrete-and-glazed-terracotta) | Smelt stained clay | Patterns in 16 colors that turn with you when you place them. Pistons only push it |
| [Block of amethyst, buds, and clusters](docs/behavior.md#amethyst) | A block from four shards. Budding amethyst only in creative mode and with commands | Budding amethyst grows clusters, which drop four shards each. Amethyst chimes under steps and arrows |
| [Tinted glass](docs/behavior.md#tinted-glass) | Four amethyst shards around glass make two | You see through it, but it lets no light pass |
| [Magma block](docs/behavior.md#magma-block) | Four magma cream | Glows, hurts whoever walks on it without sneaking, and keeps fire burning. With version-forge, it pulls down what is in the water above it |
| [Observer](docs/behavior.md#observer) | Six cobblestone, two redstone, and nether quartz | Gives a redstone signal when the block before it changes |

### Workstations and Storage

| Item | How to get it | What it does |
| --- | --- | --- |
| [Smithing table](docs/behavior.md#smithing-table) | Two iron ingots on four planks | Upgrades and trims equipment. Hints show what goes where, and an armor stand shows the result |
| [Grindstone](docs/behavior.md#grindstone) | Two sticks and two planks around a stone slab | Takes the enchantments off an item and gives back part of their experience, or makes one item out of two worn ones, with 5 % of durability on top. Curses stay |
| [Stonecutter](docs/behavior.md#stonecutter) | An iron ingot above three stone | Cuts stone into slabs, stairs, and walls without waste |
| [Blast furnace and smoker](docs/behavior.md#blast-furnace-and-smoker) | A furnace with five iron ingots and three stone, or with four logs | Twice as fast as a furnace, the one for ores and metal, the other for food |
| [Campfire](docs/behavior.md#campfire) | Three sticks around coal above three logs | Cooks four pieces of food without fuel, and smokes. It hurts who stands on it |
| [Barrel](docs/behavior.md#barrel) | Six planks and two wooden slabs | Holds as much as a chest and opens below other blocks |
| [Bundle](docs/behavior.md#bundle) | String above leather. Dyes color it | Holds a stack's worth of different items in one slot. Click with it to pick things up, choose one with the wheel, use it to drop them |
| [Shulker box](docs/behavior.md#shulker-boxes) | Two shulker shells, which are only there in creative mode and with commands, and a chest. Dyes color it | Holds as much as a chest and keeps everything when it breaks |

### Potions and Music

| Item | How to get it | What it does |
| --- | --- | --- |
| [Potion of the turtle master](docs/behavior.md#potion-of-the-turtle-master) | An awkward potion with a turtle shell. Redstone, glowstone dust, and gunpowder work as with others | You are slow, but well protected, for 20 seconds |
| [Potions of wind charging, weaving, oozing, and infestation](docs/behavior.md#potions-of-wind-charging-weaving-oozing-and-infestation) | An awkward potion with a breeze rod, a cobweb, a slime block, or stone | Whoever dies leaves a burst of wind, cobwebs, or two slimes behind; the last lets silverfish out when you are hurt |
| [Dragon's breath](docs/behavior.md#dragons-breath) | Creative mode and commands only | With version for 1.8.9, it turns splash potions into lingering ones |
| [Music discs](docs/behavior.md#music-discs) | Pigstep, otherside, 5, Relic, Creator, Creator (Music Box), Precipice, Tears, Lava Chicken, Bounce, and Flurry. A ghast killed with its own fireball drops Tears, a small zombie riding a chicken drops Lava Chicken, and nine disc fragments make 5. Fragments and the others are only there in creative mode and with commands | Play in a jukebox. The first time you play one, its music is fetched, see [Newer Sounds and Textures](#newer-sounds-and-textures) |

### Together With version

1.8.9 has no offhand, so you block with a shield in the main hand. If you also install [version for 1.8.9](https://github.com/urntt/version-forge), its [offhand](https://github.com/urntt/version-forge/blob/main/docs/behavior.md#offhand-offhand-server-rule) holds shields and totems, and you glide with its poses and camera. Netherite then also has the damage, the toughness, and the sound of the newer game, as far as that mod is set to it.

## World Height

The overworld reaches from -64 to 319 instead of from 0 to 255, in new and in old worlds. You can build, light, and live there as anywhere else. Bedrock stays where it is and nothing is generated below it, so the room below 0 is empty until you fill it, and in survival mode you only get there where bedrock is missing. The Nether and the End keep their heights.

With [ViaForge](https://github.com/urntt/ViaForge), you also see and use what newer servers have at these heights, on servers of 1.17 and later. At most, that is from -128 to 383.

Without this mod, such a world still opens in 1.8.9, but what is below 0 and above 255 is lost where 1.8.9 saves it again.

## Newer Servers

A 1.8.9 client can join newer servers with [ViaForge](https://github.com/urntt/ViaForge) or [ViaProxy](https://github.com/ViaVersion/ViaProxy), or because the server has [ViaVersion](https://github.com/ViaVersion/ViaVersion), [ViaBackwards](https://github.com/ViaVersion/ViaBackwards), and [ViaRewind](https://github.com/ViaVersion/ViaRewind). On a Fabric server, that also takes [ViaFabric](https://modrinth.com/mod/viafabric) and [version](https://github.com/urntt/version) 1.3.0 or newer; without version, 1.8.9 clients currently time out while joining. All of these turn everything that 1.8.9 lacks into something similar, so a trident looks like a sword. With this mod, you see such things as what they are, as far as the mod has them:

- **On every such server:** items with their names, enchantments, and wear, in your hands, in windows, on other players and mobs, on the ground, and in item frames; wind charges; and thrown tridents, as long as whoever threw one still held it.
- **If the server has [version](https://github.com/urntt/version) for its release, from 1.3.0 on:** also all other tridents, spectral arrows, the mod's blocks, the newer sounds, the songs in jukeboxes, the gusts of wind charges, and the four newer effects. With version for 1.8.9 on your side, you also see lingering clouds, what other players hold in the offhand, and how they use it.

This only changes what you see and hear. The server decides what things do, and it still takes them for what it sent you. A few things therefore stay as they are without the mod: you cannot raise a shield of your own or look through a spyglass there, and purple shulker boxes look undyed with older releases of ViaVersion. What this mod does not have looks like whatever the translation makes of it. You only see blocks below 0 and above 255 with ViaForge. Use ViaForge 4.5.0 or newer: the original one is no longer updated, and servers of 26.3 and later sometimes disconnect its players with the message "Invalid move player packet received".

## Newer Sounds and Textures

The content uses sounds and textures of 26.4.1 that 1.8.9 does not have. They belong to Mojang, so the mod does not contain them. It gets them like this:

1. If a launcher has installed Minecraft 26.4.1 on your computer, the mod copies the files from there when the game starts. This works with the official launcher, and with others that keep their files in the same way next to the game's own.
2. Otherwise, the mod asks when the game starts whether it may download them from Mojang's servers. That is about two megabytes; the whole game is not downloaded. You are asked once, and you can open the same screen from the mod's entry in the mod list at any time.
3. The music of the newer discs has up to three megabytes each. It is only copied or downloaded when a jukebox near you plays the disc for the first time, and never downloaded if you declined.
4. Without the files, you hear similar sounds of 1.8.9 and see simple textures drawn for this mod. The newer discs are silent. Everything else works the same.

The files are kept in `newer-assets` in the game's folder, which this mod shares with version for 1.8.9. Delete that folder to remove them and to be asked again. Servers do not need any of this.

## Risks

- **Everyone needs it.** A server with this mod only lets players in who have the same version of it. With the mod you can still join servers without it.
- **Your worlds depend on it.** Worlds keep the blocks and items this mod adds. If you open such a world without the mod, they are lost. Make a backup before you add or remove the mod.
- **Not the newer game.** The content is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
- **Other mods.** Mods that add or change the same things may conflict with this one.

## Installation

1. Install [Minecraft Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.8.9.html) for 1.8.9.
2. Download the jar from this repository's [Releases](https://github.com/urntt/version-extra/releases) page. There is none yet. Until then, each finished run of the [build](https://github.com/urntt/version-extra/actions/workflows/build.yml) has the jar of that day under **Artifacts**, for everyone with a GitHub account.
3. Put the jar into the `mods` folder of every client and of the server. They all need the same version of it, see [Risks](#risks).

These mods are optional:

- [version for 1.8.9](https://github.com/urntt/version-forge) adds the offhand, and newer behavior for much of the content; see [Together With version](#together-with-version).
- [ViaForge](https://github.com/urntt/ViaForge) lets you join servers of other versions; see [Newer Servers](#newer-servers).

## Development

Gradle runs on the JDK version set by `gradle_jdk_version` in `gradle.properties`. It compiles and runs the mod with the Java version set by `java_version` (Java 8, which Minecraft 1.8.9 requires), and downloads that JDK automatically if it is not installed.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`. It includes [Mixin](https://github.com/SpongePowered/Mixin), which the mod uses to change the game and which Forge 1.8.9 does not ship.

Start the game with the mod:

```bash
./gradlew runClient
```

Run the client game tests, which start Minecraft and dedicated servers, create test worlds, and measure how the game behaves:

```bash
./gradlew runClientGameTest
```

The game tests need a display. On a headless Linux machine, run them under Xvfb with Mesa's OpenGL driver and `xrandr`, which the game's LWJGL 2 needs (`xvfb`, `libgl1-mesa-dri`, and `x11-xserver-utils` on Ubuntu):

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

With `-PversionForge=<path>`, the tests also run with [version for 1.8.9](https://github.com/urntt/version-forge) installed. The path is that of its development jar, which `./gradlew shadowJar` writes to `build/intermediates/` there. With `-PviaForgeRuntime=true`, they run with [ViaForge](https://github.com/urntt/ViaForge) and join Mojang's 1.21.11 server through it, to check the world height and what the server's items and entities look like. The build downloads that server from Mojang.

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft Java 版 1.8.9 的 Forge 模组：加入更新版本的内容，例如盾牌、鞘翅和不死图腾。

它是 [1.8.9 版 version](https://github.com/urntt/version-forge) 的搭档。version 把新版本的行为带到 1.8.9，装了和没装它的玩家可以一起玩。新内容做不到这一点：服务器上的每个人都必须认识这些方块和物品。所以它们单独放在这个模组里，两个模组可以各自单独使用，也都可以和 [OptiFine](https://optifine.net/) 一起使用，已用 HD U M5 测试。

**这个模组还在开发中。** 还会加入更多内容，目前还没有发布版本，见[安装](#安装)。

**目录：** [内容](#内容) · [世界高度](#世界高度) · [新版服务器](#新版服务器) · [新版音效和材质](#新版音效和材质) · [风险](#风险) · [安装](#安装) · [开发](#开发) · [许可证](#许可证)

## 内容

每类一张表：[装备](#装备)、[武器](#武器)、[材料和盔甲](#材料和盔甲)、[方块](#方块)、[工作方块和储物](#工作方块和储物)、[药水和音乐](#药水和音乐)。点物品的名字可以看 [docs/behavior.md](docs/behavior.md)（英文）里的详细说明。

除非另有说明，一切都和 Minecraft 26.4.1 里一样。世界生成保持 1.8.9 的样子：世界里和箱子里都找不到新东西。

### 装备

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [盾牌](docs/behavior.md#shield) | 六块木板围着一个铁锭。和旗帜合成后，会带上旗帜的颜色和图案 | 按住右键，挡住来自前方的一切：攻击、箭、爆炸。3 点及以上的伤害会消耗耐久，斧会让它停用 5 秒 |
| [鞘翅](docs/behavior.md#elytra) | 只能在创造模式里或用命令得到 | 穿在胸部，在空中按跳跃键滑翔。能用 432 秒，两个鞘翅可以互相修复。途中使用烟花火箭会拉着你飞一段 |
| [不死图腾](docs/behavior.md#totem-of-undying) | 只能在创造模式里或用命令得到 | 拿在手里时，救你免于一次死亡，虚空除外 |
| [海龟壳](docs/behavior.md#turtle-shell) | 五个海龟鳞甲。鳞甲只能在创造模式里或用命令得到 | 戴在头上，在水下能多呼吸 10 秒 |
| [望远镜](docs/behavior.md#spyglass) | 两个铜锭上面放一个紫水晶碎片 | 按住右键看远处 |

### 武器

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [矛](docs/behavior.md#spears) | 两根木棍和木板、圆石、铜、铁、金或钻石，斜着放。下界合金矛在锻造台里升级。铜只能在创造模式里或用命令得到 | 左键刺中一条线上的所有人，距离 2 到 4.5 格。按住右键端着它跑或骑着冲：越快打得越狠，还能把别人撞下坐骑 |
| [弩](docs/behavior.md#crossbow) | 三根木棍、两根线、一个铁锭和一个绊线钩 | 按住右键装填，之后随时点一下就射。配合 1.8.9 版 version，还能射出副手里的烟花火箭 |
| [三叉戟](docs/behavior.md#trident) | 只能在创造模式里或用命令得到 | 近战很疼，扔出去差不多一样疼：按住右键再松开就扔出去，之后可以捡回来 |
| [重锤](docs/behavior.md#mace-and-heavy-core) | 旋风棒上面放一个沉重核心，两样都只能在创造模式里或用命令得到 | 打得慢，但你落得越深打得越狠，会推开周围的人，而且你自己不会摔伤 |
| 这些武器的附魔 | 附魔台和附魔书。风爆只能在创造模式里或用命令得到 | 矛有突进；弩有快速装填、多重射击和穿透；三叉戟有忠诚、激流、引雷和穿刺；重锤有致密、破甲和风爆 |
| [光灵箭](docs/behavior.md#spectral-arrow) | 一支箭周围放四份荧石粉，合成两支 | 和普通的箭伤害一样。配合 1.8.9 版 version，会让目标发光 10 秒 |
| [风弹](docs/behavior.md#wind-charge) | 一根旋风棒做四个。旋风棒只能在创造模式里或用命令得到 | 打到哪里就在哪里炸开一阵风，把周围的人推飞，几乎不疼。朝脚下扔可以跳得很高。还能推动木门、活板门、栅栏门、拉杆和按钮 |

### 材料和盔甲

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [铜粒、铜工具、铜盔甲、铜马铠](docs/behavior.md#copper) | 用铜锭，形状和铁的一样。马铠只能在创造模式里或用命令得到 | 比石头好，比铁差。盔甲能加纹饰 |
| [粗铁、粗金和它们的块](docs/behavior.md#raw-ores) | 铁矿和金矿会掉落，时运能多掉，精准采集才掉矿石。九个合成一块 | 和矿石一样烧成锭。粗铜只能在创造模式里或用命令得到 |
| [下界合金碎片、锭、块](docs/behavior.md#netherite) | 烧炼远古残骸得到碎片，四个碎片加四个金锭合成锭，九个锭合成块 | 最好的装备所用的材料。用它做的东西会浮在岩浆上，不会烧掉 |
| [下界合金工具和盔甲](docs/behavior.md#netherite) | 在锻造台里用下界合金升级模板和下界合金锭升级钻石装备 | 各方面都比钻石好，附魔和损耗都会保留。每件盔甲抵抗十分之一的击退 |
| [下界合金马铠](docs/behavior.md#netherite) | 用同样的方法升级钻石马铠 | 比钻石马铠更能保护马 |
| [锻造模板](docs/behavior.md#smithing-table) | 只能在创造模式里或用命令得到。大多数可以用七颗钻石和一个方块复制 | 每次升级和每次加纹饰都要用 |
| [盔甲纹饰](docs/behavior.md#armor-trims) | 在锻造台里放上盔甲、模板和材料 | 18 种花纹，11 种颜色，穿在身上和物品图标上都看得到 |
| 远古残骸、紫水晶碎片、铜锭、树脂砖 | 只能在创造模式里或用命令得到，碎片也能从紫水晶簇得到 | 残骸用来烧炼碎片。碎片和铜用来做上面的东西，除残骸外都是纹饰的颜色 |

### 方块

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [混凝土](docs/behavior.md#concrete-and-glazed-terracotta) | 四块沙子、四块沙砾和一份染料合成八块粉末，粉末碰到水变成混凝土 | 16 种颜色的鲜艳方块 |
| [带釉陶瓦](docs/behavior.md#concrete-and-glazed-terracotta) | 烧炼染色陶瓦 | 16 种花纹，方向随你怎样放。活塞只能推，不能拉 |
| [紫水晶块、紫晶芽、紫水晶簇](docs/behavior.md#amethyst) | 四个碎片合成一块。紫水晶母岩只能在创造模式里或用命令得到 | 母岩会长出紫水晶簇，每个掉落四个碎片。踩上去、被箭射中会叮当响 |
| [遮光玻璃](docs/behavior.md#tinted-glass) | 玻璃周围放四个紫水晶碎片，合成两块 | 看得穿，但不透光 |
| [岩浆块](docs/behavior.md#magma-block) | 四个岩浆膏 | 会发光，不潜行走上去会受伤，上面的火不会熄灭。装了 version-forge 时，会把上方水里的东西往下拉 |
| [侦测器](docs/behavior.md#observer) | 六块圆石、两份红石和一个下界石英 | 前面的方块一变，就发出红石信号 |

### 工作方块和储物

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [锻造台](docs/behavior.md#smithing-table) | 四块木板上面放两个铁锭 | 升级装备，给盔甲加纹饰。提示会告诉你每格放什么，盔甲架会展示结果 |
| [砂轮](docs/behavior.md#grindstone) | 两根木棍、两块木板和一个石台阶 | 去掉物品的附魔并返还一部分经验，或者把两件磨损的物品合成一件，再多给 5% 的耐久。诅咒去不掉 |
| [切石机](docs/behavior.md#stonecutter) | 三块石头上面放一个铁锭 | 把石头切成台阶、楼梯和墙，不浪费 |
| [高炉和烟熏炉](docs/behavior.md#blast-furnace-and-smoker) | 熔炉加五个铁锭和三块石头，或者加四块原木 | 比熔炉快一倍，一个烧矿石和金属，一个烤食物 |
| [营火](docs/behavior.md#campfire) | 三根木棍围着煤炭，下面三块原木 | 不用燃料就能烤四份食物，会冒烟。踩上去会受伤 |
| [木桶](docs/behavior.md#barrel) | 六块木板和两个木台阶 | 和箱子装得一样多，上面压着方块也能打开 |
| [收纳袋](docs/behavior.md#bundle) | 皮革上面放一根线。能用染料染色 | 一格里装下一组杂物。拿着它点击就能装东西，用滚轮选一种，使用它会把东西倒出来 |
| [潜影盒](docs/behavior.md#shulker-boxes) | 两个潜影壳和一个箱子。潜影壳只能在创造模式里或用命令得到。能用染料染色 | 和箱子装得一样多，挖掉以后东西还在里面 |

### 药水和音乐

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| [神龟药水](docs/behavior.md#potion-of-the-turtle-master) | 粗制的药水加海龟壳。红石、荧石粉和火药的作用和别的药水一样 | 20 秒内走得很慢，但很耐打 |
| [蓄风、盘丝、渗浆和虫蚀药水](docs/behavior.md#potions-of-wind-charging-weaving-oozing-and-infestation) | 粗制的药水加旋风棒、蜘蛛网、黏液块或石头 | 死的时候留下一阵风、蜘蛛网或两只史莱姆；最后一种会在受伤时钻出蠹虫 |
| [龙息](docs/behavior.md#dragons-breath) | 只能在创造模式里或用命令得到 | 配合 1.8.9 版 version，把喷溅药水变成滞留药水 |
| [音乐唱片](docs/behavior.md#music-discs) | Pigstep、otherside、5、Relic、Creator、Creator（八音盒）、Precipice、Tears、Lava Chicken、Bounce 和 Flurry。用恶魂自己的火球打死它会掉落 Tears，骑着鸡的小僵尸会掉落 Lava Chicken，九个唱片残片合成 5。残片和其余的唱片只能在创造模式里或用命令得到 | 放进唱片机播放。第一次播放某一张时才去取它的音乐，见[新版音效和材质](#新版音效和材质) |

### 和 version 一起用

1.8.9 没有副手，所以用主手里的盾牌格挡。如果同时安装 [1.8.9 版 version](https://github.com/urntt/version-forge)，它的[副手](https://github.com/urntt/version-forge/blob/main/docs/behavior.md#offhand-offhand-server-rule)可以拿盾牌和图腾，滑翔时也会用上它的姿态和视角。下界合金也会有新版本的伤害、韧性和音效，看那个模组怎样设置。

## 世界高度

主世界的范围是 −64 到 319，而不是 0 到 255，新存档和旧存档都一样。你可以像在别处一样在那里建造、照明和生活。基岩的位置不变，它下面不会生成任何东西，所以 0 以下是空的，要由你自己填；在生存模式里，只有基岩有缺口的地方才下得去。下界和末地的高度不变。

装上 [ViaForge](https://github.com/urntt/ViaForge) 后，在 1.17 及以上的服务器上，你也能看到并使用这些高度里的东西，最多从 −128 到 383。

不装本模组时，1.8.9 仍然能打开这样的存档，但在它重新保存过的地方，0 以下和 255 以上的内容会丢失。

## 新版服务器

1.8.9 客户端可以用 [ViaForge](https://github.com/urntt/ViaForge) 或 [ViaProxy](https://github.com/ViaVersion/ViaProxy) 加入新版服务器，也可以加入装了 [ViaVersion](https://github.com/ViaVersion/ViaVersion)、[ViaBackwards](https://github.com/ViaVersion/ViaBackwards) 和 [ViaRewind](https://github.com/ViaVersion/ViaRewind) 的新版服务器。Fabric 服务器还要装 [ViaFabric](https://modrinth.com/mod/viafabric) 和 [version](https://github.com/urntt/version) 1.3.0 或更新版本；没装 version 时，1.8.9 客户端目前会在加入时超时。它们会把 1.8.9 没有的东西换成相近的东西，所以三叉戟看起来是一把剑。装上本模组后，只要是本模组里有的东西，你看到的就是它本来的样子：

- **在所有这样的服务器上：** 物品（包括名称、附魔和损耗），不论在你手里、在界面里、在其他玩家和生物身上、在地上还是在物品展示框里；风弹；还有投出的三叉戟，前提是投掷者投出时手里还拿着它。
- **如果服务器装了对应版本的 [version](https://github.com/urntt/version)（1.3.0 及以上）：** 还有其余所有三叉戟、光灵箭、本模组的方块、新版音效、唱片机里的歌、风弹爆开的阵风，以及四种新的状态效果。如果你还装了 1.8.9 版 version，也能看到滞留药水的云、其他玩家副手里的物品和他们怎样使用副手。

这只改变你看到和听到的。东西有什么作用由服务器决定，服务器仍然把它们当作它发给你的东西。所以有几件事和没装本模组时一样：你在那里不能举起自己的盾牌，也不能用望远镜看；ViaVersion 版本较旧时，紫色潜影盒看起来没有染色。本模组没有的东西，看起来仍是转换后的样子。0 以下和 255 以上的方块只有用 ViaForge 时才看得到。请用 ViaForge 4.5.0 或更新版本：原版已经不再更新，26.3 及以上的服务器有时会以“Invalid move player packet received”断开用它加入的玩家。

## 新版音效和材质

这些内容用到了 1.8.9 没有的 26.4.1 音效和材质。它们属于 Mojang，所以本模组不包含它们，而是这样取得：

1. 如果某个启动器已经在你的电脑上安装了 Minecraft 26.4.1，本模组会在游戏启动时从那里复制这些文件。官方启动器可以，其他把文件以同样方式放在游戏文件旁边的启动器也可以。
2. 否则，本模组会在游戏启动时询问能不能从 Mojang 的服务器下载。总共约 2 MB，不会下载整个游戏。只会问一次，之后随时可以从模组列表里本模组的条目打开同一个界面。
3. 新唱片的音乐每张最多 3 MB，只在你附近的唱片机第一次播放那张唱片时才复制或下载；如果你拒绝过下载，就不会下载。
4. 没有这些文件时，你听到的是 1.8.9 里相近的音效，看到的是为本模组画的简单材质，新唱片没有声音。其他一切都一样。

文件保存在游戏文件夹里的 `newer-assets`，和 1.8.9 版 version 共用。删除这个文件夹就能移除它们，并会重新询问。服务器不需要这些文件。

## 风险

- **每个人都要装。** 装了本模组的服务器只让装有相同版本的玩家进入。装了本模组的你仍然可以进入没装它的服务器。
- **存档会依赖它。** 存档会保存本模组加入的方块和物品。不装本模组就打开这样的存档，它们会丢失。添加或移除本模组之前请先备份。
- **不是真正的新版本。** 这些内容是在 1.8.9 里重新实现的，并不是运行新版本的代码，所以有些细节不可能完全一样。
- **其他模组。** 加入或修改同样内容的模组可能和本模组冲突。

## 安装

1. 安装 1.8.9 的 [Minecraft Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.8.9.html)。
2. 从仓库的[发布页](https://github.com/urntt/version-extra/releases)下载模组。目前还没有发布版本；在那之前，每次[构建](https://github.com/urntt/version-extra/actions/workflows/build.yml)完成后，页面下方的 **Artifacts** 里有当天的 jar，登录 GitHub 就能下载。
3. 将下载的模组 jar 放进每个客户端和服务器的 `mods` 文件夹。它们的版本必须相同，见[风险](#风险)。

以下模组可选安装：

- [1.8.9 版 version](https://github.com/urntt/version-forge)：加入副手，并让许多内容有新版本的行为，见[和 version 一起用](#和-version-一起用)。
- [ViaForge](https://github.com/urntt/ViaForge)：可以用它加入其他版本的服务器，见[新版服务器](#新版服务器)。

## 开发

Gradle 使用 `gradle.properties` 里 `gradle_jdk_version` 指定的 JDK 版本运行，并用 `java_version` 指定的 Java 版本（Java 8，Minecraft 1.8.9 需要它）编译和运行模组。如果没有安装这个 JDK，Gradle 会自动下载。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。它包含了 [Mixin](https://github.com/SpongePowered/Mixin)：模组用它来修改游戏，而 Forge 1.8.9 本身不带 Mixin。

启动带有本模组的游戏：

```bash
./gradlew runClient
```

运行客户端游戏测试。它会启动 Minecraft 和专用服务器、创建测试世界，并测量游戏的行为：

```bash
./gradlew runClientGameTest
```

游戏测试需要显示器。在没有显示器的 Linux 机器上，请在 Xvfb 下运行，并安装 Mesa 的 OpenGL 驱动和 `xrandr`，游戏使用的 LWJGL 2 需要它们（在 Ubuntu 上是 `xvfb`、`libgl1-mesa-dri` 和 `x11-xserver-utils`）：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

加上 `-PversionForge=<路径>` 时，测试会同时装上 [1.8.9 版 version](https://github.com/urntt/version-forge)。路径指向它的开发版 jar，在那个仓库里运行 `./gradlew shadowJar` 后位于 `build/intermediates/`。加上 `-PviaForgeRuntime=true` 时，测试会带着 [ViaForge](https://github.com/urntt/ViaForge) 运行，并通过它加入 Mojang 的 1.21.11 服务器。构建时会从 Mojang 下载这个服务器。

测试的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
