# LunarForge — Legacy Fabric 1.8.9

This is a separate Legacy Fabric implementation. The original Forge project
remains under `forge-mod/` and is not modified by this port.

## Build

The GitHub Actions workflow builds this project with JDK 21 and publishes the
resulting JAR as a workflow artifact. Locally, run `gradle build` from this
directory with JDK 21.

## Porting status

- [x] Separate Legacy Fabric project and Minecraft 1.8.9 dependencies
- [x] Fabric client entrypoint
- [x] Copy all 647 Forge resource assets into this project's resource tree
- [x] Dedicated GitHub Actions build workflow
- [x] Copy first platform-independent Java logic classes (Anim, ClickerTiming, HudAnchor, Display, ClientFeature)\n- [ ] Port Forge lifecycle and event-bus registrations
- [ ] Replace Forge keybinding registration and input events
- [ ] Port HUD, GUI screens and rendering hooks
- [ ] Port module/configuration system
- [ ] Replace Forge coremod/ASM transformers with supported Fabric hooks
- [ ] Port cosmetics, emotes, waypoints and network integrations
- [ ] Build and test in an actual Legacy Fabric 1.8.9 client

See [PORTING_MAP.md](PORTING_MAP.md) for the source-level migration plan and the exact classes already reused. This is an in-progress port, not feature parity yet. Forge-specific code must be
migrated feature by feature; copying Forge classes unchanged will not produce
a working Fabric mod.
