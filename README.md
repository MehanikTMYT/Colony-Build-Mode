# Colony Build Mode — MineColonies add-on (26.1.2 port)

Server-authoritative, survival-safe add-on for MineColonies:

- **Colony flight** — authorized pilots may fly inside their colony bounds while
  staying in Survival mode. Flight is revoked on leaving the colony, changing
  dimension, death, logout and login; a short fall-damage grace window protects
  landings. Colony permission checks run on the server every configured interval.
- **Builder's Hut material transfer** — sneaking right-click on a Builder's Hut
  moves the player's *own* required materials into the hut (creates nothing).
- **Hut items** — `/colonyhut <building>` gives genuine MineColonies hut blocks to
  colony owners inside their colony; normal placement/build-order behavior applies.
- **Creative colony supply (owner-only, disabled by default in this port)** — the
  Builder's Hut resource screen gains a *Supply colony* button that fills open
  colony requests and the builder's resource list for free. This is disabled by
  default; enable it only if the free convenience is accepted on your server.

Minecolonies Build Mode is the work of *creative zone* (legostein7) and is
MIT-licensed (see LICENSE). The original targets Minecraft 1.21.1; this
repository is the 26.1.2 port for our Modpack Infra, built against the local
MineColonies 26.1.2 port. See PORT_NOTES_26_1_2.md for the porting report and
SOURCE_PROVENANCE.md / LICENSE_AUDIT.md for provenance and licensing.
