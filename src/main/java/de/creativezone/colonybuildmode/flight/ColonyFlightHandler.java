/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/flight/ColonyFlightHandler.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - ServerPlayer#serverLevel() was folded away; ServerPlayer#level() now returns
 *     ServerLevel directly.
 *   - NeoForge 26.1 deprecates direct writes to Abilities#mayfly and prescribes the
 *     Creative-flight grant to be done through the NeoForgeMod#CREATIVE_FLIGHT
 *     BooleanAttribute, reading availability through IPlayerExtension#mayFly().
 *     This port follows that guidance:
 *       * GRANT: transient AttributeModifier (ADD_VALUE +1) on NeoForgeMod.CREATIVE_FLIGHT.
 *       * REVOKE: the same transient modifier is removed; because it is transient it
 *         disappears on logout/dimension change by itself, matching the original's
 *         reset-on-death/logout/dimension-change behavior.
 *       * The abilities.flying flag is still reset on revoke (as the original did) so a
 *         mid-air player immediately drops with a velocity clamp and fall protection.
 *     Behavior parity notes: the double-jump start gate (LocalPlayer), the server's
 *     ability auto-correction (ServerPlayer tick patch) and Player#causeFallDamage all
 *     consult mayFly() in 26.1.2, so the attribute-only grant reproduces the original's
 *     abilities.mayfly=true result without touching deprecated fields.
 *
 * Security/balance notes (unchanged behavior):
 *   - Grant/revoke is strictly server-side, driven by the authoritative colony boundary
 *     and colony permission checks every config interval.
 *   - Flight is revoked on leaving the colony, and additionally reset on login, logout,
 *     dimension change and death.
 *   - Creative/spectator players are never touched.
 *   - The fall-protection grace window after leaving the colony is unchanged.
 */
package de.creativezone.colonybuildmode.flight;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.ColonyBuildModeMod;
import de.creativezone.colonybuildmode.permission.ColonyPermissionHelper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

public final class ColonyFlightHandler {
    private static final Identifier COLONY_FLIGHT_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ColonyBuildModeMod.MOD_ID, "colony_flight");

    private final Map<UUID, PlayerFlightState> states = new HashMap<>();

    @SubscribeEvent
    public void onPlayerTick(Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            final int interval = ColonyBuildModeConfig.FLIGHT_CHECK_INTERVAL_TICKS.get();
            if (player.tickCount % interval == 0) {
                PlayerFlightState state = this.states.computeIfAbsent(player.getUUID(), id -> new PlayerFlightState());
                if (ColonyBuildModeConfig.ENABLE_COLONY_FLIGHT.get() && !player.isSpectator()) {
                    IColony colony = IMinecoloniesAPI.getInstance().getColonyManager()
                            .getColonyByPosFromWorld(player.level(), player.blockPosition());
                    boolean allowed = colony != null
                            && colony.isCoordInColony(player.level(), player.blockPosition())
                            && ColonyPermissionHelper.mayUseBuildMode(player, colony);
                    if (allowed) {
                        grant(player, state, colony.getID());
                    } else if (ColonyBuildModeConfig.DISABLE_FLIGHT_ON_LEAVING.get()) {
                        revoke(player, state, true);
                    }
                } else {
                    revoke(player, state, false);
                }
            }
        }
    }

    private static void grant(ServerPlayer player, PlayerFlightState state, int colonyId) {
        boolean entering = !state.granted() || state.colonyId() != colonyId;
        state.setGranted(true);
        state.setColonyId(colonyId);

        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null) {
            flight.addOrUpdateTransientModifier(
                    new AttributeModifier(COLONY_FLIGHT_MODIFIER_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
        // Note: unlike the original there is no immediate abilities packet here: in 26.1.2
        // the CREATIVE_FLIGHT attribute is syncable, the client double-jump gate uses
        // IPlayerExtension#mayFly() and the abilities packet follows the actual flight
        // state, exactly like vanilla creative flight behaves.

        if (entering && ColonyBuildModeConfig.SHOW_ENTER_MESSAGE.get()) {
            player.sendSystemMessage(Component.translatable("message.colonybuildmode.flight_enabled"));
        }
    }

    private static void revoke(ServerPlayer player, PlayerFlightState state, boolean protectFall) {
        if (state.granted()) {
            var abilities = player.getAbilities();
            boolean wasFlying = abilities.flying;
            state.setGranted(false);
            state.setColonyId(-1);

            AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (flight != null) {
                flight.removeModifier(COLONY_FLIGHT_MODIFIER_ID);
            }

            // Removing our grant must not revoke another mod's flight permission.
            if (!player.isCreative() && !player.isSpectator() && !player.mayFly()) {
                abilities.flying = false;
                if (wasFlying) {
                    Vec3 velocity = player.getDeltaMovement();
                    player.setDeltaMovement(velocity.x, Math.min(velocity.y, -0.15), velocity.z);
                    player.fallDistance = 0.0;
                }

                player.onUpdateAbilities();
            }

            if (protectFall && wasFlying && !player.mayFly()) {
                state.protectUntil(player.level().getGameTime()
                        + ColonyBuildModeConfig.FALL_DAMAGE_PROTECTION_SECONDS.get() * 20L);
            }

            if (ColonyBuildModeConfig.SHOW_LEAVE_MESSAGE.get()) {
                player.sendSystemMessage(Component.translatable("message.colonybuildmode.flight_disabled"));
            }
        }
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerFlightState state = this.states.get(player.getUUID());
            if (state != null && player.level().getGameTime() <= state.fallProtectionUntil()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.reset(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.reset(player);
            this.states.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.reset(player);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.reset(player);
        }
    }

    private void reset(ServerPlayer player) {
        PlayerFlightState state = this.states.computeIfAbsent(player.getUUID(), id -> new PlayerFlightState());
        revoke(player, state, false);
        // Belt-and-braces: if the player still reports flying without any flight permission
        // (our modifier was already cleared), stop the flight state like the original did.
        if (!player.isCreative() && !player.isSpectator()
                && player.getAbilities().flying && !player.mayFly()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }

        state.protectUntil(0L);
    }
}
