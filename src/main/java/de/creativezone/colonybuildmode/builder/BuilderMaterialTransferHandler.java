/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/builder/BuilderMaterialTransferHandler.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - ServerPlayer#serverLevel() -> ServerPlayer#level() (returns ServerLevel since 26.1.2).
 *
 * Security/balance notes (unchanged behavior):
 *   - This convenience only moves the player's OWN items into the hut; no resource is
 *     generated. It is gated by builderTransfer.enableBuilderTransfer and by the colony
 *     build-mode permission set (owner/officers/custom MineColonies action).
 *   - PlayerInteractEvent.RightClickBlock is cancelled server-side for the build-mode
 *     interaction and checked for MAIN_HAND + sneaking, like in the original.
 */
package de.creativezone.colonybuildmode.builder;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.buildings.IBuilding;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.ColonyBuildModeMod;
import de.creativezone.colonybuildmode.permission.ColonyPermissionHelper;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

public final class BuilderMaterialTransferHandler {
    @SubscribeEvent
    public void onRightClickBlock(RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getHand() == InteractionHand.MAIN_HAND
                && player.isShiftKeyDown()
                && ColonyBuildModeConfig.ENABLE_BUILDER_TRANSFER.get()) {
            IBuilding building = IMinecoloniesAPI.getInstance().getColonyManager().getBuilding(player.level(), event.getPos());
            if (isBuilderHut(building)) {
                event.setCanceled(true);
                if (!ColonyPermissionHelper.mayUseBuildMode(player, building.getColony())) {
                    player.sendSystemMessage(Component.translatable("message.colonybuildmode.not_authorized"));
                } else {
                    try {
                        int transferred = transferNeededItems(player, building);
                        if (transferred == 0) {
                            player.sendSystemMessage(Component.translatable("message.colonybuildmode.no_materials"));
                        } else {
                            player.sendSystemMessage(
                                    Component.translatable("message.colonybuildmode.materials_transferred", transferred));
                        }
                    } catch (RuntimeException e) {
                        ColonyBuildModeMod.LOGGER.error("Could not transfer materials into Builder's Hut at {}",
                                event.getPos(), e);
                        player.sendSystemMessage(Component.translatable("message.colonybuildmode.transfer_failed"));
                    }
                }
            }
        }
    }

    private static boolean isBuilderHut(IBuilding building) {
        return building != null
                && building.getBuildingType() != null
                && "minecolonies".equals(building.getBuildingType().getRegistryName().getNamespace())
                && "builder".equals(building.getBuildingType().getRegistryName().getPath());
    }

    private static int transferNeededItems(ServerPlayer player, IBuilding building) {
        Map<Predicate<ItemStack>, Tuple<Integer, Boolean>> missing = building.getRequiredItemsAndAmount();
        if (missing.isEmpty()) {
            return 0;
        }

        int total = 0;

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack playerStack = player.getInventory().getItem(slot);
            if (!playerStack.isEmpty()) {
                int stillNeeded = 0;

                for (Entry<Predicate<ItemStack>, Tuple<Integer, Boolean>> requirement : missing.entrySet()) {
                    if (requirement.getKey().test(playerStack)) {
                        stillNeeded += Math.max(0, requirement.getValue().getA());
                    }
                }

                if (stillNeeded > 0) {
                    ItemStack matchStack = playerStack.copyWithCount(1);
                    ItemStack offered = playerStack.copyWithCount(Math.min(stillNeeded, playerStack.getCount()));
                    int offeredCount = offered.getCount();
                    ItemStack remainder = building.forceTransferStack(offered, player.level());
                    int inserted = offeredCount - remainder.getCount();
                    if (inserted > 0) {
                        playerStack.shrink(inserted);
                        total += inserted;
                        reduceMatchedRequirements(missing, matchStack, inserted);
                    }
                }
            }
        }

        if (total > 0) {
            player.getInventory().setChanged();
            building.markDirty();
        }

        return total;
    }

    private static void reduceMatchedRequirements(Map<Predicate<ItemStack>, Tuple<Integer, Boolean>> requirements,
            ItemStack stack, int inserted) {
        for (Entry<Predicate<ItemStack>, Tuple<Integer, Boolean>> entry : requirements.entrySet()) {
            if (inserted > 0 && entry.getKey().test(stack)) {
                Tuple<Integer, Boolean> value = entry.getValue();
                int consumed = Math.min(inserted, Math.max(0, value.getA()));
                value.setA(value.getA() - consumed);
                inserted -= consumed;
            }
        }
    }
}
