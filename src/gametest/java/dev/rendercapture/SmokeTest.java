package dev.rendercapture;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.io.IOException;

public final class SmokeTest implements FabricClientGameTest {
    public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            Path folder = ctx.computeOnClient(mc -> World.current(mc).output());
            var first = capture(ctx, folder, "test");
            world.getServer().runCommand("gamemode spectator @a");
            ctx.waitFor(mc -> mc.player.isSpectator());
            ctx.getInput().resizeWindow(800, 450);
            ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            ctx.waitTicks(5);
            var second = capture(ctx, folder, "test_2");
            if (!second.camera().mode().equals("THIRD_PERSON_BACK") || first.camera().width() == second.camera().width())
                throw new AssertionError("Expected a resized third-person capture");
            if (!Files.isRegularFile(folder.resolve("test/reference.png"))) throw new AssertionError("Lost first shot");
        } catch (IOException ex) { throw new IllegalStateException(ex); }
    }

    private Metadata capture(ClientGameTestContext ctx, Path folder, String allocated) throws IOException {
        ctx.runOnClient(mc -> mc.player.connection.sendCommand("render shot test"));
        Path shot = folder.resolve(allocated);
        ctx.waitFor(mc -> Files.exists(shot.resolve("metadata.json")), 400);
        var frame = Store.JSON.fromJson(Files.readString(shot.resolve("metadata.json")), Metadata.class);
        var png = ImageIO.read(shot.resolve("reference.png").toFile());
        if (png == null || png.getWidth() != frame.camera().width() || png.getHeight() != frame.camera().height())
            throw new AssertionError("PNG dimensions differ from camera metadata");
        if (!allocated.equals(frame.shotName())) throw new AssertionError("Wrong shot identity");
        return frame;
    }
}
