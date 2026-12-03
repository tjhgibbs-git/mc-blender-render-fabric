# Verification handoff

## Tests

Run `./gradlew build` for compilation, packaging and JUnit tests. Run `./gradlew runClientGameTest` for the real Fabric client test. The latter uses a disposable world under Gradle’s test run directory, which Loom resets on reruns. Keep personal captures in your normal game instance.

## Manual checks

1. Put the release JAR and matching Fabric API in a fresh 26.3 instance. Join a local world with cheats disabled. Open chat, type `/render shot castle overview`, and check the saved path. Read both files. Use `/render folder` and `/render list` to find them again. Repeat with the same name, an invalid punctuation-only name and a Windows device name such as CON.
2. Enable F3, chunk boundaries, chat and a visible crosshair. Aim at a block while holding an item. Inspect the PNG for the debug text, gizmos, hand, hotbar, selection outline and chat. Confirm the same settings are still active after capture.
3. Photograph a recognisable corner in first person, both third-person views, creative flight and while spectating another entity. Include a camera close to a wall. Check the PNG pixel dimensions against JSON. At a fixed spot compare normal, sprinting and zoomed FOV. Project at least three known world-space corners using the formula in SCHEMA.md and compare their pixel positions.
4. Stand near X = −0.1 and Z = −16.1 with a render distance of two chunks. In first person, expect chunk (−1,−2), X limits [−48,31] and Z limits [−64,15]. Repeat in a custom-height dimension. Compare its Y limits with the dimension’s buildable range.
5. In a cheats-enabled test world select a shot in the list, click its teleport suggestion and press Enter. Check player height, orientation and dimension. Select the original camera mode manually. With cheats disabled, verify capture still works and vanilla enforces its own teleport permissions.
6. Test Sodium, Iris with an active shader pack, Distant Horizons and your preferred camera mod individually and together. Check a resize during capture, leave the world before GPU readback completes, and try a read-only capture directory. Verify error feedback and absence of a success message for incomplete shots. Check title-screen behaviour by leaving during a pending request.
7. Profile idle frames with and without the mod on the same client and world. File monitoring should show capture writes only under render-captures. Minecraft’s integrated server can independently autosave during the test.

## Known limits

- The frame hook runs immediately after vanilla world post-processing and before GUI drawing. Capture suppresses the 3D HUD pass, including hands and screen-space fire/water overlays. Nonstandard shader passes drawn later, external overlays and shader-only lens changes can differ from the saved frame or metadata.
- The camera-relative view and full submitted projection describe world geometry. A single FOV value cannot encode damage tilt, bobbing, asymmetric lenses or a post-process warp. An independent roll is unavailable if the quaternion disagrees with reported yaw and pitch on other axes.
- Shader pack lookup is best effort. Distant Horizons terrain settings have no adapter in this release. Vanilla render distance cannot predict LOD coverage. Multiplayer worlds sharing one server address share one output namespace.
- Teleport uses the captured player's position. It does not recreate detached camera state, reattach a spectator target, or change dimension time, weather, zoom, graphics settings or active mods.
- PNG encoding and the two local file writes can briefly stall the capture frame. An abrupt process kill can leave an incomplete shot directory. Listing ignores it and new captures skip its name.

## Acceptance results from this build

Verified on 2026-12-03 with JDK 25.0.5, Gradle 9.8.2, Fabric Loader 0.20.1, Fabric API 0.165.0+26.3, Xvfb and Mesa llvmpipe Vulkan. The Gradle build, four JUnit tests and the Fabric client GameTest passed. The checked-in example is the first frame’s actual JSON.

| Criterion | Evidence or remaining check |
| --- | --- |
| 1. Build | Passed. Produced the installable JAR for 26.3. |
| 2. Launch | Passed in the Loom Fabric client, including entrypoints and mixin application. Launcher-profile installation remains a manual check. |
| 3. PNG and JSON | Passed. The client executed the registered shot command twice. Java ImageIO decoded both PNGs and Gson parsed both metadata files. |
| 4. Clean image | Both reference images were visually inspected and had no visible HUD, chat, crosshair or hotbar. Repeat with chat input and F3 explicitly open. |
| 5. Active camera | First-person eye Y was −58.38 with feet at −60. Third-person spectator Z was −3.5 with player Z at +0.5. Check orbit and entity-following mods manually. |
| 6. Reconstruct framing | Verified scalar FOV conversion and observed a 70° configured FOV with effective values near 70° and 76.79°. External renderer landmark alignment remains manual. |
| 7. Bounds | Passed positive, negative and boundary unit cases. Runtime sample with five chunks gave radius 80 and inclusive X/Z limits [−80,95]. |
| 8. Spectator | Passed in third-person spectator mode. |
| 9. Resolution | Passed at 854×480 and 800×450. Each PNG matched its JSON dimensions. Ultrawide and portrait framing remain manual checks. |
| 10. Duplicates | Passed. Both test and test_2 survived. Unit test also reserved a name against an existing incomplete directory. |
| 11. Optional metadata | Capture passed with Iris and Distant Horizons absent, both optional fields null. Broken or incompatible optional mod versions remain manual checks. |
| 12. World writes | Source review and capture paths confirm the mod writes under the game directory’s render-captures folder. Filesystem tracing remains manual. |
| 13. Idle overhead | Idle hooks check request state. Matrix copies, GPU readback, JSON sampling and disk writes occur on capture. Frame-time benchmarking remains manual. |

The development client tried OpenGL first and its Xvfb GLX visual was unavailable. Vulkan successfully rendered both reference frames. Interactive folder opening, teleport execution and modpack compatibility were not exercised by the automated run.
