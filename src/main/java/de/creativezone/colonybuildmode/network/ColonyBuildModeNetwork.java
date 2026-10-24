/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/network/ColonyBuildModeNetwork.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - ResourceLocation -> Identifier (Minecraft 26.1.2 renaming), GameProfile#getName()
 *     -> GameProfile#name() (authlib 6 record API), ServerPlayer#serverLevel()
 *     -> ServerPlayer#level() (now returns ServerLevel).
 *   - PayloadRegistrar moved to net.neoforged.neoforge.network.registration (import only).
 *   - Config gate split: the creative supply flow is now controlled by
 *     creativeSupply.enableCreativeSupply (default OFF in this port) instead of the
 *     combined builderTransfer key.
 *
 * Security model (server-authoritative, like the original):
 *   - Only executed when the server config enables creative supply.
 *   - The building must be the MineColonies "minecolonies:builder" hut.
 *   - The requesting player must be the colony owner AND be physically inside the colony.
 *   - Items generated go to buildings/colonists, never into the player's own inventory.
 *   - Requests that already have an active delivery are skipped; one click cannot
 *     duplicate the same request.
 */
package de.creativezone.colonybuildmode.network;

import com.google.common.collect.ImmutableList;
import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.requestable.IConcreteDeliverable;
import com.minecolonies.api.colony.requestsystem.requestable.IDeliverable;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.core.colony.buildings.AbstractBuildingStructureBuilder;
import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.ColonyBuildModeMod;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ColonyBuildModeNetwork {
    private ColonyBuildModeNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(
                        CreativeBuilderSupplyPayload.TYPE,
                        CreativeBuilderSupplyPayload.STREAM_CODEC,
                        ColonyBuildModeNetwork::handleCreativeBuilderSupply);
    }

    private static void handleCreativeBuilderSupply(CreativeBuilderSupplyPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!ColonyBuildModeConfig.ENABLE_CREATIVE_SUPPLY.get()) {
            player.sendSystemMessage(Component.translatable("message.colonybuildmode.owner_only"));
            return;
        }

        IBuilding rawBuilding = IMinecoloniesAPI.getInstance().getColonyManager().getBuilding(player.level(), payload.buildingPos());
        if (!(rawBuilding instanceof AbstractBuildingStructureBuilder builder)
                || rawBuilding.getBuildingType() == null
                || !"minecolonies".equals(rawBuilding.getBuildingType().getRegistryName().getNamespace())
                || !"builder".equals(rawBuilding.getBuildingType().getRegistryName().getPath())) {
            ColonyBuildModeMod.LOGGER
                    .warn("{} sent an invalid creative Builder's Hut supply request at {}",
                            player.getGameProfile().name(), payload.buildingPos());
            return;
        }

        // Server-side, authoritatively re-verified: owner of the colony and physically inside it.
        if (Objects.equals(rawBuilding.getColony().getPermissions().getOwner(), player.getUUID())
                && rawBuilding.getColony().isCoordInColony(player.level(), player.blockPosition())) {
            int supplied = 0;

            for (BuildingBuilderResource resource : builder.getNeededResources().values()) {
                int remaining = Math.max(0, resource.getAmount() - resource.getAvailable());

                while (remaining > 0) {
                    int batchSize = Math.min(remaining, resource.getItemStack().getMaxStackSize());
                    ItemStack offered = resource.getItemStack().copyWithCount(batchSize);
                    ItemStack remainder = builder.forceTransferStack(offered, player.level());
                    int inserted = batchSize - remainder.getCount();
                    if (inserted <= 0) {
                        break;
                    }

                    supplied += inserted;
                    remaining -= inserted;
                    resource.setAvailable(Math.min(resource.getAmount(), resource.getAvailable() + inserted));
                }
            }

            supplied += supplyOpenColonyRequests(rawBuilding.getColony(), player);
            if (supplied > 0) {
                builder.markDirty();
                ColonyBuildModeMod.LOGGER
                        .info("{} creatively supplied {} required items to Builder's Hut {} in colony {}",
                                player.getGameProfile().name(), supplied, payload.buildingPos(), rawBuilding.getColony().getID());
                player.sendSystemMessage(
                        Component.translatable("message.colonybuildmode.creative_materials_supplied", supplied));
            } else {
                player.sendSystemMessage(Component.translatable("message.colonybuildmode.nothing_to_supply"));
            }
        } else {
            player.sendSystemMessage(Component.translatable("message.colonybuildmode.owner_only"));
        }
    }

    private static int supplyOpenColonyRequests(IColony colony, ServerPlayer player) {
        int total = 0;

        for (IBuilding building : colony.getServerBuildingManager().getBuildings().values()) {
            total += supplyOpenRequests(building, player);
        }

        return total;
    }

    private static int supplyOpenRequests(IBuilding building, ServerPlayer player) {
        Set<IToken<?>> tokens = new HashSet<>();
        building.getOpenRequestsByRequestableType().values().forEach(tokens::addAll);
        int total = 0;

        for (IToken<?> token : tokens) {
            IRequest<?> request;
            try {
                request = building.getColony().getRequestManager().getRequestForToken(token);
            } catch (IllegalArgumentException e) {
                ColonyBuildModeMod.LOGGER.debug("Open MineColonies request {} disappeared during creative supply", token);
                continue;
            }

            if (request == null
                    || request.hasParent()
                    || !(request.getRequest() instanceof IDeliverable deliverable)
                    || !request.getDeliveries().isEmpty()) {
                continue;
            }

            ItemStack representative = findMatchingStack(request, deliverable);
            if (representative.isEmpty()) {
                ColonyBuildModeMod.LOGGER.warn("No concrete item matches colony request {} ({})",
                        request.getId(), request.getShortDisplayString().getString());
            } else if (!isAlreadySuppliedBuilderResource(building, representative)) {
                int remaining = Math.max(deliverable.getMinimumCount(), deliverable.getCount());
                int insertedTotal = 0;

                while (remaining > 0) {
                    int batchSize = Math.min(remaining, representative.getMaxStackSize());
                    ItemStack offered = representative.copyWithCount(batchSize);
                    ItemStack remainder = building.forceTransferStack(offered, player.level());
                    int inserted = batchSize - remainder.getCount();
                    if (inserted <= 0) {
                        break;
                    }

                    insertedTotal += inserted;
                    remaining -= inserted;
                }

                if (insertedTotal > 0) {
                    try {
                        request.overrideCurrentDeliveries(ImmutableList.of(representative.copyWithCount(1)));
                        building.getColony().getRequestManager().overruleRequest(request.getId(), representative.copyWithCount(1));
                        building.markDirty();
                        total += insertedTotal;
                    } catch (RuntimeException e) {
                        ColonyBuildModeMod.LOGGER.error("Failed to overrule MineColonies request {} after supplying items",
                                request.getId(), e);
                    }
                }
            }
        }

        return total;
    }

    private static boolean isAlreadySuppliedBuilderResource(IBuilding building, ItemStack representative) {
        if (building instanceof AbstractBuildingStructureBuilder structureBuilder) {
            for (BuildingBuilderResource resource : structureBuilder.getNeededResources().values()) {
                if (resource.getAvailable() >= resource.getAmount()
                        && ItemStack.isSameItemSameComponents(resource.getItemStack(), representative)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static ItemStack findMatchingStack(IRequest<?> request, IDeliverable deliverable) {
        if (deliverable instanceof IConcreteDeliverable concrete) {
            ItemStack match = firstMatch(concrete.getRequestedItems(), deliverable);
            if (!match.isEmpty()) {
                return match;
            }
        }

        ItemStack displayMatch = firstMatch(request.getDisplayStacks(), deliverable);
        if (!displayMatch.isEmpty()) {
            return displayMatch;
        }

        ItemStack result = deliverable.getResult();
        if (!result.isEmpty() && deliverable.matches(result)) {
            return result.copyWithCount(1);
        }

        for (Holder.Reference<Item> itemHolder : BuiltInRegistries.ITEM.listElements().toList()) {
            ItemStack candidate = new ItemStack(itemHolder.value());
            if (!candidate.isEmpty() && deliverable.matches(candidate)) {
                return candidate.copyWithCount(1);
            }
        }

        return ItemStack.EMPTY;
    }

    private static ItemStack firstMatch(List<ItemStack> candidates, IDeliverable deliverable) {
        for (ItemStack candidate : candidates) {
            if (!candidate.isEmpty() && deliverable.matches(candidate)) {
                return candidate.copyWithCount(1);
            }
        }

        return ItemStack.EMPTY;
    }
}
