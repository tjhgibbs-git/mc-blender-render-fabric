# Render Capture

Frame your shot in Minecraft and enter `/render shot castle_overview`. The next world frame supplies both the reference PNG and the camera data. Keep your view steady until the saved path appears in chat.

## Install

Use a Minecraft Java **26.3** Fabric profile with **Java 25**, Fabric Loader **0.20.1** and Fabric API **0.165.0+26.3**. Put Fabric API and `render-capture-1.0.0.jar` in that instance’s `mods` directory. Launch the profile and join a world. Capture, listing and folder access run entirely on the client.

| Command | Action |
| --- | --- |
| `/render shot <name>` | Save the current composition. Spaces are accepted. Duplicate names receive suffixes starting at `_2`. |
| `/render list` | Browse the current world’s shots. Select a name to show its teleport action. |
| `/render tp <name>` | Tab-complete a saved name, click the teleport text to fill chat, then press Enter to travel. Vanilla teleport permissions apply only when you execute the suggested command. |
| `/render folder` | Open the current world’s output folder. |

The teleport command restores the recorded **player feet position, yaw and pitch**. For third-person shots, select the recorded camera mode and FOV yourself. Spectating another entity, camera collisions, zoom mods and movement can affect the resulting view.

Each successful shot has `reference.png` and UTF-8 `metadata.json` under `<game directory>/render-captures/<world>/<shot>/`. Local worlds use the save folder for identification. Names with unsupported characters receive a filesystem-safe form. The mod adds no keybindings. G, H and J stay available for your generator mods.

## Build and verify

Run `./gradlew build` with JDK 25. The installable JAR appears in `build/libs/`. Run `./gradlew runClientGameTest` to exercise capture in a disposable single-player world on a machine with a working graphics backend. Linux CI can use Xvfb and Mesa. The Gradle wrapper uses 9.8.2, Loom 1.19.3 and Mojang’s unobfuscated names. Dependency downloads are build-time only.

See [the schema](SCHEMA.md), [example metadata](example/metadata.json) and [test handoff](HANDOFF.md).

Version checks used the [Mojang release manifest](https://piston-meta.mojang.com/v1/packages/1b9e8c024b5f63994b6fe842d1adec0ea25bc264/26.3.json) and the [Fabric 26.3 development notes](https://fabricmc.net/2026/09/15/263.html). The pinned versions also match the working 26.3 configuration in your Fabric projects.
