# version-extra

## English

English | [中文](#中文)

A Forge mod for Minecraft: Java Edition 1.8.9 that adds content of newer Minecraft versions, such as the shield, the elytra, and the totem of undying.

It is the companion of [version for 1.8.9](https://github.com/urntt/version-forge), which brings newer behavior to 1.8.9 and lets players with and without it play together. Content cannot do that: everyone on a server needs to know its blocks and items. So it has a mod of its own, and each of the two works without the other.

**This mod is in development.** More content is planned, and there is no release to download yet.

## Content

Everything works as in Minecraft 26.4.1 unless noted. World generation stays 1.8.9's: nothing new is found in the world or in chests.

| Item | How to get it | What it does |
| --- | --- | --- |
| Shield | Six planks around an iron ingot. With a banner, it takes on the banner's color and patterns | Hold right-click to block everything that comes from the front: hits, arrows, explosions. Hits of 3 and more wear it off, and an axe disables it for 5 seconds |
| Elytra | Creative mode and commands only | Wear it on the chest and press jump in the air to glide. It lasts for 432 seconds; two of them repair each other. A firework rocket used on the way pulls you along for a while |
| Totem of undying | Creative mode and commands only | Saves you from dying once while it is in your hand, except in the void |

1.8.9 has no offhand, so you block with a shield in the main hand. If you also install [version for 1.8.9](https://github.com/urntt/version-forge), its offhand holds shields and totems, and you glide with its poses and camera.

## Newer Sounds and Textures

The content uses sounds and textures of 26.4.1 that 1.8.9 does not have. They belong to Mojang, so the mod does not contain them. It gets them like this:

1. If a launcher has installed Minecraft 26.4.1 on your computer, the mod copies the files from there when the game starts. This works with the official launcher, and with others that keep their files in the same way next to the game's own.
2. Otherwise, the mod asks when the game starts whether it may download them from Mojang's servers. That is less than one megabyte; the whole game is not downloaded. You are asked once, and you can open the same screen from the mod's entry in the mod list at any time.
3. Without the files, you hear similar sounds of 1.8.9 and see simple textures drawn for this mod. Everything else works the same.

The files are kept in `newer-assets` in the game's folder, which this mod shares with version for 1.8.9. Delete that folder to remove them and to be asked again. Servers do not need any of this.

## Risks

- **Everyone needs it.** A server with this mod only lets players in who have the same version of it. With the mod you can still join servers without it.
- **Your worlds depend on it.** Worlds keep the blocks and items this mod adds. If you open such a world without the mod, they are lost. Make a backup before you add or remove the mod.
- **Not the newer game.** The content is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
- **Other mods.** Mods that add or change the same things may conflict with this one.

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

With `-PversionForge=<path>`, the tests also run with [version for 1.8.9](https://github.com/urntt/version-forge) installed. The path is that of its development jar, which `./gradlew shadowJar` writes to `build/intermediates/` there.

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft Java 版 1.8.9 的 Forge 模组：加入更新版本的内容，例如盾牌、鞘翅和不死图腾。

它是 [1.8.9 版 version](https://github.com/urntt/version-forge) 的搭档。version 把新版本的行为带到 1.8.9，装了和没装它的玩家可以一起玩。新内容做不到这一点：服务器上的每个人都必须认识这些方块和物品。所以它们单独放在这个模组里，两个模组可以各自单独使用。

**这个模组还在开发中。** 还会加入更多内容，目前没有可以下载的版本。

## 内容

除非另有说明，一切都和 Minecraft 26.4.1 里一样。世界生成保持 1.8.9 的样子：世界里和箱子里都找不到新东西。

| 物品 | 怎样得到 | 作用 |
| --- | --- | --- |
| 盾牌 | 六块木板围着一个铁锭。和旗帜合成后，会带上旗帜的颜色和图案 | 按住右键，挡住来自前方的一切：攻击、箭、爆炸。3 点及以上的伤害会消耗耐久，斧会让它停用 5 秒 |
| 鞘翅 | 只能在创造模式里或用命令得到 | 穿在胸部，在空中按跳跃键滑翔。能用 432 秒，两个鞘翅可以互相修复。途中使用烟花火箭会拉着你飞一段 |
| 不死图腾 | 只能在创造模式里或用命令得到 | 拿在手里时，救你免于一次死亡，虚空除外 |

1.8.9 没有副手，所以用主手里的盾牌格挡。如果同时安装 [1.8.9 版 version](https://github.com/urntt/version-forge)，它的副手可以拿盾牌和图腾，滑翔时也会用上它的姿态和视角。

## 新版音效和材质

这些内容用到了 1.8.9 没有的 26.4.1 音效和材质。它们属于 Mojang，所以本模组不包含它们，而是这样取得：

1. 如果某个启动器已经在你的电脑上安装了 Minecraft 26.4.1，本模组会在游戏启动时从那里复制这些文件。官方启动器可以，其他把文件以同样方式放在游戏文件旁边的启动器也可以。
2. 否则，本模组会在游戏启动时询问能不能从 Mojang 的服务器下载。总共不到 1 MB，不会下载整个游戏。只会问一次，之后随时可以从模组列表里本模组的条目打开同一个界面。
3. 没有这些文件时，你听到的是 1.8.9 里相近的音效，看到的是为本模组画的简单材质。其他一切都一样。

文件保存在游戏文件夹里的 `newer-assets`，和 1.8.9 版 version 共用。删除这个文件夹就能移除它们，并会重新询问。服务器不需要这些文件。

## 风险

- **每个人都要装。** 装了本模组的服务器只让装有相同版本的玩家进入。装了本模组的你仍然可以进入没装它的服务器。
- **存档会依赖它。** 存档会保存本模组加入的方块和物品。不装本模组就打开这样的存档，它们会丢失。添加或移除本模组之前请先备份。
- **不是真正的新版本。** 这些内容是在 1.8.9 里重新实现的，并不是运行新版本的代码，所以有些细节不可能完全一样。
- **其他模组。** 加入或修改同样内容的模组可能和本模组冲突。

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

加上 `-PversionForge=<路径>` 时，测试会同时装上 [1.8.9 版 version](https://github.com/urntt/version-forge)。路径指向它的开发版 jar，在那个仓库里运行 `./gradlew shadowJar` 后位于 `build/intermediates/`。

测试的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
