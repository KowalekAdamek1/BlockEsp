package dev.blockesp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Skanuje po kilka chunków na tick, żeby gra nie przycinała. */
public final class Scanner {
    public record Hit(BlockPos pos, int color) {}

    private static final int CHUNKS_PER_TICK = 6;

    private static final Map<Long, List<Hit>> found = new HashMap<>();
    private static final Map<Block, Integer> wanted = new IdentityHashMap<>();
    private static List<int[]> queue = new ArrayList<>();
    private static int next = 0;
    private static ClientLevel lastLevel;
    private static List<Hit> nearest = new ArrayList<>();
    private static int ticks = 0;

    /** Wywoływane po zmianie ustawień. */
    public static void reset() {
        found.clear();
        nearest = new ArrayList<>();
        queue.clear();
        next = 0;
    }

    public static List<Hit> hits() {
        return nearest;
    }

    public static void tick(Minecraft client) {
        ClientLevel level = client.level;
        if (level != lastLevel) {
            lastLevel = level;
            reset();
        }
        Config c = Config.get();
        if (level == null || client.player == null || !c.enabled) return;

        if (next >= queue.size()) buildQueue(client, c);

        for (int i = 0; i < CHUNKS_PER_TICK && next < queue.size(); i++) {
            int[] pos = queue.get(next++);
            scan(level, pos[0], pos[1]);
        }

        if (++ticks % 5 == 0) updateNearest(client, c);
    }

    private static void buildQueue(Minecraft client, Config c) {
        wanted.clear();
        for (Block block : BuiltInRegistries.BLOCK) {
            Config.Entry e = c.blocks.get(BuiltInRegistries.BLOCK.getKey(block).toString());
            if (e != null && e.on) wanted.put(block, e.color);
        }
        int px = client.player.getBlockX() >> 4;
        int pz = client.player.getBlockZ() >> 4;
        int r = (c.range >> 4) + 1;
        queue = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                queue.add(new int[]{px + dx, pz + dz});
            }
        }
        queue.sort((a, b) -> Integer.compare(
                (a[0] - px) * (a[0] - px) + (a[1] - pz) * (a[1] - pz),
                (b[0] - px) * (b[0] - px) + (b[1] - pz) * (b[1] - pz)));
        found.keySet().removeIf(key -> Math.abs((int) (key >> 32) - px) > r || Math.abs((int) key.longValue() - pz) > r);
        next = 0;
    }

    private static void scan(ClientLevel level, int cx, int cz) {
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null || wanted.isEmpty()) {
            found.remove(key);
            return;
        }
        List<Hit> hits = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> wanted.containsKey(s.getBlock()))) continue;
            int baseY = (chunk.getMinSectionY() + i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        Integer color = wanted.get(state.getBlock());
                        if (color != null && hits.size() < 4000) {
                            hits.add(new Hit(new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z), color));
                        }
                    }
                }
            }
        }
        found.put(key, hits);
    }

    /** Rysujemy tylko najbliższe 1500, żeby nie zabić FPS. */
    private static void updateNearest(Minecraft client, Config c) {
        BlockPos p = client.player.blockPosition();
        double max = (double) c.range * c.range;
        List<Hit> list = new ArrayList<>();
        for (List<Hit> hits : found.values()) {
            for (Hit h : hits) {
                if (h.pos.distSqr(p) <= max) list.add(h);
            }
        }
        list.sort((a, b) -> Double.compare(a.pos.distSqr(p), b.pos.distSqr(p)));
        nearest = list.size() > 1500 ? new ArrayList<>(list.subList(0, 1500)) : list;
    }
}
