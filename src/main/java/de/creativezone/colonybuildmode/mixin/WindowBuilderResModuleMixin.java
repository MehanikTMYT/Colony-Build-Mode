/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/mixin/WindowBuilderResModuleMixin.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - In the original the "resourceAddAll" registration had to be looked up reflectively
 *     because the upstream method tree did not expose it publicly. In our local
 *     MineColonies 26.1.2 port AbstractWindowSkeleton#registerButton(String, Runnable)
 *     is public final, so the mixin calls it directly.
 *   - The ClientPacketDistributor#sendToServer API of NeoForge 26.1.2 replaces the old
 *     PacketDistributor#sendToServer for serverbound payloads.
 *
 * Function (client only, like the original):
 *   - Injects at the tail of the MineColonies WindowBuilderResModule constructor and
 *     registers the "resourceAddAll" button matching the layout XML override shipped
 *     in assets/minecolonies/gui/layouthuts/layoutbuilderres.xml.
 *   - On click it sends CreativeBuilderSupplyPayload (the building position) to the
 *     server; every authorization happens server-side again (owner + in-colony + config).
 */
package de.creativezone.colonybuildmode.mixin;

import com.minecolonies.core.client.gui.modules.building.WindowBuilderResModule;
import com.minecolonies.core.colony.buildings.moduleviews.BuildingResourcesModuleView;
import com.ldtteam.blockui.controls.Button;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.network.CreativeBuilderSupplyPayload;
import java.util.function.Consumer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WindowBuilderResModule.class, remap = false)
public abstract class WindowBuilderResModuleMixin {
    @Unique
    private BuildingResourcesModuleView colonybuildmode$resourcesView;

    /**
     * mirror of com.minecolonies.core.client.gui.AbstractWindowSkeleton#registerButton,
     * which is public final in our MineColonies 26.1.2 port.
     */
    @Shadow
    public abstract void registerButton(String id, Consumer<Button> action);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void colonybuildmode$registerTransferAll(BuildingResourcesModuleView moduleView, CallbackInfo ci) {
        this.colonybuildmode$resourcesView = moduleView;
        registerButton("resourceAddAll", button -> colonybuildmode$transferAll());
    }

    @Unique
    private void colonybuildmode$transferAll() {
        if (this.colonybuildmode$resourcesView != null && ColonyBuildModeConfig.ENABLE_CREATIVE_SUPPLY.get()) {
            // note: the config read here (server config synced to the client) only decides
            // whether the packet may be SENT; the server re-validates owner/colony/config
            // on arrival.
            ClientPacketDistributor.sendToServer(new CreativeBuilderSupplyPayload(
                    this.colonybuildmode$resourcesView.getBuildingView().getID()));
        }
    }
}
