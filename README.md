# Ultimate Finisher (Fabric, Minecraft 1.21.11, Mojang mappings)

**Status: complete source, NOT compiled or run.** The environment that produced this had no network, so Gradle could not
download Loom/Minecraft/Fabric API. No JAR is included. Expect a few compile fixes on first build (see "Verify first").

## Build
1. Install JDK 21 and Gradle 9.x. In this folder run `gradle wrapper --gradle-version 9.2.1` once.
2. Check `gradle.properties` against https://fabricmc.net/develop (loader / Fabric API / Loom for 1.21.11).
3. `./gradlew build` -> `build/libs/ultimate-finisher-1.0.0.jar`. Dev client: `./gradlew runClient`. Server: `./gradlew runServer`.
4. Install: JAR + Fabric API in `mods/` on server and clients (the mod is required on both).

## Controls / permissions / config
- Default key **G** (Controls > Ultimate Finisher). Config: `config/ultimatefinisher.json` (generated on first run).
- Permissions use vanilla scoreboard tags (no extra dependency): `permissionMode: "TAG_REQUIRED"` then
  `/tag <player> add finisher_allowed`. Deny anyone with `/tag <player> add finisher_denied`.
- No cooldown by default. A 4-tick anti-spam guard and "one active sequence per player" always apply.

## Test plan (needs 2 players: `runServer` + two clients, or LAN)
1. Press G aiming at the other player <= 20 blocks: purple ring appears, sequence starts.
2. Aim at nothing / a wall-blocked player / >20 blocks: action-bar rejection, no teleport.
3. Teleport lands in front of the target, never inside blocks/lava/water (test in a 1-block tunnel and next to lava).
4. Watch from the second client: attacker pose phases, particles, afterimage dust.
5. Target health drops by 10 hearts exactly once (`armorBypass` on; Resistance/Absorption still reduce it).
6. Knockback: target is pushed away; movement stays server-authoritative.
7. Lethal hit: remains particles appear at the body for `remainsLifetimeTicks`.
8. Spam G: only one sequence runs; after it ends you can use it again immediately (no cooldown).
9. Teamed players / PvP off / creative target / `finisher_denied` tag: rejected.
10. Log out the target or attacker mid-sequence: sequence cancels, no errors, no leaked state.

## What is real vs. not
Implemented in code: keybind, server raycast + LOS + team/PvP/tag checks, safe-teleport search, session state machine,
exactly-once damage, armor-bypass option, server knockback, compact S2C state packets, per-part pose animation (mixin),
purple particle effects, camera shake, remains entity, sound events, config, disconnect/shutdown cleanup.

NOT done / approximations (be aware):
- **Sounds** are aliased to vanilla sound events in `sounds.json`. Add real `.ogg` files in `assets/ultimatefinisher/sounds/` and point the JSON at them.
- **Afterimage** and **glowing eyes / hand energy** are dust-particle approximations, not model/emissive render layers.
- **Remains** are a particle silhouette on an invisible entity, not a model. No custom model/texture assets exist (`models/`, `textures/`, `animations/` are empty placeholders).
- **Purple lightning** is spark/dust particles (real lightning would damage and ignite).
- Animation uses hand-authored keyframes in `FinisherPose.java` (no external animation framework). Tune values in-game; arm z-sign may need flipping.
- The attacker's facing is set once at teleport, not continuously re-aimed.
- Camera shake nudges the local view angles by <= ~1.2 degrees (no camera mixin).

## Verify first (API touchpoints I could not check offline)
`KeyMapping.Category.register`, `AvatarRenderState.id` and the `PlayerModel.setupAnim` descriptor (mixin),
`Identifier.fromNamespaceAndPath`, `EntityType.Builder.build(ResourceKey)`, `Entity.hurtServer/ValueInput/ValueOutput`,
`ServerGamePacketListenerImpl.teleport(5 args)`, `MinecraftServer.isPvpAllowed`, `Entity.invulnerableTime` visibility,
`LivingEntity.knockback`, `Level.containsAnyLiquid`, `getMinY`. Fix by following compiler errors; each is one line.
