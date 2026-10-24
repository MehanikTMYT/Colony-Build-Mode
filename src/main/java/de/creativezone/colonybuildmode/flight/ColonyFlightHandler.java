/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/flight/ColonyFlightHandler.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - ServerPlayer#serverLevel() was folded away in Minecraft 26.1.2; the equivalent
 *     ServerPlayer#level() now returns ServerLevel directly.
 *   - net.neoforged.neoforge.event.tick.PlayerTickEvent.Post, LivingFallEvent,
 *     LivingDeathEvent, PlayerEvent.PlayerLoggedInEvent / PlayerLoggedOutEvent /
 *     PlayerChangedDimensionEvent kept their package/shape in NeoForge 26.1.2.81.
 *
 * Security/balance notes (unchanged behavior):
 *   - Grant/revoke is strictly server-side, driven by the authoritative colony boundary
 *     and colony permission checks every config interval.
 *   - Flight is revoked on logout, login, dimension change and death.
 *   - Revoke never touches creative/spectator abilities.
 */
package de.creativezone.colonybuildmode.flight;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.permission.ColonyPermissionHelper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

public final class ColonyFlightHandler {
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
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }

        if (entering && ColonyBuildModeConfig.SHOW_ENTER_MESSAGE.get()) {
            player.sendSystemMessage(Component.translatable("message.colonybuildmode.flight_enabled"));
        }
    }

    private static void revoke(ServerPlayer player, PlayerFlightState state, boolean protectFall) {
        if (state.granted()) {
            Abilities abilities = player.getAbilities();
            boolean wasFlying = abilities.flying;
            state.setGranted(false);
            state.setColonyId(-1);
            if (!player.isCreative() && !player.isSpectator()) {
                abilities.flying = false;
                abilities.mayfly = false;
                if (wasFlying) {
                    Vec3 velocity = player.getDeltaMovement();
                    player.setDeltaMovement(velocity.x, Math.min(velocity.y, -0.15), velocity.z);
                    player.fallDistance = 0.0;
                }

                player.onUpdateAbilities();
            }

            if (protectFall && wasFlying) {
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
        if (!player.isCreative() && !player.isSpectator()
                && (player.getAbilities().mayfly || player.getAbilities().flying)) {
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = false;
            player.onUpdateAbilities();
        }

        state.protectUntil(0L);
    }
}
