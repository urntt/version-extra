# version-extra

## English

English | [中文](#中文)

A Forge mod for Minecraft: Java Edition 1.8.9 that adds content of newer Minecraft versions, such as the shield, the elytra, and netherite.

It is the companion of [version for 1.8.9](https://github.com/urntt/version-forge), which brings newer behavior to 1.8.9 and lets players with and without it play together. Content cannot do that: everyone on a server needs to know its blocks and items. So it has a mod of its own, and each of the two works without the other.

**This mod is in early development.** It has no content yet, and there is no release to download.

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

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft Java 版 1.8.9 的 Forge 模组：加入更新版本的内容，例如盾牌、鞘翅和下界合金。

它是 [1.8.9 版 version](https://github.com/urntt/version-forge) 的搭档。version 把新版本的行为带到 1.8.9，装了和没装它的玩家可以一起玩。新内容做不到这一点：服务器上的每个人都必须认识这些方块和物品。所以它们单独放在这个模组里，两个模组可以各自单独使用。

**这个模组还在开发初期。** 目前没有任何内容，也没有可以下载的版本。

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

测试的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
