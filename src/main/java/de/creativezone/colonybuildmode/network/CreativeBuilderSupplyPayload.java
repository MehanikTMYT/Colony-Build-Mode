/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/network/CreativeBuilderSupplyPayload.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - Minecraft 26.1.2 renamed net.minecraft.resources.ResourceLocation to
 *     net.minecraft.resources.Identifier (Identifier#fromNamespaceAndPath).
 *   - CustomPacketPayload.Type is instantiated with the Identifier directly (record shape unchanged).
 */
package de.creativezone.colonybuildmode.network;

import de.creativezone.colonybuildmode.ColonyBuildModeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CreativeBuilderSupplyPayload(BlockPos buildingPos) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CreativeBuilderSupplyPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    Identifier.fromNamespaceAndPath(ColonyBuildModeMod.MOD_ID, "creative_builder_supply"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CreativeBuilderSupplyPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, CreativeBuilderSupplyPayload::buildingPos, CreativeBuilderSupplyPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
