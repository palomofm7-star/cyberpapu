package com.cyber.respawn.client;

import com.cyber.respawn.CapsulaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

class CapsulaRenderer extends EntityRenderer<CapsulaEntity> {
    CapsulaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(CapsulaEntity e, float yaw, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        int metal = 0xFF353B55, cian = 0xFF00E5FF, rosa = 0xFFFF2BD6;
        Figuras.cilindro(v, m, 0, 0, 0f, .25f, .7f, metal, true);
        Figuras.cilindro(v, m, 0, 0, .25f, .33f, .82f, cian, true);
        Figuras.cilindro(v, m, 0, 0, 2.3f, 2.38f, .82f, rosa, true);
        Figuras.cilindro(v, m, 0, 0, 2.38f, 2.65f, .72f, metal, true);
        Figuras.cilindro(v, m, 0, 0, 2.65f, 2.9f, .4f, metal, true);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                Figuras.caja(v, m, sx * .55f - .07f, .3f, sz * .55f - .07f, sx * .55f + .07f, 2.35f, sz * .55f + .07f, metal);
            }
        }
        // Al aterrizar, el cristal se abre
        if (!e.aterrizada()) Figuras.cilindro(v, m, 0, 0, .33f, 2.3f, .72f, 0x309FDBFF, false);
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(CapsulaEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
