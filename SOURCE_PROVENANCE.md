# Source provenance — Minecolonies Build Mode

resolved_on: 2026-10-24

## Upstream resolution

| Field | Value |
|---|---|
| resolved | YES (artifact-level) |
| resolution_method | Modrinth API (`/v2/project/minecolonies-build-mode`, `/v2/project/.../version`) |
| modrinth_project | `ln7ssyEp` (slug `minecolonies-build-mode`) |
| canonical_repo | **none** — `source_url` is null on Modrinth; GitHub search (`colonybuildmode`, `colony build mode minecolonies`, author `legostein7` user repos) returned no matches |
| vcs_host | none |
| artifact | `colonybuildmode-1.4.0.jar` from Modrinth CDN (`cdn.modrinth.com/data/ln7ssyEp/versions/mCyt21KE/...`) |
| HEAD | version 1.4.0, published 2026-07-13 |
| source_minecraft_versions | 1.21.1 |
| source_loaders | neoforge (NeoForge 21.1, Java 21) |

## Why a binary reconstruction was used

The project has no public sources. The upstream artifact is MIT-licensed (the author's
public declaration on Modrinth), which explicitly grants the right to copy, modify and
redistribute. The reconstruction therefore follows the artifact license and is
documented file-by-file rather than guessed.

## Decompilation

| Field | Value |
|---|---|
| Tool | Vineflower 1.11.1 (`org.vineflower:vineflower:1.11.1`, Maven Central) |
| Source of tool | downloaded on FI from `https://repo1.maven.org/maven2/org/vineflower/vineflower/1.11.1/vineflower-1.11.1.jar` |
| Command | `java -jar /tmp/vineflower.jar --silent /tmp/colonybuildmode-1.4.0.jar /tmp/cbm-decomp/out` (on FI) |
| Decompiled tree retained at | NL: `/root/home/scratch/cbm-original/out/` (working reference, not part of the port repo) |
| sha1 of decompiled jar | `26017b644f87d19c944e7f266bf1d674388611e9` |

## Component-level provenance

Each Java source in this port carries a `PROVENANCE` header referencing its
`per_SRC` path inside the decompiled original. Deviations from the original are
listed per file and summarized in PORT_NOTES_26_1_2.md.

| Port component | Original per_SRC | Rewrite type |
|---|---|---|
| `ColonyBuildModeMod` | `de/creativezone/colonybuildmode/ColonyBuildModeMod.java` | verbatim behavior |
| `ColonyBuildModeConfig` | `de/creativezone/colonybuildmode/ColonyBuildModeConfig.java` | restructured (sections, split of creative supply, default OFF) |
| `flight/PlayerFlightState` | `de/creativezone/colonybuildmode/flight/PlayerFlightState.java` | verbatim |
| `flight/ColonyFlightHandler` | `de/creativezone/colonybuildmode/flight/ColonyFlightHandler.java` | API renames only (`serverLevel()` → `level()`) |
| `permission/ColonyPermissionHelper` | `de/creativezone/colonybuildmode/permission/ColonyPermissionHelper.java` | rank constants via `IPermissions` constants |
| `network/CreativeBuilderSupplyPayload` | `de/creativezone/colonybuildmode/network/CreativeBuilderSupplyPayload.java` | `ResourceLocation` → `Identifier` |
| `network/ColonyBuildModeNetwork` | `de/creativezone/colonybuildmode/network/ColonyBuildModeNetwork.java` | API renames + config gate split; tiny control-flow flattening (equivalent while-loop) |
| `builder/BuilderMaterialTransferHandler` | `de/creativezone/colonybuildmode/builder/BuilderMaterialTransferHandler.java` | API rename only |
| `command/CreativeHutCommand` | `de/creativezone/colonybuildmode/command/CreativeHutCommand.java` | registry iteration replaced (no longer `Iterable`), rest verbatim |
| `mixin/WindowBuilderResModuleMixin` | `de/creativezone/colonybuildmode/mixin/WindowBuilderResModuleMixin.java` | reflection replaced by direct call (registerButton public in our port); `ClientPacketDistributor` |
| resources: `neoforge.mods.toml` | `META-INF/neoforge.mods.toml` | rewritten for 26.1.2 + real license value |
| `colonybuildmode.mixins.json` | `colonybuildmode.mixins.json` | verbatim |
| `lang/en_us.json`, `lang/de_de.json` | same paths | verbatim |
| `lang/ru_ru.json` | — | new translation (project requirement) |
| `assets/minecolonies/gui/layouthuts/layoutbuilderres.xml` | same path | rebased on the local MineColonies 26.1.2 layout (list height 163) with the original 1.4.0 add-on change (list → 148 + `resourceAddAll` button) applied |
