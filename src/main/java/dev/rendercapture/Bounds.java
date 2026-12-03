package dev.rendercapture;

record Bounds(int cameraChunkX, int cameraChunkZ, int radiusBlocks, int minX, int maxX,
              int minZ, int maxZ, int minY, int maxY) {
    static Bounds around(double x, double z, int chunks, int bottom, int top) {
        int cx = Math.floorDiv((int)Math.floor(x), 16);
        int cz = Math.floorDiv((int)Math.floor(z), 16);
        return new Bounds(cx, cz, 16*chunks, 16*(cx-chunks), 16*(cx+chunks)+15,
                16*(cz-chunks), 16*(cz+chunks)+15, bottom, top);
    }
}
