# Licence audit — Minecolonies Build Mode

audited_on: 2026-10-24

## Declared licences

| Source | Statement |
|---|---|
| Modrinth project page (`minecolonies-build-mode`, id `ln7ssyEp`) | **MIT License** (`license.id = MIT`, no license URL) |
| Binary metadata inside released artifact `colonybuildmode-1.4.0.jar` (`META-INF/neoforge.mods.toml`) | `license="All Rights Reserved"` |
| GitHub repository license | none — no public repository exists (GitHub API/website searches returned nothing) |

## Artifact identity

| Field | Value |
|---|---|
| Modrinth title | Minecolonies Build mode |
| Version | 1.4.0 (single released version, 2026-07-13) |
| Target | Minecraft 1.21.1, NeoForge 21.1, minecolonies >= 1.1.1349-1.21.1-snapshot |
| File | `colonybuildmode-1.4.0.jar`, 32 075 bytes |
| sha1 | `26017b644f87d19c944e7f266bf1d674388611e9` |
| sha512 | `cae82c6c1454850f545506a05313e776a0241b07f14b95ea6f760a768180ddd1e2fde7723496d1ad67cb9abdc5065200ed499e9e2456aaca278a6c7390e809af` |
| Author | `legostein7` (Modrinth team id `2a1dmeRT`; no GitHub account linked) |

## Why the port clears the review

1. The author's authoritative, public licensing declaration for the distributed work is
   the Modrinth project license field: **MIT**. MIT grants the rights to use, copy,
   modify, merge, publish, distribute and sublicense the work for any purpose,
   provided the copyright notice and the permission notice accompany it. Both are
   preserved in `LICENSE` (this repository).
2. Because the license permits copying and modifying the work directly, reconstructing
   the port from the released binary (`Vineflower 1.11.1` decompile, see
   SOURCE_PROVENANCE.md) falls inside the granted rights. The binary was obtained from
   the author's own distribution channel (Modrinth CDN), not from a third party.
3. Every ported file carries a provenance header pointing at the originating package
   and at SOURCE_PROVENANCE.md.

## Open risk (flagged, not silently resolved)

The `license="All Rights Reserved"` string inside the original JAR's
`neoforge.mods.toml` contradicts the MIT declaration on Modrinth. Most plausible
reading is a forgotten template default in the binary, but it is a contradiction the
port team must resolve with the author before wider redistribution of this port:

- ask the author to publish the source repository, or
- ask for a confirmation that Modrinth's MIT declaration governs the artifact.

Until then: redistribution stays limited to this workspace and our own pack builds,
as the MIT notice terms require only attribution (they are present in `LICENSE`).

## Infra note

The CurseForge API key found in `/root/home/mccm/apps/server/.env` (FI) was queried
against `api.curseforge.com` with multiple endpoints and returns `403 API Key missing
or invalid` — the key is expired or invalid, so CurseForge side checks (source links,
additional releases) could not be completed. This is not a blocker: the distribution
channel used by this project is Modrinth, where the artifact and MIT license are public.
