package com.cyber.respawn.client;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Efectos en pantalla: estática, líneas de velocidad, barras de cine y la nave. */
class PantallaCinematica extends Screen {
    private final Random azar = new Random();

    PantallaCinematica() {
        super(Component.empty());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float parcial) {
        // Sin desenfoque: queremos ver el mundo
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        int w = g.guiWidth(), h = g.guiHeight();
        float t = Cinematica.ticks + parcial;
        switch (Cinematica.fase) {
            case SUBIDA -> {
                float p = Mth.clamp((t - 30) / (Cinematica.T_SUBIDA - 30f), 0, 1);
                velocidad(g, w, h, p);
                estatica(g, w, h, .15f + p * p * .6f);
                fundido(g, w, h, (t - (Cinematica.T_SUBIDA - 10)) / 10f);
            }
            case NAVE -> {
                EscenaNave.dibujar(g, t);
                estatica(g, w, h, Math.max(.04f, 1 - t / 14f));
                g.drawString(font, "> RECONSTRUYENDO SUJETO: " + minecraft.getUser().getName(), 10, h / 10 + 6, 0xFF00E5FF);
                g.drawString(font, "> SINCRONIZACIÓN " + (int) Mth.clamp((t - 35) / 1.2f, 0, 100) + "%",
                        10, h / 10 + 18, 0xFFFF2BD6);
                fundido(g, w, h, (t - (Cinematica.T_NAVE - 8)) / 8f);
            }
            case CAIDA -> {
                boolean lista = minecraft.player != null && minecraft.player.getVehicle() != null;
                if (!lista) g.fill(0, 0, w, h, 0xFF000000);
                estatica(g, w, h, lista ? Math.max(.03f, .8f - t / 30f) : .5f);
                if (Cinematica.ticksAterrizada > 0) {
                    float destello = 1 - Cinematica.ticksAterrizada / 12f;
                    if (destello > 0) g.fill(0, 0, w, h, (int) (destello * 220) << 24 | 0xFFFFFF);
                }
            }
            default -> {
            }
        }
        g.fill(0, 0, w, h / 10, 0xFF000000);
        g.fill(0, h - h / 10, w, h, 0xFF000000);
    }

    private void estatica(GuiGraphics g, int w, int h, float fuerza) {
        for (int i = 0; i < (int) (700 * fuerza); i++) {
            int x = azar.nextInt(w), y = azar.nextInt(h), v = 90 + azar.nextInt(165);
            g.fill(x, y, x + 1 + azar.nextInt(14), y + 1 + azar.nextInt(2), 0xA0000000 | v * 0x010101);
        }
        for (int y = (int) (System.currentTimeMillis() / 40 % 4); y < h; y += 4) {
            g.fill(0, y, w, y + 1, (int) (fuerza * 70) << 24);
        }
        if (azar.nextFloat() < fuerza * .5f) {
            int y = azar.nextInt(h);
            g.fill(0, y, w, y + 3 + azar.nextInt(8), azar.nextBoolean() ? 0x5000E5FF : 0x50FF2BD6);
        }
    }

    private void velocidad(GuiGraphics g, int w, int h, float p) {
        int radio = (int) Math.hypot(w, h) / 2;
        for (int i = 0; i < (int) (70 * p); i++) {
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 2f, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(azar.nextFloat() * 360));
            int inicio = radio / 3 + azar.nextInt(radio / 2 + 1);
            g.fill(inicio, 0, inicio + 20 + (int) (p * 80), 1, 0x60FFFFFF);
            g.pose().popPose();
        }
    }

    private void fundido(GuiGraphics g, int w, int h, float a) {
        if (a > 0) g.fill(0, 0, w, h, (int) (Math.min(1, a) * 255) << 24);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
