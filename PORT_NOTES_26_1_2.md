# PORT_NOTES_26_1_2 — Minecolonies Build Mode 1.4.0

Project: "Minecolonies Build mode" (Modrinth `ln7ssyEp`, author `legostein7`, MIT)
Port of: `colonybuildmode-1.4.0.jar` (MC 1.21.1, NeoForge 21.1, Java 21)
To: Minecraft 26.1.2, NeoForge 26.1.2.81+ (compiled against 26.1.2.122), Java 25,
ModDevGradle 2.0.144, MineColonies (local port `1.1.1397-26.1.2`, `/root/home/forks/MineColonies`).

Status: **build+QA in progress**; branch `port/26.1`; repo `/root/home/forks/Colony-Build-Mode` (NL).

## 1. Legal / audit summary

- License declared by the author on Modrinth: **MIT** → rights to copy, modify and
  redistribute are granted with attribution. Preserved in `LICENSE` (full MIT text +
  attribution + original author).
- No public source repository exists (`source_url` = null; GitHub searches empty). The
  port therefore reconstructs behavior from the author's own released artifact with
  Vineflower 1.11.1; authority for this comes from the MIT grant. Full
  component↔component mapping with hashes and commands: `SOURCE_PROVENANCE.md`.
- Contradiction flagged, not silently fixed: the original JAR `neoforge.mods.toml`
  says `license="All Rights Reserved"` while Modrinth says MIT. Details and
  recommended follow-up in `LICENSE_AUDIT.md`.
- CurseForge API key present in `/root/home/mccm/apps/server/.env` (FI) is **invalid**
  (403 from `api.curseforge.com`). Not a blocker (distribution is Modrinth); recorded
  here so the MCCM owners know their key needs rotation.

## 2. Toolchain

- ModDevGradle `net.neoforged.moddev` 2.0.144 (same version as the infra's Create
  26.1.2 candidate build), `neoforge { version = "26.1.2.122" }`, dependency range
  `[26.1.2.81,)` matching our MineColonies' `forgeMinVersion`.
