/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/permission/ColonyPermissionHelper.java):
 *   Reconstructed 1:1 from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original:
 *   - IPermissions#hasPermission(Player, Action), getRank(Player), getOwner() and the
 *     OWNER_RANK_ID = 0 / OFFICER_RANK_ID = 1 constants are API-compatible in the local
 *     MineColonies 26.1.2 port, so the logic is unchanged.
 */
package de.creativezone.colonybuildmode.permission;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.colony.permissions.IPermissions;
import com.minecolonies.api.colony.permissions.Rank;
import de.creativezone.colonybuildmode.ColonyBuildModeConfig;
import de.creativezone.colonybuildmode.ColonyBuildModeMod;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;

public final class ColonyPermissionHelper {
    private ColonyPermissionHelper() {
    }

    public static boolean mayUseBuildMode(ServerPlayer player, IColony colony) {
        IPermissions permissions = colony.getPermissions();
        Rank rank = permissions.getRank(player);
        if (rank == null) {
            return false;
        } else if (ColonyBuildModeConfig.ALLOW_OWNER.get() && rank.getId() == IPermissions.OWNER_RANK_ID) {
            return true;
        } else if (ColonyBuildModeConfig.ALLOW_OFFICERS.get() && rank.getId() == IPermissions.OFFICER_RANK_ID) {
            return true;
        } else {
            String configured = ColonyBuildModeConfig.REQUIRED_MINECOLONIES_PERMISSION.get().trim();
            if (configured.isEmpty()) {
                return false;
            } else {
                try {
                    return permissions.hasPermission(player, Action.valueOf(configured.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    ColonyBuildModeMod.LOGGER.error("Unknown MineColonies permission '{}' in server config", configured);
                    return false;
                }
            }
        }
    }
}
