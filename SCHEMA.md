# Capture metadata v1

Each shot directory contains one JSON object. Numbers use JSON number syntax, including fractional block positions. Read positions as IEEE 754 doubles. Renderer matrix entries and quaternions originate as floats. Optional fields can be null.

| Field | Meaning |
| --- | --- |
| schemaVersion, shotName | Integer format version and unique allocated directory name |
| timestamp, minecraftVersion | UTC ISO-8601 frame sampling time and game release |
| worldName, saveDirectory, dimension | Display name, absolute local save path (null on remote connections), namespaced dimension ID |
| returnPoint | player feet x/y/z and player yaw/pitch used for teleport suggestions |
| camera.pose | Render-state camera x/y/z and camera yaw/pitch. Detached cameras and third person can differ substantially from returnPoint. |
| camera.orientationXYZW, roll | Camera-to-world unit quaternion in x,y,z,w order. Roll is the residual rotation in degrees around camera-local +Z after removing yaw and pitch (right-hand rule). It is null if the quaternion also differs on another axis. Use the quaternion for arbitrary rotations. |
| camera.configuredFov, effectiveFov, fovAxis | User setting and vertical perspective angle in degrees. The effective angle comes from the world lens’s vertical focal scale and includes game camera FOV changes. |
| camera.projectionType, mode | World projection convention and selected Minecraft camera mode |
| camera.width, height, aspectRatio | Native framebuffer pixels and width divided by height |
| camera.near, far, zeroToOneDepth | Vanilla camera clip distances in blocks and backend NDC depth convention. Depth is reversed. A mod can override the projection independently. |
| camera.relativeViewMatrix, projectionMatrix | Camera-relative world-to-view rotation and world projection submitted to the vanilla projection buffer, including view bob, damage tilt and portal transforms |
| renderSettings | Configured and effective render distance and configured simulation distance in chunks, graphics preset, cloud status and configured cloud range. shaderPack is best-effort via an already loaded Iris instance. lodSettings is reserved and null. |
| environment | worldTime is elapsed game ticks. timeOfDay is the dimension default clock modulo 24000, when defined. sunAngleRadians and moonPhase describe the rendered Overworld-style sky. Rain and thunder each have a state and interpolated intensity in [0,1]. biome is the camera block’s biome registry ID if loaded. skylight, ambientLight and skybox are dimension properties. |
| suggestedBounds | Inclusive minimum and maximum block coordinates along X, Y and Z, camera chunk X/Z and configured radius in blocks |

## Reconstructing the camera

World axes are +X east, +Y up and +Z south. Positions and clip distances use blocks. At yaw 0 and pitch 0 the camera faces +Z. Positive yaw turns toward −X, and positive pitch looks down. View space uses +X right, +Y up and −Z forward. Image pixels start at the top left.

Arrays store matrices column-major, with index `4 * column + row`. Use column vectors. First subtract the camera position from the world point in double precision. Then compute `clip = projectionMatrix * relativeViewMatrix * vec4(relativePoint, 1)`. Divide xyz by clip.w. For vanilla projection, x = −1 is left and y = +1 is top. With zeroToOneDepth true the near/far NDC depths are 1/0, otherwise 1/−1. Post-process lens warps and shader-specific camera transforms may require external shader information. The exported projection is the most complete record of vanilla framing.

## Suggested terrain

Camera chunk indices are floor(position / 16), including negative coordinates. Extend by the configured chunk distance in every horizontal direction and include all 16 blocks of each boundary chunk. The vertical interval covers the dimension’s buildable blocks. This square is a terrain export suggestion. Loaded chunks and the visible frustum can differ. Shadows, reflections, distant terrain or scenery outside the square may require a larger export.