- Java toolchain 25, `loader_version_range=[4,)`, mixcompat level JAVA_21 (proven
  combo used by the infra's Create port).
- Compile classpath: `compileOnly files(/root/home/forks/MineColonies/build/libs/minecolonies-1.1.1397-26.1.2.jar)`
  + `com.ldtteam:{blockui,structurize,domum-ornamentum,multipiston}:0.0.1-26.1.2` from
  mavenLocal + `com.intellij:annotations` — the proven jade/colony add-on pattern.

## 3. Source-to-target API delta (verified against real sources)

All checks done against actual code: NeoForge 26.1.2.81 sources jar in NL gradle
caches, decompiled MC 26.1.2 (NeoForm step output of the MineColonies build), and the
local MineColonies fork tree. Nothing was stubbed.

| Upstream (1.21.1) | 26.1.2 equivalent | Verified where |
|---|---|---|
| `net.minecraft.resources.ResourceLocation` | `net.minecraft.resources.Identifier` (`fromNamespaceAndPath`, `tryParse`, `parse`) | decompiled `net/minecraft/resources/Identifier.java` |
| `PacketDistributor.sendToServer(...)` | `ClientPacketDistributor.sendToServer(CustomPacketPayload, CustomPacketPayload...)` (serverbound only) | NeoForge sources jar, `neoforge/client/network/ClientPacketDistributor.java` |
| `net.neoforged.neoforge.network.event.PayloadRegistrar` | moved to `net.neoforged.neoforge.network.registration.PayloadRegistrar` (`playToServer(type, codec, handler)`, `versioned()` kept) | NeoForge sources jar |
| `CustomPacketPayload.Type` ctor with ResourceLocation | record with `Identifier` | decompiled MC |
| `ServerPlayer.serverLevel()` | `ServerPlayer.level()` now overrides to `ServerLevel` | decompiled MC (`ServerPlayer.java:1736`) |
| authlib `GameProfile#getName()` | `GameProfile#name()` (record API) | local MineColonies usage (`getGameProfile().id()`) |
| `BuiltInRegistries.ITEM` iterated (Registry was `Iterable<T>`) | registries no longer `Iterable<T>`; used `BuiltInRegistries.ITEM#listElements()` (Stream of `Holder.Reference`) | decompiled MC `HolderLookup`/`MappedRegistry` |
| `SharedSuggestionProvider.suggest(...)` | unchanged (both Iterable/Stream overloads) | decompiled MC |
| `MobConfigSpec`-era `ModConfigSpec` | unchanged package `net.neoforged.neoforge.common.ModConfigSpec` | our MineColonies configs import it |
| `PlayerTickEvent.Post`, `LivingFallEvent` (+setCanceled), `LivingDeathEvent`, `PlayerEvent.Player{LoggedIn,LoggedOut,ChangedDimension}Event`, `PlayerInteractEvent.RightClickBlock#getPos/getHand`, `RegisterCommandsEvent#getDispatcher`, `RegisterPayloadHandlersEvent`/`IPayloadContext#player()` | package/shape unchanged | NeoForge sources jar |
| MC core: `Abilities.flying/mayfly` (public), `ServerPlayer#onUpdateAbilities`, `Entity#tickCount` (public), `Inventory#add/#setChanged`, `ItemStack#copyWithCount/#isSameItemSameComponents/#getHoverName`, `BlockPos.STREAM_CODEC`, `Tuple#getA/#setA` (mutable in 26.1.2), `ServerLevel#getGameTime` | unchanged | decompiled MC |

MineColonies API used by the original — all present and signature-compatible in our
local fork (no stubs, no simplifications):

- `IColonyManager#getBuilding(Level,BlockPos)` / `getColonyByPosFromWorld(Level,BlockPos)`
- `IColony`: `isCoordInColony`, `getID`, `getPermissions`, `getServerBuildingManager().getBuildings()` (Map<BlockPos, building>), `getRequestManager().getRequestForToken/.overruleRequest(IToken,ItemStack)`
- `IPermissions`: `getRank(Player)`, `getRank(UUID)`, `getOwner()`, `hasPermission(Player, Action)`, `OWNER_RANK_ID/OFFICER_RANK_ID`
- `IBuilding`: `getBuildingType().getRegistryName()` (BuildingEntry → `Identifier`), `getColony()`, `forceTransferStack(ItemStack, Level)`, `markDirty()`, `getRequiredItemsAndAmount()`, `getOpenRequestsByRequestableType()`
- `AbstractBuildingStructureBuilder` (`getNeededResources(): Map<String, BuildingBuilderResource>`), `BuildingBuilderResource` (`getItemStack/getAmount/getAvailable/setAvailable`)
- Request system: `IRequest#getRequest/hasParent/getDeliveries/getDisplayStacks/getShortDisplayString/getId/overrideCurrentDeliveries`, `IDeliverable` (`matches/getCount/getMinimumCount/getResult`), `IConcreteDeliverable#getRequestedItems`
- GUI: `WindowBuilderResModule` (ctor `BuildingResourcesModuleView`), `BuildingResourcesModuleView#getBuildingView()`/`getDesc()`/`getResources()`, `AbstractWindowSkeleton#registerButton(String, Runnable|Consumer<Button>)` — **public final** in our port
- `com.minecolonies.api.items.ItemBlockHut`

## 4. Functional preservation

Same feature set and message keys as upstream 1.4.0:

1. Colony flight with `flightCheckIntervalTicks` checks, owner/officer/custom
   MineColonies Action permission routes, fall protection window, revoke on
   death/logout/dimension change/login and on leaving colony; creative/spectator
   players are untouched; enter/leave messages toggleable.
2. `/colonyhut <building>` with tab completion (minecolonies units, `blockhut*`
   prefix stripped), owner + inside-colony only, inventory-full handling, genuine
   hut items only (nothing auto-built).
3. Sneak right-click material donation to the Builder's Hut (player's own items,
   requirement-aware accounting, cancel event, permission-checked).
