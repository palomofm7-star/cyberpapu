package com.cyber.respawn.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

/** Interior de la nave en 3D real, dibujado sobre la pantalla. */
final class EscenaNave {
    private static final int CIAN = 0xFF00E5FF, ROSA = 0xFFFF2BD6, METAL = 0xFF2A2F45, OSCURO = 0xFF11131F;

    static void dibujar(GuiGraphics g, float t) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF05060C);
        g.flush();

        float aspecto = (float) g.guiWidth() / g.guiHeight();
        // En pantallas verticales se abre el campo de visión para que quepan las jeringas.
        float fov = aspecto < 1 ? 75 : 55;
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().perspective(
                (float) Math.toRadians(fov), aspecto, 0.1f, 100f), VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack vista = RenderSystem.getModelViewStack();
        vista.pushMatrix();
        vista.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        FogRenderer.setupNoFog();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();

        // Cámara: empieza lejos y de lado, y se acerca al tubo.
        float p = Mth.clamp(t / 140f, 0, 1);
        p = p * p * (3 - 2 * p);
        PoseStack pose = new PoseStack();
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 14, 4)));
        pose.translate(0, -Mth.lerp(p, 2.4f, 1.3f), -Mth.lerp(p, 7.5f, 4.2f));
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(p, 28, -6)));

        float nivel = Mth.clamp((t - 35) / 120f, 0, 1);
        lote(pose, m -> sala(m, t));
        lote(pose, m -> maquinaria(m, nivel));
        jugador(mc, pose, t);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        lote(pose, m -> cristal(m, t, nivel));
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();

        RenderSystem.enableCull();
        vista.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private interface Pintor extends Consumer<BufferBuilder> {
    }

    private static Matrix4f matriz;

    private static void lote(PoseStack pose, Pintor pintor) {
        matriz = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        pintor.accept(b);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void caja(BufferBuilder b, float x, float y, float z, float X, float Y, float Z, int c) {
        Figuras.caja(b, matriz, x, y, z, X, Y, Z, c);
    }

    private static void sala(BufferBuilder b, float t) {
        caja(b, -6, -.3f, -5, 6, -.05f, 5, OSCURO);
        for (int i = -6; i <= 6; i++) {
            caja(b, i - .012f, -.05f, -5, i + .012f, -.035f, 5, 0xFF12506A);
            caja(b, -6, -.05f, i * .8f - .012f, 6, -.035f, i * .8f + .012f, 0xFF12506A);
        }
        caja(b, -6, -.3f, -5.3f, 6, 5, -5, METAL);
        // Ventanal con estrellas y ciudad de neón al fondo
        caja(b, -3.4f, 1.2f, -5, 3.4f, 3.8f, -4.98f, 0xFF03040F);
        for (int i = 0; i < 60; i++) {
            float x = ((i * 1.7f + t * .015f * (1 + i % 3)) % 6.6f) - 3.3f;
            float y = 2.1f + (i * .37f) % 1.6f;
            caja(b, x, y, -4.98f, x + .025f, y + .025f, -4.96f, 0xFFDDE8FF);
        }
        for (int i = 0; i < 16; i++) {
            float x = -3.3f + i * .41f, alto = .25f + (i * 7 % 5) * .15f;
            caja(b, x, 1.2f, -4.98f, x + .3f, 1.2f + alto, -4.95f, 0xFF17123A);
            caja(b, x + .08f, 1.2f + alto - .08f, -4.95f, x + .14f, 1.2f + alto - .04f, -4.94f, i % 2 == 0 ? CIAN : ROSA);
        }
        for (int i = -1; i <= 1; i++) caja(b, i * 1.7f - .05f, 1.2f, -4.97f, i * 1.7f + .05f, 3.8f, -4.9f, METAL);
        caja(b, -3.5f, 3.8f, -5, 3.5f, 3.9f, -4.9f, ROSA);
        caja(b, -3.5f, 1.1f, -5, 3.5f, 1.2f, -4.9f, CIAN);
        float pulso = .7f + .3f * Mth.sin(t * .2f);
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int i = 0; i < 4; i++) {
                float x = lado * 4.3f, z = -4 + i * 2;
                caja(b, x - .25f, 0, z - .25f, x + .25f, 4.5f, z + .25f, METAL);
                caja(b, x - lado * .28f - .02f, .3f, z - .04f, x - lado * .28f + .02f, 4.2f, z + .04f,
                        Figuras.tono(i % 2 == 0 ? CIAN : ROSA, pulso));
            }
            // Consolas
            caja(b, lado * 2.9f - .5f, 0, -2.2f, lado * 2.9f + .5f, .9f, -1.6f, METAL);
            for (int i = 0; i < 5; i++) {
                float h = .15f + .2f * Math.abs(Mth.sin(t * .13f + i + lado));
                float x = lado * 2.9f - .38f + i * .17f;
                caja(b, x, 1.0f, -1.9f, x + .1f, 1.0f + h, -1.88f, 0xFF39FF8A);
            }
        }
        caja(b, -.5f, 4.4f, -.5f, .5f, 6, .5f, METAL);
    }

    private static void maquinaria(BufferBuilder b, float nivel) {
        Figuras.cilindro(b, matriz, 0, 0, -.05f, .25f, 1.05f, METAL, true);
        Figuras.cilindro(b, matriz, 0, 0, .25f, .3f, .9f, CIAN, true);
        Figuras.cilindro(b, matriz, 0, 0, 2.45f, 2.75f, .95f, METAL, true);
        Figuras.cilindro(b, matriz, 0, 0, 2.4f, 2.45f, .85f, ROSA, true);
        Figuras.cilindro(b, matriz, 0, 0, 2.75f, 4.6f, .2f, OSCURO, false);
        // Dos jeringas pequeñas, una a cada lado, con el émbolo empujando
        for (int lado = -1; lado <= 1; lado += 2) {
            float s = lado;
            float embolo = 1.75f - nivel * .5f;
            tramo(b, s, .85f, 1.2f, 1.38f, .025f, 0xFFDDE8FF);            // aguja
            tramo(b, s, 1.2f, 1.28f, 1.38f, .12f, METAL);                 // boquilla
            tramo(b, s, embolo, embolo + .08f, 1.38f, .12f, METAL);       // émbolo
            tramo(b, s, embolo + .08f, embolo + .55f, 1.38f, .03f, 0xFFAAB0C0);
            tramo(b, s, embolo + .55f, embolo + .62f, 1.38f, .15f, ROSA);
            caja(b, s * 1.55f - .06f, 0, -.06f, s * 1.55f + .06f, 1.2f, .06f, METAL);
        }
    }

    /** Pieza horizontal de la jeringa entre las distancias a y b del centro. */
    private static void tramo(BufferBuilder bb, float lado, float a, float b, float y, float r, int color) {
        caja(bb, Math.min(lado * a, lado * b), y - r, -r, Math.max(lado * a, lado * b), y + r, r, color);
    }

    private static void cristal(BufferBuilder b, float t, float nivel) {
        float tope = .3f + nivel * 1.95f;
        if (nivel > 0) {
            Figuras.cilindro(b, matriz, 0, 0, .3f, tope, .74f, 0x4A00FFC8, true);
            for (int i = 0; i < 22; i++) {
                float y = .3f + ((i * .29f + t * .025f) % Math.max(.05f, tope - .3f));
                float a = i * 2.4f + t * .03f, r = .35f + (i % 4) * .09f;
                float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
                caja(b, x, y, z, x + .035f, y + .035f, z + .035f, 0xC0CFFFF5);
            }
        }
        for (int lado = -1; lado <= 1; lado += 2) {
            float s = lado, embolo = 1.75f - nivel * .5f;
            if (nivel < 1) tramo(b, s, 1.28f, embolo, 1.38f, .09f, 0xC000FFC8); // líquido en la jeringa
            tramo(b, s, 1.28f, 1.85f, 1.38f, .13f, 0x40BFE8FF);                 // cuerpo de cristal
        }
        Figuras.cilindro(b, matriz, 0, 0, .3f, 2.4f, .8f, 0x1E9FDBFF, false);
    }

    private static void jugador(Minecraft mc, PoseStack pose, float t) {
        PlayerSkin piel = mc.player.getSkin();
        boolean fina = piel.model() == PlayerSkin.Model.SLIM;
        PlayerModel<AbstractClientPlayer> modelo = new PlayerModel<>(
                mc.getEntityModels().bakeLayer(fina ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), fina);
        modelo.young = false;
        modelo.rightArm.zRot = .18f;
        modelo.leftArm.zRot = -.18f;
        modelo.head.xRot = .25f;
        modelo.hat.copyFrom(modelo.head);
        modelo.rightSleeve.copyFrom(modelo.rightArm);
        modelo.leftSleeve.copyFrom(modelo.leftArm);

        pose.pushPose();
        pose.translate(0, .42f + Mth.sin(t * .08f) * .05f, 0); // flota dentro del tubo
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(-.94f, -.94f, .94f);
        pose.translate(0, -1.501f, 0);
        Lighting.setupForEntityInInventory();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        modelo.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(piel.texture())),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        buffers.endBatch();
        Lighting.setupFor3DItems();
        pose.popPose();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
    }
}
