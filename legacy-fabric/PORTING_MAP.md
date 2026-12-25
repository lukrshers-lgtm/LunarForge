# Legacy Fabric port map

This document tracks migration from the Forge 1.8.9 source in `forge-mod/` to the independent Legacy Fabric source set in `legacy-fabric/`.

## Reused Java source already copied

These classes have no Forge or Minecraft runtime imports and are copied as source, preserving their package and behavior:

- `util/Anim.java` — animation timing/interpolation state.
- `util/ClickerTiming.java` — timing model used by the click-related module.
- `feature/HudAnchor.java` — HUD anchor positions and coordinate calculations.
- `cosmetics/Display.java` — cosmetic preview transform metadata.
- `feature/ClientFeature.java` — common feature identity/text interface.

The Forge originals remain untouched. Resource assets are already copied into the Fabric resources tree.

## Source areas and migration boundaries

| Forge source area | Migration approach |
| --- | --- |
| `feature/` | Reuse pure feature contracts and HUD layout models; connect them to Fabric lifecycle/render callbacks. |
| `module/setting/` | Preserve setting types and serialization semantics; detach persistence/UI metadata from Forge-bound module manager and GUI catalog dependencies. |
| `module/modules/` | Port module logic in groups. Replace Forge/Minecraft hooks at the boundary; do not blindly copy classes that import Forge. |
| `module/hud/` | Reuse calculations and state where independent; migrate drawing and render access to Fabric-compatible code. |
| `gui/` and `gui/ui/` | Preserve UI model/catalog/layout behavior; replace the Forge screen host and rendering backend. |
| `cosmetics/` | Preserve catalog, loadout and model data; adapt Minecraft resource access, player render layers and renderer integration. |
| `waypoint/` | Preserve waypoint data and JSON format; replace GuiScreen and RenderWorldLastEvent integration. |
| `net/` | Keep protocol/data handling where independent; migrate connection lifecycle and packet registration. |
| `core/` | Do not port LaunchWrapper/ASM transformers directly. Reimplement each required hook with verified Legacy Fabric-compatible mixins. |
| `ClientEvents.java`, `LunarForgeMod.java` | Replace Forge lifecycle/event registration with Fabric client initialization and supported callbacks. |

## Current implementation status

- [x] Independent Legacy Fabric 1.8.9 Gradle project and entrypoint.
- [x] Original Forge project left in `forge-mod/`.
- [x] Resource assets copied from Forge source.
- [x] CI workflow configured to build the Fabric subproject and publish its JAR artifact.
- [x] First five platform-independent Java classes copied without changing their logic.
- [ ] Port setting storage and module metadata as a platform-neutral layer.
- [ ] Port module registration and individual gameplay modules.
- [ ] Port HUD rendering and GUI screen host.
- [ ] Port cosmetics rendering and player layers.
- [ ] Port waypoint screen/world rendering.
- [ ] Replace required coremod hooks with Fabric mixins.
- [ ] Build and test the complete client in Legacy Fabric 1.8.9.

A copied class is not considered integrated merely because it exists in the Fabric source tree. Each migrated feature must compile, register, and be tested in-game before being marked complete.
