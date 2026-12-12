package de.totemring;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TotemRing implements ClientModInitializer {
    private static final long DURATION_MS = 1200; // Dauer der Animation
    private static final float MAX_RADIUS = 1.0f; // 2 Bloecke Durchmesser
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("totemring.txt");
    private static final List<Ring> RINGS = new ArrayList<>();
    public static int color = 0xFF33CC;

    private record Ring(Vec3 pos, long start) {}

    public static void spawn(Vec3 pos) {
        RINGS.add(new Ring(pos, System.currentTimeMillis()));
    }

    public static void save() {
        try { Files.writeString(CONFIG, Integer.toString(color)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(CONFIG)) color = Integer.parseInt(Files.readString(CONFIG).trim());
        } catch (IOException | NumberFormatException e) { e.printStackTrace(); }

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("totemring", "main"));
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.totemring.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) client.setScreenAndShow(new ColorScreen());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RINGS.clear());
        LevelRenderEvents.COLLECT_SUBMITS.register(TotemRing::render);
    }

    private static void render(LevelRenderContext ctx) {
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.start() >= DURATION_MS);
        if (RINGS.isEmpty()) return;

        Vec3 cam = ctx.levelState().cameraRenderState.pos;
        PoseStack poseStack = ctx.poseStack();

        for (Ring ring : RINGS) {
            float t = (now - ring.start()) / (float) DURATION_MS;
            float radius = MAX_RADIUS * (1 - (1 - t) * (1 - t) * (1 - t)); // weiches Auslaufen
            float alpha = t < 0.5f ? 1f : (1 - t) * 2; // ab der Haelfte verblassen
            float x = (float) (ring.pos().x - cam.x);
            float y = (float) (ring.pos().y - cam.y) + 0.03f;
            float z = (float) (ring.pos().z - cam.z);

            // lightning = additiv leuchtend
            ctx.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
                Matrix4f m = pose.pose();
                band(buffer, m, x, y, z, radius - 0.15f, radius - 0.03f, 0, alpha * 0.6f);
                band(buffer, m, x, y, z, radius - 0.03f, radius + 0.03f, alpha, alpha);
                band(buffer, m, x, y, z, radius + 0.03f, radius + 0.15f, alpha * 0.6f, 0);
            });
        }
    }

    private static void band(VertexConsumer b, Matrix4f m, float x, float y, float z,
                             float inner, float outer, float innerA, float outerA) {
        inner = Math.max(inner, 0);
        outer = Math.max(outer, 0);
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            float[][] v = {
                    {x + c1 * inner, z + s1 * inner, innerA},
                    {x + c1 * outer, z + s1 * outer, outerA},
                    {x + c2 * outer, z + s2 * outer, outerA},
                    {x + c2 * inner, z + s2 * inner, innerA}};
            // beide Seiten zeichnen, damit man den Ring von oben und unten sieht
            for (int k = 0; k < 4; k++) vertex(b, m, v[k], y);
            for (int k = 3; k >= 0; k--) vertex(b, m, v[k], y);
        }
    }

    private static void vertex(VertexConsumer b, Matrix4f m, float[] v, float y) {
        b.addVertex(m, v[0], y, v[1])
         .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, (int) (v[2] * 255));
    }
}
