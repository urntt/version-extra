# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`version-extra` is a [Forge](https://files.minecraftforge.net/) mod for Minecraft: Java Edition 1.8.9 that adds content of newer Minecraft versions which 1.8.9 lacks, such as the shield, the elytra, and netherite.

It is the companion of [urntt/version-forge](https://github.com/urntt/version-forge), which brings newer *behavior* to 1.8.9 and never requires the other side to have it. The two are separate because of one rule, which the user set: **whatever would keep players without the mod off a server belongs here, everything else belongs in version-forge.**

Related repositories, all by the same author:

- [urntt/version-forge](https://github.com/urntt/version-forge) is the model for this one: the build, Mixin in the jar, the configuration screen, the tests, and CI. Keep the two consistent where they overlap.
- [urntt/invisibility-forge](https://github.com/urntt/invisibility-forge), [urntt/nojumpdelay-forge](https://github.com/urntt/nojumpdelay-forge), and [urntt/dglab-forge](https://github.com/urntt/dglab-forge) are the author's other mods for 1.8.9.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- The only target is Minecraft 1.8.9 with Forge 11.15.1.2318, the final Forge build for 1.8.9.
- `gradle.properties` is the single source of truth for the mod, Minecraft, Forge, MCP mappings, Gradle plugin, Mixin, and Java versions. `settings.gradle.kts`, `build.gradle.kts`, `mcmod.info`, `version.properties` (where Forge reads the mod version), the mixin configs, and the CI workflows read them from there; do not restate them elsewhere. The one exception is `@Mod(acceptedMinecraftVersions = "[1.8.9]")`, which must be a compile-time constant and repeats the fixed target.
- The toolchain, the build setup, and the reasons for them are those of version-forge, which its `AGENTS.md` records. Change them in both repositories together.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `version-extra` |
| Display name | `version-extra` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.versionextra` |
| Version format | `<SemVer>+1.8.9`, for example `1.0.0+1.8.9` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+1.8.9` suffix is build metadata naming the Minecraft version. Version numbers start at `1.0.0`, independent of version-forge's releases.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly state the risks, in both languages:
  - A server with the mod only lets players in who have the same version of it.
  - Worlds keep the mod's blocks and items. Without the mod they are lost.
  - The content is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
  - Other mods that add or change the same things may conflict.
- The mod must never try to hide itself from or bypass server anti-cheat systems.

### Scope and behavior

- **What belongs here.** Content that needs an id of its own on both sides (blocks, items, entities, potions), or a world the unmodified client cannot show, so that a player without the mod could not play on the server. A mechanic that a server can offer while players without the mod still join belongs in version-forge, even if they cannot see all of it.
- **Which content.** The user chose the shield, the elytra, the totem of undying, the grindstone, the smithing table with the upgrade of equipment, everything made of netherite with the horse armor, armor trims, dragon's breath, and the greater world height. From a second list, whose texts are the authority on each item, they chose:
  - copper nuggets, tools, armor, and horse armor, without any copper blocks; raw iron and gold with their blocks, which the ores always drop, without a setting;
  - spears of all seven materials with Lunge, the crossbow with Multishot, Quick Charge, and Piercing, the trident with Loyalty, Riptide, Channeling, and Impaling, and the mace with the heavy core, Density, Breach, and Wind Burst;
  - the block of amethyst, budding amethyst, buds, and clusters, tinted glass, and the spyglass; the turtle shell with the scute, the potion of the turtle master, and the spectral arrow;
  - 11 music discs and the disc fragment: Tears and Lava Chicken as 26.4.1 gives them in survival, the others only in creative mode and with commands;
  - the breeze rod, the wind charge, and the potions of wind charging, weaving, oozing, and infestation; the shulker shell and shulker boxes; bundles, all in 16 colors;
  - the observer, concrete with its powder, glazed terracotta, the barrel, the blast furnace, which takes stone instead of smooth stone, the smoker, the campfire, and the stonecutter;
  - the magma block, crafted from magma cream.

  They decided against the breeze and the shulker: no new mobs. Ask before adding anything else.
- **World generation stays 1.8.9's.** Nothing new is generated and no chest holds anything new: no ancient debris, no smithing templates. What 26.4.1 only gives there or from creatures 1.8.9 lacks cannot be had in survival, only in creative mode and with commands. Do not invent another way to get it.
- **Upgrading equipment** takes the smithing template, as in 26.4.1.
- **World height.** Worlds reach from -64 to 319. Old worlds stay as they are, and nothing fills the new room below 0. Newer servers that the player joins through ViaForge show the same heights. Ask `height/Heights` for them, never write 0 or 256.
- **Newer servers.** The user decided that clients see what ViaVersion, ViaBackwards, and ViaRewind have translated as what it really is, as far as the mod has it, in two steps: what the client finds out by itself (items, wind charges, and tridents from their thrower's hand), and what a server with urntt/version tells it on the channel `version:content`. Both only change what the player sees and hears. Damage, hits, and crafting stay with the server, which must only get to hear about the items that it sent (`OriginalItems.sent`), so never act on what an item is shown as. What the mod lacks stays as it was translated. The messages are described in urntt/version's `ContentMessage`; change both together, raise the format's number, and keep the bytes in the tests of both the same.
- **Dragon's breath** is what version-forge's lingering potions are brewed with when both mods are installed.
- **Reference behavior.** The behavior is taken from the real code of Minecraft 26.4.1, not from memory, wikis, or other mods. It is reimplemented in this mod's own code; decompiled Minecraft code is never copied or committed. Where the code depends on something 1.8.9 lacks, record the difference in `docs/behavior.md`, which describes each kind of content, how the mod reproduces it, and what the tests measure.
- **Assets.** Never ship Mojang's textures, models, sounds, or music. The user approved the plan that version-forge's `AGENTS.md` describes under "Newer sounds and textures": take them from the player's own copy of the newer release or, once the player allows it, from Mojang's servers, and use drawings of the mod's own and similar sounds of 1.8.9 until then. The music of the newer discs is too large to download with the rest: a disc whose music the player's own Minecraft lacks is downloaded when it is first played, one at a time and without another question. Both mods share the folder and the player's answer, so carry changes to that code (`client/assets`, `gradle/newer-assets.gradle.kts`, and their tests) over to both. `assets/version-extra/newer_assets/features.json` lists the files that each item uses; after changing it, run `./gradlew updateNewerAssets -PnewerMinecraft=<version>`, which needs the internet and writes `files.json`. The mod's own drawings have the same names under `assets/version-extra/textures`, and the similar sounds are in `sounds.json`.
- **Joining.** The mod declares no `acceptableRemoteVersions`. By Forge's default, a server with the mod then refuses clients without it or with another version of it, and says so before they enter the world, while a client with the mod can join every server, including those without Forge. `VersionExtraServerGameTest` checks both.
- **Independent of version-forge.** Each mod works without the other. Where one gains from the other, such as a shield in version-forge's offhand, it may use the other's public classes when it is installed, from a class of its own and through a bridge. `hand/Hands` is the bridge for the offhand: `VersionForgeHands` is its only class that refers to version-forge, and is loaded only when that mod is there. Otherwise players only have a main hand.
- Registered names use the mod's own namespace, for example `version-extra:shield`. Keep them stable, because worlds store them.

### Localization

- All user-facing text uses translation keys. Never hard-code display strings.
- Provide translations in `assets/version-extra/lang/en_US.lang` and `zh_CN.lang` (the 1.8.9 `.lang` format), and keep both complete whenever a translation key is added or changed. Name the content as Minecraft 26.4.1 does in each language.
- The description in `mcmod.info` is English only, because Forge does not translate mod metadata.

### Dependencies

- Required: Minecraft Forge only.
- Bundled: [Mixin](https://github.com/SpongePowered/Mixin) `0.7.11-SNAPSHOT`, set up as in version-forge. Mixins use only what Mixin 0.7.11 offers; [MixinExtras](https://github.com/LlamaLad7/MixinExtras) does not start with it.
- Code must work with the libraries bundled with Minecraft 1.8.9 (for example Guava 17 and Gson 2.2.4) and with the Java 8 language level.
- Optional: [ViaForge](https://github.com/urntt/ViaForge), compile-only and never bundled, for the heights of newer servers. Only `com.urntt.versionextra.client.compat.viaforge` references its classes and those of ViaVersion, and is only loaded when ViaForge is there. It reaches into the step of ViaVersion that translates from 1.17 to 1.16; its version is in `gradle.properties`. This is the user's fork, which carries on the archived original from 4.5.0 on, and the build takes the jar from its GitHub release. Update it when the fork has a new release.
- OptiFine is neither a dependency nor part of the build or the tests, because it must not be redistributed. When that was last checked by hand, every mixin applied with all of its versions for 1.8.9 (HD_U_H5 to M6_pre2), and the game tests passed in a normal game with M5.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds the mod, `src/test` the unit tests, and `src/gametest` a development-only test mod with its own mixins that only the `runClientGameTest` task loads. Forge finds a development mod's assets next to its classes, so the build puts resources into the classes directory.
- Forge 1.8.9 loads one jar on both sides. Classes that only a client has are referenced only from `com.urntt.versionextra.client` and from the mixins that `mixins.version-extra.json` lists under `client`. A dedicated server fails on any other reference, in part only in its log, which `VersionExtraServerGameTest` checks.
- Inside `com.urntt.versionextra`, `item` holds the items and recipes, `block` the blocks, `projectile` what hits blocks, `gui` what the windows of blocks have in common, and a package for each kind of content, such as `shield` or `campfire`, its rules for both sides (`ore` has the raw ores, `horse` the horse armor, `cooldown` those of items); `height` has how far down and up worlds go, `compat` what the mod tells version-forge about its equipment and its worlds, `hand` how items are held and used, `network` the messages, `sound` the sounds that the server plays, `client` the same subjects as they are seen and heard, `client/translated` what newer servers have sent as something else, and `mixin` the mixins by subject, with those that only clients have under `mixin/client`.
- Read the code that a mixin targets as Forge patches it, not only vanilla's.
- The mod must also work with OptiFine, which replaces many of the game's classes before mixins see them; an injection that finds nothing crashes the game. Its classes also leave out some of Forge's hooks: from HD U L5 on, nothing calls `ItemRecord.getRecordResource` and `Item.showDurabilityBar`, and M5 does not post `ChunkWatchEvent.UnWatch`. Prefer what both versions of a method have in common. Where that is not possible, put the mixin into a package named `vanilla` or `optifine`: `core.MixinPlugin` says which versions of OptiFine each is for, and leaves out the wrong ones.
- Mixins must also work next to version-forge's. Two mixins cannot redirect the same call or change the same constant, so inject where version-forge already does one of these.
- Some getters exist only on clients, for example `EntityPlayer.getItemInUse()` and `EntityLivingBase.getCurrentArmor(int)`. `SidesTest` finds uses of them in code for both sides; use `ItemUse` and `getEquipmentInSlot` there.
- Mixins: name handler methods `versionextra$<what>`. Avoid `@Overwrite`. Never add an override of an inherited method to a vanilla class in a mixin; inject into the class that declares the method instead. Read the whole method before injecting into it, and pick the injection point that depends on the least of its structure. Mark every other method and field a mixin adds with `@Unique`: Mixin otherwise keeps only one of two methods with the same name in one class, and only logs that. Prefer Forge's own hooks and events where they do the job.
- The icon's source is `art/icon.svg`: the clock arrow of version's icon around a plus sign. `src/main/resources/assets/version-extra/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes.

### Testing

- The client game tests in `src/gametest` start Minecraft, create superflat worlds, and measure the game. `VersionExtraGameTestMod` lists them. Run them with `./gradlew runClientGameTest`, which starts from a fresh run directory and fails if the game exits with a non-zero code; `-PgameTests=<class>,<class>` runs only those classes, and `-PgameTests=1/2` the first of two parts of all of them. `README.md` describes how to run them on a headless machine.
- `ClientGameTestContext` and `DedicatedServer` are version-forge's, where they are described; carry fixes over to both.
- `VersionExtraClientGameTest` checks the mod's metadata and measures vanilla's highest jump, 1.24919 blocks, which proves that measurements are exact. `VersionExtraServerGameTest` joins real dedicated servers, one with the mod and one without it, and logs in as a client without Forge (`VanillaLogin`).
- The other game tests each check one kind of content: `VersionExtraShieldGameTest`, `VersionExtraElytraGameTest`, and `VersionExtraTotemGameTest` how it works, `VersionExtraTablesGameTest` the grindstone and the smithing table, `VersionExtraNetheriteGameTest`, `VersionExtraTrimsGameTest`, and `VersionExtraCopperGameTest` how the equipment works and looks, `VersionExtraColorsGameTest`, `VersionExtraAmethystGameTest`, `VersionExtraStorageGameTest` (barrels), `VersionExtraObserverGameTest`, `VersionExtraFurnacesGameTest`, `VersionExtraCampfireGameTest`, `VersionExtraStonecutterGameTest`, and `VersionExtraMagmaGameTest` the blocks that they name, `VersionExtraBundleGameTest` and `VersionExtraShulkerBoxGameTest` what holds other items, `VersionExtraHeightGameTest` and `VersionExtraHeightBlocksGameTest` what happens at the new heights, and `VersionExtraShieldLooksGameTest`, `VersionExtraElytraLooksGameTest`, and `VersionExtraHeightLooksGameTest` how all of this is drawn. They compare with numbers that were calculated from 26.4.1's code apart from the mod, not with what the mod gave once. `DrawnVertices`, `DrawnItems`, and `ModelView` record what the game draws, `PlayedSounds` what it plays, and `TestWorld` sets the world up. Players are invulnerable for three seconds after joining, which `TestWorld.moveToOrigin` ends.
- `-PversionForge=<path of its development jar>` runs every test together with version-forge, as `README.md` describes. `VersionExtraBothModsGameTest`, `VersionExtraBothModsEquipmentGameTest`, `VersionExtraBothModsWeaponsGameTest`, `VersionExtraBothModsHeightGameTest`, and `VersionExtraBothModsMagmaGameTest` check what the two do together and are skipped without version-forge.
- With `-PviaForgeRuntime=true`, the tests run with ViaForge, and `VersionExtraViaForgeGameTest` joins Mojang's 1.21.11 server through it. The build downloads that server, checked against the SHA-1 in `gradle.properties`; it is never committed or bundled, and the test accepts the Minecraft EULA only for that local server. `VersionExtraTranslatedGameTest` joins the same server and checks every item of the mod as ViaBackwards and ViaRewind translate it, and wind charges and tridents. Run the tests alone and with each of the two mods before pushing.
- `VersionExtraServerContentGameTest` lets the world's own server send the messages of one with urntt/version, whose `VersionOlderClientGameTest` checks when such a server sends them.
- `src/test` holds the unit tests: how the translated items are recognized, the download and the search for the newer files, how pictures are read and recolored, the angles of the wings, how sections are numbered and sent, the translations, `ModelsTest`, which finds models that 1.8.9 cannot read, and `SidesTest`. Items and blocks do not exist there, since the game does not start.
- `LogWatch` reads the game's log during all tests and fails the test in which the mod caused a warning or an error, for example an exception in what a packet does, an OpenGL error, or a missing sound, which the game only logs. A test that causes one on purpose says so with `LogWatch.expect`.
- `VersionExtraEverythingGameTest` goes through all blocks, entities, and items with everything as in the newer version, which is how players use the mod. Add what is new to it if it does not find it by itself. After a larger change, also play with random input and commands for a while, as nobody thinks of every combination.
- Every test must be shown to be able to fail: break what it checks, see it fail, and restore it.
- A successful build does not prove that a mixin has the intended effect; only the client game tests do. Keep them passing and extend them when behavior changes.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request, in one job each alone, together with the newest version-forge, and with ViaForge, and uploads the jar, the screenshots, and the logs of the test servers.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+1.8.9`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- `README.md` lists the content in a table for each kind, in both languages, and an item's name links to its section in `docs/behavior.md`. `DocumentsTest` checks that every link in the documents leads somewhere.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game test pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
