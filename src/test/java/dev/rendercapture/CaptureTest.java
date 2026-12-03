package dev.rendercapture;

import java.io.IOException;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CaptureTest {
    @Test void floorsNegativeCoordinatesAndIncludesWholeEdgeChunks() {
        assertEquals(new Bounds(-1,-2,32,-48,31,-64,15,-64,319),
                Bounds.around(-0.01,-16.001,2,-64,319));
        assertEquals(new Bounds(1,0,0,16,31,0,15,0,255), Bounds.around(16,0,0,0,255));
    }
    @Test void namesAreSinglePortableComponents() {
        assertEquals("_CON", Store.safe(" CON "));
        assertEquals("_castle_sunset", Store.safe("../castle:sunset"));
        assertThrows(IllegalArgumentException.class, () -> Store.safe(".."));
        assertEquals(90, Store.safe("z".repeat(200)).length());
    }
    @Test void focalScaleToVerticalDegrees() {
        assertEquals(90, Metadata.fov(1), 1e-10);
        assertEquals(35, Metadata.fov((float)(1/Math.tan(Math.toRadians(17.5)))), 1e-5);
        assertNull(Metadata.fov(0));
    }
    @Test void serializesNullsPrecisionAndAllocatedName(@TempDir Path dir) throws Exception {
        var pose = new Metadata.Pose(-1234567.123456789,64,2,90,0);
        var frame = new Metadata(1,null,"2026-01-01T00:00:00Z","26.3","森",null,"minecraft:overworld",
                null,pose,null,null,null);
        Files.createDirectory(dir.resolve("shot"));
        Path saved = Store.write(dir,"shot",frame,p -> Files.write(p,new byte[]{1}));
        var text = Files.readString(saved.resolve("metadata.json"));
        assertTrue(text.contains("\"saveDirectory\": null"));
        assertEquals(frame.named("shot_2"), Store.JSON.fromJson(text,Metadata.class));
        assertEquals(java.util.List.of("shot_2"),Store.list(dir));
        assertThrows(IOException.class, () -> Store.write(dir,"shot",frame,p -> {
            Files.write(p,new byte[]{1});
            throw new IOException("Disk full");
        }));
        assertFalse(Files.exists(dir.resolve("shot_3")));
    }
}
