package com.cyber.respawn.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** Cajas y cilindros de color plano con sombreado falso. */
final class Figuras {
    static int tono(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return (c & 0xFF000000) | r << 16 | g << 8 | b;
    }

    static void quad(VertexConsumer v, Matrix4f m, int c,
                     float x1, float y1, float z1, float x2, float y2, float z2,
                     float x3, float y3, float z3, float x4, float y4, float z4) {
        v.addVertex(m, x1, y1, z1).setColor(c);
        v.addVertex(m, x2, y2, z2).setColor(c);
        v.addVertex(m, x3, y3, z3).setColor(c);
        v.addVertex(m, x4, y4, z4).setColor(c);
    }

    static void caja(VertexConsumer v, Matrix4f m, float x, float y, float z, float X, float Y, float Z, int c) {
        quad(v, m, c, x, y, Z, X, y, Z, X, Y, Z, x, Y, Z);
        quad(v, m, tono(c, .5f), X, y, z, x, y, z, x, Y, z, X, Y, z);
        quad(v, m, tono(c, .7f), x, y, z, x, y, Z, x, Y, Z, x, Y, z);
        quad(v, m, tono(c, .8f), X, y, Z, X, y, z, X, Y, z, X, Y, Z);
        quad(v, m, tono(c, 1.2f), x, Y, Z, X, Y, Z, X, Y, z, x, Y, z);
        quad(v, m, tono(c, .4f), x, y, z, X, y, z, X, y, Z, x, y, Z);
    }

    static void cilindro(VertexConsumer v, Matrix4f m, float cx, float cz, float y, float Y, float r, int c, boolean tapas) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
            float x1 = cx + (float) Math.cos(a) * r, z1 = cz + (float) Math.sin(a) * r;
            float x2 = cx + (float) Math.cos(b) * r, z2 = cz + (float) Math.sin(b) * r;
            int lado = tono(c, .7f + .4f * (float) Math.abs(Math.sin(a)));
            quad(v, m, lado, x1, y, z1, x2, y, z2, x2, Y, z2, x1, Y, z1);
            if (tapas) {
                quad(v, m, tono(c, 1.2f), cx, Y, cz, x1, Y, z1, x2, Y, z2, cx, Y, cz);
                quad(v, m, tono(c, .5f), cx, y, cz, x2, y, z2, x1, y, z1, cx, y, cz);
            }
        }
    }
}
