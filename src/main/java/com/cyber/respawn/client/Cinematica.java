package com.cyber.respawn.client;

import com.cyber.respawn.CapsulaEntity;
import com.cyber.respawn.CyberRespawn;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Estado de la cinemática en el cliente. */
final class Cinematica {
    enum Fase { NADA, SUBIDA, NAVE, CAIDA }

    static final int T_SUBIDA = 115, T_NAVE = 180;

    static Fase fase = Fase.NADA;
    static int ticks;
    static int ticksAterrizada;
    private static Vec3 cuerpo = Vec3.ZERO;
    private static Marker camara;
    private static SoundInstance sonido;
    private static boolean hudOculto;
    private static CameraType vistaPrevia;
    private static boolean montado;

    static boolean activa() {
        return fase != Fase.NADA;
    }

    static void iniciar() {
        Minecraft mc = Minecraft.getInstance();
        cuerpo = mc.player.position();
        hudOculto = mc.options.hideGui;
        vistaPrevia = mc.options.getCameraType();
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        cambiar(Fase.SUBIDA, CyberRespawn.ESTATICA.get());
    }

    private static void cambiar(Fase nueva, SoundEvent nuevoSonido) {
        Minecraft mc = Minecraft.getInstance();
        if (sonido != null) mc.getSoundManager().stop(sonido);
        fase = nueva;
        ticks = 0;
        sonido = SimpleSoundInstance.forUI(nuevoSonido, 1f, 1f);
        mc.getSoundManager().play(sonido);
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!activa()) return;
        if (mc.player == null || mc.level == null) {
            terminar();
            return;
        }
        if (!(mc.screen instanceof PantallaCinematica)) mc.setScreen(new PantallaCinematica());
        ticks++;
        if (fase == Fase.SUBIDA && ticks >= T_SUBIDA) {
            quitarCamara();
            cambiar(Fase.NAVE, CyberRespawn.NAVE.get());
            mc.player.respawn();
        } else if (fase == Fase.NAVE && ticks >= T_NAVE && !mc.player.isDeadOrDying()) {
            montado = false;
            ticksAterrizada = 0;
            cambiar(Fase.CAIDA, CyberRespawn.CAIDA.get());
            PacketDistributor.sendToServer(new CyberRespawn.PedirCapsula());
        } else if (fase == Fase.NAVE && ticks > T_NAVE + 200) {
            terminar(); // el servidor nunca respondió
        } else if (fase == Fase.CAIDA) {
            if (mc.player.getVehicle() instanceof CapsulaEntity c) {
                montado = true;
                if (c.aterrizada()) {
                    if (ticksAterrizada++ == 0) mc.getSoundManager().stop(sonido);
                }
            } else if (montado || ticks > 200) {
                terminar();
            }
        }
    }

    /** Se llama en cada fotograma para que la cámara se mueva suave. */
    static void moverCamara(float parcial) {
        Minecraft mc = Minecraft.getInstance();
        if (!activa() || mc.level == null || mc.player == null) return;
        float t = ticks + parcial;
        if (fase == Fase.SUBIDA) {
            double objetivo = Math.max(260, cuerpo.y + 120);
            float p = Mth.clamp((t - 30) / (T_SUBIDA - 30f), 0, 1);
            double y = cuerpo.y + 3.5 + (objetivo - cuerpo.y - 3.5) * p * p * p;
            double temblor = .04 + p * .15;
            Vec3 pos = new Vec3(cuerpo.x + Math.sin(t * 2.3) * temblor, y, cuerpo.z + 1.2 + Math.cos(t * 3.1) * temblor);
            mirar(pos, cuerpo.add(0, .2, 0));
        } else if (fase == Fase.CAIDA && mc.player.getVehicle() instanceof CapsulaEntity c) {
            Vec3 centro = c.getPosition(parcial).add(0, 1.2, 0);
            double a = t * .025 + .7;
            Vec3 pos = centro.add(Math.sin(a) * 8, c.aterrizada() ? 3 : 6, Math.cos(a) * 8);
            // Evita que la cámara quede dentro de paredes o del suelo
            HitResult choque = mc.level.clip(new ClipContext(centro, pos,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (choque.getType() != HitResult.Type.MISS) {
                pos = centro.lerp(choque.getLocation(), .85);
            }
            mirar(pos, centro);
        }
    }

    private static void mirar(Vec3 pos, Vec3 objetivo) {
        Minecraft mc = Minecraft.getInstance();
        if (camara == null || camara.level() != mc.level) camara = new Marker(EntityType.MARKER, mc.level);
        Vec3 d = objetivo.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camara.setPos(pos);
        camara.xo = camara.xOld = pos.x;
        camara.yo = camara.yOld = pos.y;
        camara.zo = camara.zOld = pos.z;
        camara.setYRot(yaw);
        camara.setXRot(Math.min(pitch, 89f));
        camara.yRotO = camara.getYRot();
        camara.xRotO = camara.getXRot();
        if (mc.getCameraEntity() != camara) mc.setCameraEntity(camara);
    }

    private static void quitarCamara() {
        Minecraft mc = Minecraft.getInstance();
        if (camara != null && mc.player != null) mc.setCameraEntity(mc.player);
        camara = null;
    }

    static void terminar() {
        if (!activa()) return;
        Minecraft mc = Minecraft.getInstance();
        fase = Fase.NADA;
        quitarCamara();
        if (sonido != null) mc.getSoundManager().stop(sonido);
        mc.options.hideGui = hudOculto;
        mc.options.setCameraType(vistaPrevia);
        if (mc.screen instanceof PantallaCinematica) mc.setScreen(null);
    }
}
