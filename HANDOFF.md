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
| 4. Clean image | Passed. Both reference images had no visible HUD, chat, crosshair or hotbar. In a follow-up run F3 was enabled during capture: the PNG had no debug text and F3 was still on afterward. |
| 5. Active camera | First-person eye Y was −58.38 with feet at −60. Third-person spectator Z was −3.5 with player Z at +0.5. Third-person front in creative flight and spectating a cow both passed. The cow capture's camera X was 3.5, matching the cow rather than the player. Orbit camera mods remain manual. |
| 6. Reconstruct framing | Verified scalar FOV conversion and observed a 70° configured FOV with effective values near 70° and 76.79°. Projecting the four corners of a known test wall with the SCHEMA.md formula landed within 0.35–0.72 px of the corners in the PNG. |
| 7. Bounds | Passed positive, negative and boundary unit cases. Runtime sample with five chunks gave radius 80 and inclusive X/Z limits [−80,95]. Nether Y limits [0,255] and a custom dimension's Y limits [−128,63] matched each dimension's buildable range. |
| 8. Spectator | Passed in third-person spectator mode. |
| 9. Resolution | Passed at 854×480, 800×450, ultrawide 1024×360 and portrait 360×640. Each PNG matched its JSON dimensions. |
| 10. Duplicates | Passed. Both test and test_2 survived. Unit test also reserved a name against an existing incomplete directory. |
| 11. Optional metadata | With Iris and Distant Horizons absent, both optional fields were null. With Iris 1.11.7 and Complementary Reimagined r5.10, `shaderPack` named the pack. `lodSettings` stayed null with Distant Horizons 3.3.4, as documented (no adapter). Sodium 0.9.3 is incompatible with Iris 1.11.7 at load time, which is a Fabric Loader refusal unrelated to this mod. Iris was retested with Sodium 0.9.2. |
| 12. World writes | Passed. A JFR `jdk.FileWrite` trace of one capture showed only `render-captures/<world>/trace/metadata.tmp` and `reference.png`, plus Minecraft's own log files. |
| 13. Idle overhead | Over one 240-frame sample each on llvmpipe, frame time was median 16.8 ms / p95 21.9 ms with the mod and 15.1 ms / 24.4 ms without. The medians differ by more than the p95s do, in opposite directions, so the gap is within run-to-run noise. Repeat on real GPU hardware for a firm figure. |

The development client tried OpenGL first and its Xvfb GLX visual was unavailable. Vulkan successfully rendered every reference frame.

### Follow-up manual checks (2026-12-03, disposable instances)

- **Commands and storage.** Captures named `test`, `test_2` and `_CON` came from a repeated name and the Windows device name CON. `/render folder` printed the capture folder. With the capture folder read-only, the client reported `AccessDeniedException` and printed no success message. After write access was restored, the next shot saved normally.
- **Permissions.** In a world with cheats disabled, capture still worked. The client's `/tp` was rejected by vanilla ("Unknown or incomplete command"), and the player stayed put.
- **Leaving mid-capture.** Leaving the world with a shot pending printed "World changed or screenshot timed out." and wrote no shot.
- **Prism modpack.** The full Prism `26.3` instance mod set, including Axiom and WorldEdit, loaded alongside the mod. The capture test passed. The release JAR is installed in that instance's `mods` folder, and its SHA-256 matches `build/libs/render-capture-1.0.0.jar`.
- **Sodium, Iris, Distant Horizons.** The capture test passed with each mod individually and with all three together. In the combined run Distant Horizons logged `Close the existing render pass` twice. Both times DH was posting its own low-memory or GC warning to chat during Iris's shadow pass, with no Render Capture frames in the stack. Sodium's `lspci` exec failure is only its GPU probe on WSL.

Still manual: an orbit or freecam camera mod, resizing during GPU readback, leaving the world back to the title screen with a pending request on real hardware, clicking the teleport suggestion in the shot list, and frame timing on a real GPU.
