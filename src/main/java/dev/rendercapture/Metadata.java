package dev.rendercapture;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Matrix4f;
import java.time.Instant;
import java.util.function.Supplier;

record Metadata(int schemaVersion, String shotName, String timestamp, String minecraftVersion,
                String worldName, String saveDirectory, String dimension, Camera camera,
                Pose returnPoint, Settings renderSettings, Environment environment, Bounds suggestedBounds) {
    record Pose(double x, double y, double z, float yaw, float pitch) {}
    record Camera(Pose pose, Double roll, float[] orientationXYZW, int configuredFov, Double effectiveFov,
                  String fovAxis, String projectionType, String mode, int width, int height,
                  double aspectRatio, float[] relativeViewMatrix, float[] projectionMatrix,
                  boolean zeroToOneDepth, float near, float far) {}
    record Settings(int renderDistance, int effectiveRenderDistance, int simulationDistance,
                    String graphics, String clouds, int cloudRange, String shaderPack, String lodSettings) {}
    record Environment(long worldTime, Long timeOfDay, Float sunAngleRadians, String moonPhase,
                       boolean raining, boolean thundering, float rainIntensity, float thunderIntensity,
                       String biome, boolean skylight, float ambientLight, String skybox) {}

    Metadata named(String name) {
        return new Metadata(schemaVersion, name, timestamp, minecraftVersion, worldName, saveDirectory,
                dimension, camera, returnPoint, renderSettings, environment, suggestedBounds);
    }

    static Metadata sample(Minecraft mc, GameRenderer renderer, World world, Matrix4f projection) {
        var level = mc.level;
        var frame = renderer.gameRenderState().levelRenderState;
        var c = frame.cameraRenderState;
        if (!c.initialized) throw new IllegalStateException("Camera is not ready.");
        var p = c.pos;
        var target = renderer.mainRenderTarget();
        int w = target.width, h = target.height;
        var options = mc.options;
        var q = c.orientation;
        var camera = new Camera(new Pose(p.x, p.y, p.z, c.yRot, c.xRot), roll(c.yRot, c.xRot, q),
                new float[]{q.x,q.y,q.z,q.w}, options.fov().get(), fov(c.projectionMatrix.m11()),
                "vertical", "perspective", options.getCameraType().name(), w, h, (double)w/h,
                c.viewRotationMatrix.get(new float[16]), projection.get(new float[16]),
                RenderSystem.getDevice().getDeviceInfo().isZZeroToOne(), net.minecraft.client.Camera.PROJECTION_Z_NEAR, c.depthFar);
        int distance = options.renderDistance().get();
        var settings = new Settings(distance, options.getEffectiveRenderDistance(), options.simulationDistance().get(),
                options.graphicsPreset().get().name(), options.getCloudStatus().name(), options.cloudRange().get(),
                shaderPack(), null);
        var type = level.dimensionType();
        var sky = frame.skyRenderState;
        boolean celestial = sky.skybox == DimensionType.Skybox.OVERWORLD;
        String biome = optional(() -> level.hasChunkAt(c.blockPos)
                ? level.getBiome(c.blockPos).unwrapKey().map(k -> k.identifier().toString()).orElse(null) : null);
        var env = new Environment(frame.gameTime, optional(() -> type.defaultClock().isPresent()
                ? Math.floorMod(level.getDefaultClockTime(), 24000L) : null),
                celestial ? sky.sunAngle : null, celestial && sky.moonPhase != null ? sky.moonPhase.name() : null,
                level.isRaining(), level.isThundering(), level.getRainLevel(frame.worldPartialTicks),
                level.getThunderLevel(frame.worldPartialTicks), biome, type.hasSkyLight(), type.ambientLight(), type.skybox().name());
        var player = mc.player;
        var feet = new Pose(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        return new Metadata(1, null, Instant.now().toString(), "26.3", world.name(), world.saveDirectory(),
                level.dimension().identifier().toString(), camera, feet, settings, env,
                Bounds.around(p.x, p.z, distance, level.getMinY(), level.getMaxY()));
    }

    static Double roll(float yaw, float pitch, org.joml.Quaternionf orientation) {
        // Remove vanilla yaw and pitch. A remaining twist about local +Z is bank.
        var residual = new org.joml.Quaternionf().rotationYXZ((float)Math.PI - (float)Math.toRadians(yaw),
                -(float)Math.toRadians(pitch), 0).conjugate().mul(orientation);
        if (Math.abs(residual.x) + Math.abs(residual.y) > 1e-4) return null;
        return Math.IEEEremainder(Math.toDegrees(2 * Math.atan2(residual.z, residual.w)), 360);
    }

    static Double fov(float scale) {
        return Float.isFinite(scale) && scale != 0 ? Math.toDegrees(2*Math.atan(1/Math.abs((double)scale))) : null;
    }
    private static <T> T optional(Supplier<T> get) {
        try { return get.get(); } catch (RuntimeException | LinkageError ex) { return null; }
    }
    private static String shaderPack() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return null;
        try {
            var iris = Class.forName("net.irisshaders.iris.Iris");
            var pack = (java.util.Optional<?>)iris.getMethod("getCurrentPack").invoke(null);
            return pack.isPresent() ? (String)iris.getMethod("getCurrentPackName").invoke(null) : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) { return null; }
    }
}
