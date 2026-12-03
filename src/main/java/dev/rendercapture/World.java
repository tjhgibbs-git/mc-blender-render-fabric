package dev.rendercapture;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

record World(String name, String saveDirectory, Path output) {
    static World current(Minecraft mc) throws IOException {
        if (mc.level == null || mc.player == null) throw new IOException("Join a world first.");
        var server = mc.getSingleplayerServer();
        String name;
        Path save = null;
        String key;
        if (server != null) {
            name = server.getWorldData().getLevelName();
            save = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            String folder = save.getFileName().toString();
            key = folder.matches("(?=.*[a-zA-Z0-9-])[a-zA-Z0-9_-]{1,80}") && Store.safe(folder).equals(folder)
                ? folder : keyed("world", folder);
        } else {
            var remote = mc.getCurrentServer();
            if (remote == null) throw new IOException("World identity unavailable.");
            name = remote.name;
            key = keyed("server", remote.ip);
        }
        var root = Store.directory(mc.gameDirectory.toPath(), "render-captures");
        return new World(name, save == null ? null : save.toString(), Store.directory(root, key));
    }
    private static String keyed(String prefix, String id) {
        String stem;
        try { stem = Store.safe(id); } catch (IllegalArgumentException e) { stem = prefix; }
        return prefix + "-" + stem + "-" + UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
    }
}
