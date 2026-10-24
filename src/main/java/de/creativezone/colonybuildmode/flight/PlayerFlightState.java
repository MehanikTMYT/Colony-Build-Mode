/*
 * Minecolonies Build Mode - 26.1.2 port.
 *
 * PROVENANCE (per_SRC = de/creativezone/colonybuildmode/flight/PlayerFlightState.java):
 *   Reconstructed 1:1 from the MIT-licensed original artifact
 *   colonybuildmode-1.4.0.jar (Modrinth ln7ssyEp, decompiled with Vineflower 1.11.1).
 *   License: MIT (Modrinth project declaration).
 *
 * 26.1.2 differences from the original: none.
 */
package de.creativezone.colonybuildmode.flight;

public final class PlayerFlightState {
    private boolean granted;
    private int colonyId = -1;
    private long fallProtectionUntil;

    public boolean granted() {
        return this.granted;
    }

    public void setGranted(boolean value) {
        this.granted = value;
    }

    public int colonyId() {
        return this.colonyId;
    }

    public void setColonyId(int value) {
        this.colonyId = value;
    }

    public long fallProtectionUntil() {
        return this.fallProtectionUntil;
    }

    public void protectUntil(long value) {
        this.fallProtectionUntil = value;
    }
}
