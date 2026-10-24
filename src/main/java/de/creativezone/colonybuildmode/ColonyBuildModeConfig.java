/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/ColonyBuildModeConfig.java):
 *   Reconstructed from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, sha1 26017b644f87d19c944e7f266bf1d674388611e9,
 *   decompiled with Vineflower 1.11.1). License: MIT (Modrinth project declaration).
 *
 * PORT DEVIATIONS from the original (all documented in PORT_NOTES_26_1_2.md):
 *   - The original flat config keys were reorganized into server-config sections:
 *       flight.*            (previously flat keys of the original, identical names)
 *       builderTransfer.*   (original: enableBuilderMaterialTransfer — items moved FROM the
 *                            player's own inventory INTO the hut; creates nothing)
 *       hutItems.*          (original: enableCreativeHutItems)
 *       creativeSupply.*    (original: the "Supply Colony" flow shared
 *                            enableBuilderMaterialTransfer with the transfer above;
 *                            now split off because it performs free item creation)
 *   - creativeSupply.enableCreativeSupply defaults to FALSE (original default: enabled).
 *     This is the only behavioral/balance deviation; every stage is still disabled
 *     separately like in the original.
 *   - creativeSupply.enableColonyMaterialStorage is kept for upstream parity. Like in the
 *     original it is reserved, generates no items and has no effect.
 */
package de.creativezone.colonybuildmode;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ColonyBuildModeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // --- colony flight (original keys, identical names/defaults) ---
    public static final ModConfigSpec.BooleanValue ENABLE_COLONY_FLIGHT;
    public static final ModConfigSpec.IntValue FLIGHT_CHECK_INTERVAL_TICKS;
    public static final ModConfigSpec.BooleanValue ALLOW_OWNER;
    public static final ModConfigSpec.BooleanValue ALLOW_OFFICERS;
    public static final ModConfigSpec.ConfigValue<String> REQUIRED_MINECOLONIES_PERMISSION;
    public static final ModConfigSpec.BooleanValue DISABLE_FLIGHT_ON_LEAVING;
    public static final ModConfigSpec.IntValue FALL_DAMAGE_PROTECTION_SECONDS;
    public static final ModConfigSpec.BooleanValue SHOW_ENTER_MESSAGE;
    public static final ModConfigSpec.BooleanValue SHOW_LEAVE_MESSAGE;

    // --- builder hut material transfer (player's own inventory -> hut) ---
    public static final ModConfigSpec.BooleanValue ENABLE_BUILDER_TRANSFER;
    public static final ModConfigSpec.BooleanValue ENABLE_COLONY_MATERIAL_STORAGE;

    // --- hut item access (/colonyhut) ---
    public static final ModConfigSpec.BooleanValue ENABLE_CREATIVE_HUT_ITEMS;

    // --- free (creative) colony supply via Builder's Hut resource screen ---
    public static final ModConfigSpec.BooleanValue ENABLE_CREATIVE_SUPPLY;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.push("flight").comment("Survival-safe flight inside your own colony");
        ENABLE_COLONY_FLIGHT = BUILDER.define("enableColonyFlight", true);
        FLIGHT_CHECK_INTERVAL_TICKS = BUILDER.comment("Ticks between authoritative colony/permission checks.")
                .defineInRange("flightCheckIntervalTicks", 10, 1, 200);
        ALLOW_OWNER = BUILDER.define("allowOwner", true);
        ALLOW_OFFICERS = BUILDER.define("allowOfficers", true);
        REQUIRED_MINECOLONIES_PERMISSION = BUILDER.comment(
                        "Optional MineColonies Action enum name, for example PLACE_BLOCKS. Empty disables this extra route.")
                .define("requiredMineColoniesPermission", "");
        DISABLE_FLIGHT_ON_LEAVING = BUILDER.define("disableFlightOnLeavingColony", true);
        FALL_DAMAGE_PROTECTION_SECONDS = BUILDER.defineInRange("fallDamageProtectionSeconds", 5, 0, 60);
        SHOW_ENTER_MESSAGE = BUILDER.define("showEnterMessage", true);
        SHOW_LEAVE_MESSAGE = BUILDER.define("showLeaveMessage", true);
        BUILDER.pop();

        BUILDER.push("builderTransfer").comment(
                "Sneak right-click on a Builder's Hut moves the player's OWN required materials into it.");
        ENABLE_BUILDER_TRANSFER = BUILDER.define("enableBuilderTransfer", true);
        ENABLE_COLONY_MATERIAL_STORAGE = BUILDER.comment(
                        "Reserved for the optional, pre-stocked colony material storage feature. No items are generated.")
                .define("enableColonyMaterialStorage", false);
        BUILDER.pop();

        BUILDER.push("hutItems").comment("Allows colony owners to obtain MineColonies hut items with /colonyhut.");
        ENABLE_CREATIVE_HUT_ITEMS = BUILDER.define("enableHutItems", true);
        BUILDER.pop();

        BUILDER.push("creativeSupply").comment(
                "Free colony supply from the Builder's Hut resource screen. Disabled by default in this port.");
        ENABLE_CREATIVE_SUPPLY = BUILDER.comment(
                        "Allow the colony owner to fill open colony requests and builder resources for free. "
                                + "Off by default; enable only if this kind of convenience is accepted on your server.")
                .define("enableCreativeSupply", false);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private ColonyBuildModeConfig() {
    }
}