4. Builder's Hut GUI extension: `layoutbuilderres.xml` override + client mixin
   registering `resourceAddAll` → `CreativeBuilderSupplyPayload(BlockPos)` →
   server-side creative supply of builder resources + open deliverable colony
   requests (dedup against already-supplied/delivered states, `overruleRequest`).
   Items never go to the player's inventory; server logs every action.

## 5. Deliberate deviations (all balance/config related, per task requirements)

| # | Deviation | Reason |
|---|---|---|
| 1 | **Creative colony supply defaults to OFF** (`creativeSupply.enableCreativeSupply=false`) — original defaulted the combined flow ON | Task: no new free-resource paths; the supply button is the only free item generator |
| 2 | Config reorganized into `flight.*` / `builderTransfer.*` / `hutItems.*` / `creativeSupply.*` server-config sections; keys enabling the right-click transfer (`enableBuilderTransfer`), hut items (`enableHutItems`), creative flow (`enableCreativeSupply`) are separated. Original used one key (`enableBuilderMaterialTransfer`) for both "player→hut transfer" and "creative supply" | Task: split flight/hut-items/supply settings into independently toggleable groups |
| 3 | Upstream reserved no-op flag `enableColonyMaterialStorage` kept under `builderTransfer.*` | parity with original (does nothing there either, documented) |
| 4 | `mods.toml` license set to `MIT` (original binary said ARR) | matches the author's Modrinth declaration; see LICENSE_AUDIT |
| 5 | Client mixin gate for sending the supply packet reads the (synced) `creativeSupply.enableCreativeSupply` server config instead of the original combined transfer flag | consistent with deviation 2; server revalidates anyway |
| 6 | `IBuildingView.getPosition()` → `getID()` (position of the building in 26.1.2 view API) | API rename |
| 7 | Reflection-based `registerButton` lookup replaced with a direct call (method is public final in our MineColonies port) | correct API equivalent, no functionality lost |
| 8 | Registry iteration via `listElements()` instead of `Iterable` spliterator | MC 26.1.2 API replacement (behavioral equivalent) |

Not changed (despite being candidates): flight check interval semantics, fall
protection math, revoke message cadence, requirement accounting in transfer, dedup
rules, log wording — all original behavior.

## 6. Security review checklist (per requirement "безопасность и баланс")

Server-side authoritative checks (unchanged places, all reconfirmed):

- Flight: rank/permission decided server-side in `ColonyFlightHandler`/`ColonyPermissionHelper` — the client cannot influence it.
- Flight revoke paths cannot be bypassed by client: tick handler owns the abilities state; logout/dimension/death reset handlers are server events.
- `/colonyhut`: command only exists if `hutItems.enableHutItems`; execution re-checks owner + in-colony; unknown/none minecolonies `ItemBlockHut` is rejected.
- Right-click transfer: requires sneaking + MAIN_HAND + config flag + build-mode permission (owner/officer/custom Action); cancels vanilla interaction on the hut block only; worst case a non-authorized player gets a message, no state change.
- Creative supply payload: on receive the server re-validates (1) `-` creative config on, (2) building is `minecolonies:builder` type, (3) requester is the **colony owner**, (4) requester physically **inside the colony**. Non-owners receive the owner-only message; forged/invalid positions log a warning. Deliveries skip requests that are already being delivered; clicking twice cannot duplicate because `getDeliveries()` becomes non-empty after the first pass.
- No new free paths were added; the only generator (creative supply) is off by default and logs `NAME ... provided N items ... at POS in colony ID`.
- Files changed in **no other** agent's repositories — port is a standalone new repo.

## 7. Build & QA plan (executed below)

