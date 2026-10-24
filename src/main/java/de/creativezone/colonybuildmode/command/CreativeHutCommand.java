/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/command/CreativeHutCommand.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - ResourceLocation -> Identifier; GameProfile#getName() -> GameProfile#name().
 *   - MC 26.1.2 registries are no longer Iterable<T>: the original
 *     BuiltInRegistries.ITEM spliterator loop was replaced with the equivalent
 *     BuiltInRegistries.ITEM#listElements() holder stream.
 *
 * Security/balance notes (unchanged behavior):
 *   - /colonyhut is enabled by hutItems.enableHutItems.
 *   - Requires the executing player to be the colony owner AND to stand inside the
 *     colony bounds; everything else is rejected with the owner-only message.
 *   - The item handed out is a genuine MineColonies hut block; placement still runs
 *     the normal MineColonies preview/place/build-order chain (nothing is auto-built).
 */
package de.creativezone.colonybuildmode.command;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.items.ItemBlockHut;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class CreativeHutCommand {
    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher()
                .register((LiteralArgumentBuilder) ((LiteralArgumentBuilder) Commands.literal("colonyhut")
                        .requires(source -> source.isPlayer() && ColonyBuildModeConfig.ENABLE_CREATIVE_HUT_ITEMS.get()))
                        .then(Commands.argument("building", StringArgumentType.word())
                                .suggests(this::suggestHuts)
                                .executes(this::giveHutItem)));
    }

    private int giveHutItem(CommandContext<CommandSourceStack> context) {
        ServerPlayer player;
        try {
            player = context.getSource().getPlayerOrException();
        } catch (Exception e) {
            return 0;
        }

        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager()
                .getColonyByPosFromWorld(player.level(), player.blockPosition());
        if (colony != null
                && colony.isCoordInColony(player.level(), player.blockPosition())
                && Objects.equals(colony.getPermissions().getOwner(), player.getUUID())) {
            String input = StringArgumentType.getString(context, "building").toLowerCase(Locale.ROOT);
            Item item = resolveHutItem(input);
            if (!(item instanceof ItemBlockHut)) {
                player.sendSystemMessage(Component.translatable("message.colonybuildmode.unknown_hut", input));
                return 0;
            }

            ItemStack hutStack = new ItemStack(item);
            if (!player.getInventory().add(hutStack)) {
                player.sendSystemMessage(Component.translatable("message.colonybuildmode.inventory_full"));
                return 0;
            }

            player.getInventory().setChanged();
            player.sendSystemMessage(
                    Component.translatable("message.colonybuildmode.hut_received", hutStack.getHoverName()));
            return 1;
        }

        player.sendSystemMessage(Component.translatable("message.colonybuildmode.owner_only_hut"));
        return 0;
    }

    private CompletableFuture<Suggestions> suggestHuts(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(
                BuiltInRegistries.ITEM.listElements()
                        .map(Holder.Reference::value)
                        .filter(ItemBlockHut.class::isInstance)
                        .map(BuiltInRegistries.ITEM::getKey)
                        .filter(id -> id != null && "minecolonies".equals(id.getNamespace()))
                        .map(Identifier::getPath)
                        .map(path -> path.startsWith("blockhut") ? path.substring("blockhut".length()) : path),
                builder);
    }

    private static Item resolveHutItem(String input) {
        Identifier direct = Identifier.tryParse(input.contains(":") ? input : "minecolonies:" + input);
        if (direct != null) {
            Item directItem = BuiltInRegistries.ITEM.getValue(direct);
            if (directItem instanceof ItemBlockHut) {
                return directItem;
            }
        }

        Identifier prefixed = Identifier.tryParse("minecolonies:blockhut" + input);
        return prefixed == null ? null : BuiltInRegistries.ITEM.getValue(prefixed);
    }
}
