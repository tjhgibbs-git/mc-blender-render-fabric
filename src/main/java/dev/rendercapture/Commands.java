package dev.rendercapture;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.*;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

public final class Commands implements ClientModInitializer {
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(literal("render")
            .executes(ctx -> { message("/render shot <name>  ·  list  ·  folder  ·  tp <name>"); return 1; })
            .then(literal("shot").then(argument("name", StringArgumentType.greedyString()).executes(ctx ->
                    run(() -> Capture.request(client(), ctx.getArgument("name", String.class))))))
            .then(literal("folder").executes(ctx -> run(() -> {
                Path folder = World.current(client()).output().toAbsolutePath();
                Blaze3D.openPath(folder);
                message(folder.toString());
            })))
            .then(literal("list").executes(ctx -> run(() -> {
                var names = Store.list(World.current(client()).output());
                message(names.isEmpty() ? "No shots yet. Use /render shot <name>." : "Shots · select a name for teleport");
                for (String name : names) chat(link(name, new ClickEvent.RunCommand("/render tp " + name)));
            })))
            .then(literal("tp").then(argument("name", StringArgumentType.greedyString()).suggests((ctx,b) -> {
                try {
                    for (String name : Store.list(World.current(client()).output()))
                        if (name.startsWith(b.getRemaining())) b.suggest(name);
                } catch (IOException ignored) { /* Command execution reports storage errors. */ }
                return b.buildFuture();
            }).executes(ctx -> run(() -> teleport(ctx.getArgument("name", String.class))))))));
        ClientTickEvents.END_CLIENT_TICK.register(Capture::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Capture.cancel("Client stopping."));
    }

    private static void teleport(String name) throws IOException {
        Path world = World.current(client()).output();
        if (!Store.list(world).contains(name)) throw new IOException("Unknown shot. Use /render list.");
        var data = Store.JSON.fromJson(Files.readString(world.resolve(name).resolve("metadata.json")), Metadata.class);
        var p = data.returnPoint();
        if (data.schemaVersion() != 1 || p == null || Identifier.tryParse(data.dimension()) == null
                || !Double.isFinite(p.x()) || !Double.isFinite(p.y()) || !Double.isFinite(p.z())
                || !Float.isFinite(p.yaw()) || !Float.isFinite(p.pitch())) throw new IOException("Invalid saved return point.");
        String tp = "/tp @s " + decimal(p.x()) + " " + decimal(p.y()) + " " + decimal(p.z()) + " " + decimal(p.yaw()) + " " + decimal(p.pitch());
        if (!client().level.dimension().identifier().toString().equals(data.dimension()))
            tp = "/execute in " + data.dimension() + " run " + tp.substring(1);
        chat(link("Teleport to " + name + " · click to fill command", new ClickEvent.SuggestCommand(tp)));
    }

    private static String decimal(double value) { return java.math.BigDecimal.valueOf(value).toPlainString(); }

    private static MutableComponent link(String name, ClickEvent action) {
        return Component.literal(name).withStyle(ChatFormatting.AQUA, ChatFormatting.UNDERLINE)
                .withStyle(style -> style.withClickEvent(action));
    }
    private interface Action { void run() throws IOException; }
    private static int run(Action action) {
        try { action.run(); return 1; }
        catch (Exception ex) { error(ex); return 0; }
    }
    private static Minecraft client() { return Minecraft.getInstance(); }
    private static void chat(Component text) { client().gui.hud.getChat().addClientSystemMessage(text); }
    static void message(String text) { chat(Component.literal(text)); }
    static void error(Exception ex) {
        LoggerFactory.getLogger("render-capture").warn("Render Capture", ex);
        chat(Component.literal("Render Capture · " + ex.getMessage()).withStyle(ChatFormatting.RED));
    }
}