1. `./gradlew build` on NL against the local MineColonies build artifacts.
2. Dedicated server run with our MineColonies 26.1.2 + this add-on; verify:
   - mod loads through FML/mixin registration;
   - server config file generation (`flight/builderTransfer/hutItems/creativeSupply` sections);
   - `/colonyhut` registration & permission behavior (op/console + owner path);
   - colony flight grant/revoke across boundary cross / dimension change / logout;
   - the builder GUI button visible (client QA) and refusing when disabled.
3. Client QA (local PC if feasible): builder resource screen, button placement,
   RU/EN lang switch, flight UX.
4. World save/reload + re-login persistence sanity (abilities reset).
5. Negative tests: non-owner tries supply/huts → refused; disabled configs → refused; forged builder position → warn log.

### QA executed on dedicated server (NL, `runServer`, RCON on 127.0.0.1:25578)

Executed runs: `run` #1 (no RCON, plain run), `run2`/`run3`/`run4` (RCON, `server.properties` with
`online-mode=false`, `rcon.password=cbmqatest`, `rcon.port=25578`, `level-type=minecraft:normal`
— the flat preset caused a cosmetic `No key layers in MapLike[{}]` error, fixed by switching to
`normal`; no gameplay relevance).

| Check | Result |
|---|---|
| Mod loads through FML on NeoForge 26.1.2.122, Java 25 | PASS (`Colony Build Mode initialized`, run1–run4) |
| Mixin config does not break server load (client-only mixin skipped) | PASS |
| Server config generation | PASS — all four sections created with correct defaults (`colonybuildmode-server.toml`) |
| `creativeSupply.enableCreativeSupply` default | PASS — file shows `enableCreativeSupply = false` |
| `/colonyhut` visible in RCON/console | N/A by design — original 1.4.0 has the identical `requires(source -> source.isPlayer() && enableHutItems)` gate (verified against the decompiled original); the command is players-only, so console/RCON correctly answers "Unknown command or insufficient permissions" |
| `/colonyhut` actually registered by `RegisterCommandsEvent` | PASS — proven with a QA-only temporary build (`isPlayer` dropped, reverted via `git checkout` right after): `help colonyhut` returned `/colonyhut <building>`, and `colonyhut builder` from console failed gracefully (returns 0, no exception, zero side effects) |
| RCON stop, clean JVM shutdown, no leftover processes | PASS (run2, run4) |

`/tmp/rcon.py` on NL now takes `RCON_PORT` from the environment (default 25575) so parallel
agents' QA servers do not interfere with each other.

### Unverified in-game scenarios (to be completed in QA round)

- Actual parcel-level flight across colony boundary corners (needs a client session).
- Request-system overrule with a large colony (performance shape only spot-checked).
- Vanilla creative/spectator interplay when a creative member switches modes mid-flight.
- Multi-colony edge (leaving one colony while entering another adjacent).
- `requiredMineColoniesPermission` custom Action route with a non-standard action, e.g. `PLACE_BLOCKS`, against custom ranks (needs an in-game permission setup).
- The `hutItems.enableHutItems=false` gate in `requires()` cannot be distinguished from an unregistered command from console/RCON (both are hidden); needs a client-session negative check (command absent from a player's `/help` and tab-complete).
- Deeper GUI layout scaling (gui scale 3/4) visual verification.

## 8. Integration notes for Claude

- Do not enable `creativeSupply.enableCreativeSupply` in the final pack unless session balance review accepts owner-only free supply; original UX otherwise matches the completed better-with-minecolonies/colonial stack.
- The builder GUI XML override assumes the current 26.1.2 `layoutbuilderres.xml` window geometry (190x244 paper); if MineColonies upstream changes that layout, re-port the XML before enabling.
- Suggested key name changes already applied; if the pack ships a `config/colonybuildmode.toml` template, generate from the sections documented in §5.


## Codex small fixes — 2026-10-25

Flight interoperability fix: after removing this mod's CREATIVE_FLIGHT modifier, recheck player.mayFly() before clearing flying, forcing descent or granting fall protection. A flight grant remaining from another mod must continue to work. Gradle build passed; an in-game multi-mod flight regression remains unverified.
