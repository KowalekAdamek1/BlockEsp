package dev.blockesp;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EspRenderer {
    public static void draw() {
        Config c = Config.get();
        Minecraft client = Minecraft.getInstance();
        if (!c.enabled || client.level == null || client.player == null) return;

        // delikatne pulsowanie przezroczystości
        double wave = c.pulse ? (Math.sin(System.currentTimeMillis() / 350.0) + 1) / 2 : 1;
        int fillAlpha = (int) (30 + 40 * wave);

        Vec3 start = null;
        if (c.tracers) {
            float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            start = client.gameRenderer.mainCamera().position()
                    .add(client.player.getViewVector(partial).scale(0.6));
        }

        int tracerCount = 0;
        for (Scanner.Hit hit : Scanner.hits()) {
            int line = 0xFF000000 | hit.color();
            AABB box = new AABB(hit.pos()).inflate(0.004);
            GizmoStyle style = c.fill
                    ? GizmoStyle.strokeAndFill(line, c.lineWidth, (fillAlpha << 24) | hit.color())
                    : GizmoStyle.stroke(line, c.lineWidth);
            Gizmos.cuboid(box, style).setAlwaysOnTop();

            // tracery tylko do 100 najbliższych, żeby ekran był czytelny
            if (start != null && tracerCount++ < 100) {
                Gizmos.line(start, Vec3.atCenterOf(hit.pos()), 0xB0000000 | hit.color()).setAlwaysOnTop();
            }
        }
    }
}
