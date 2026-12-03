package dev.rendercapture;

import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import java.io.IOException;

public final class Capture {
    private record Request(ClientLevel level, World world, String name, long start) {}
    private static Request pending;
    private static Matrix4f matrix;
    private static boolean reading;

    static void request(Minecraft mc, String name) throws IOException {
        if (pending != null) throw new IOException("Another capture is in progress.");
        pending = new Request(mc.level, World.current(mc), Store.safe(name), System.nanoTime());
    }

    public static void projection(Matrix4f rendered) {
        if (pending == null || reading) return;
        var mc = Minecraft.getInstance();
        matrix = mc.level == pending.level && mc.gui.screen() == null ? new Matrix4f(rendered) : null;
    }
    public static boolean armed() { return matrix != null; }

    public static void readFrame(GameRenderer renderer) {
        if (matrix == null) return;
        var mc = Minecraft.getInstance();
        var request = pending;
        try {
            var frame = Metadata.sample(mc, renderer, request.world, matrix);
            matrix = null;
            reading = true;
            Screenshot.takeScreenshot(renderer.mainRenderTarget(), image -> mc.execute(() -> {
                try (image) {
                    if (request != pending || mc.level != request.level) return;
                    var path = Store.write(request.world.output(), request.name, frame, image::writeToFile);
                    Commands.message("Saved " + path.toAbsolutePath());
                } catch (Exception ex) { Commands.error(ex); }
                finally { if (pending == request) clear(); }
            }));
        } catch (Exception ex) { clear(); Commands.error(ex); }
    }
    static void tick(Minecraft mc) {
        if (pending != null && (mc.level != pending.level || System.nanoTime()-pending.start > 30_000_000_000L))
            cancel("World changed or screenshot timed out.");
    }
    static void cancel(String reason) {
        if (pending != null) { clear(); Commands.error(new IOException(reason)); }
    }
    private static void clear() { pending = null; matrix = null; reading = false; }
}
