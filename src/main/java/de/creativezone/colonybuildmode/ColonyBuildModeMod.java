/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/ColonyBuildModeMod.java):
 *   Reconstructed from the released, MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, sha1
 *   26017b644f87d19c944e7f266bf1d674388611e9) by decompiling it with
 *   Vineflower 1.11.1 and re-applying behavior on the 26.1.2 API set.
 *   License: MIT (declared on the Modrinth project page by the author).
 *
 * 26.1.2 differences from the original: none for this class; entrypoint
 * constructor form (IEventBus, ModContainer) is still supported by NeoForge.
 */
package de.creativezone.colonybuildmode;

import com.mojang.logging.LogUtils;
import de.creativezone.colonybuildmode.builder.BuilderMaterialTransferHandler;
import de.creativezone.colonybuildmode.command.CreativeHutCommand;
import de.creativezone.colonybuildmode.flight.ColonyFlightHandler;
import de.creativezone.colonybuildmode.network.ColonyBuildModeNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod("colonybuildmode")
public final class ColonyBuildModeMod {
    public static final String MOD_ID = "colonybuildmode";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ColonyBuildModeMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(Type.SERVER, ColonyBuildModeConfig.SPEC);
        modBus.addListener(ColonyBuildModeNetwork::register);
        NeoForge.EVENT_BUS.register(new ColonyFlightHandler());
        NeoForge.EVENT_BUS.register(new BuilderMaterialTransferHandler());
        NeoForge.EVENT_BUS.register(new CreativeHutCommand());
        LOGGER.info("Colony Build Mode initialized");
    }
}
