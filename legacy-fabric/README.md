# LunarForge — Legacy Fabric 1.8.9

This is a **separate project folder** for the Legacy Fabric port. The existing
Forge project remains in `forge-mod/` and is not modified by this port.

## Build

Use JDK 21 to run the current Loom toolchain, while the produced mod targets
Java 8 / Minecraft 1.8.9 bytecode.

From this directory:

```bash
gradle build
```

The remapped mod JAR will be produced under `build/libs/`.

## Current status

- [x] Separate Legacy Fabric project and Gradle configuration
- [x] Minecraft 1.8.9 Legacy Yarn mappings and Legacy Fabric API dependency
- [x] Fabric client entrypoint
- [ ] Port Forge lifecycle and event-bus registrations
- [ ] Replace Forge keybinding registration and input events
- [ ] Port HUD, GUI screens and rendering hooks
- [ ] Port module/configuration system
- [ ] Replace Forge coremod/ASM transformers with supported mixins or Fabric hooks
- [ ] Port cosmetics, emotes, waypoints and network integrations
- [ ] Build and test in a Legacy Fabric 1.8.9 client

The Forge source contains many Forge-specific classes, including an FML coremod
and ASM transformers. Those cannot be made Fabric-compatible by copying the
Forge JAR or changing metadata. Each integration must be migrated and tested.
This folder is an initial buildable port foundation, not a completed feature
parity port yet.
