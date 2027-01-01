# GG PROXY CLIENT 0.16.2 (source)

Client-side Fabric mod for Minecraft 1.21.4 / Java 21.

## Included modules
- Existing: Armor HUD, FPS, Koordynaty, Cooldown ataku, Procenty miecza, TPA alarm.
- Added: AutoDripstone (hold left mouse button on the underside of a closed trapdoor), AutoChat (editable message and configurable interval, minimum 5 seconds), Air Stuck (toggle key; zeroes local player velocity while airborne), Anti-Kostka (Ctrl+I saves the inventory layout, Ctrl+O restores it, J opens the page), AutoZupka (uses soup from the hotbar below a configurable health threshold), Health (health display for the crosshair target), PROXY Scan (requests `/stats <nick>` for the crosshair target and reads the stats screen), Fast Disable (turns off other client modules).
- Safe Mode remains on L and prevents opening the client GUI with P until disabled.

## Limitations
- Server-side behavior is authoritative. Air Stuck, automated item use, inventory rearrangement, and commands can be rejected or corrected by a multiplayer server.
- PROXY Scan is limited to the server's existing `/stats` command and a player selected with the crosshair. It does not infer armor/event-item quality, automatically teleport to players, or change chat channels because those server-specific command formats and permissions are unknown.
- AutoChat intentionally does not append random characters to bypass duplicate-message or anti-spam protections. It has a minimum 5-second interval; server rules still apply.
- Fast Disable only switches off modules; it does not delete the mod or crash Minecraft.

## Build
Run `gradle build` with Java 21 and network access to resolve Fabric Loom dependencies. Output JAR is written to `build/libs/`.
