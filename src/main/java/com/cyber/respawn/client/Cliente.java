package com.cyber.respawn.client;

import com.cyber.respawn.CapsulaEntity;
import com.cyber.respawn.CyberRespawn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CyberRespawn.ID, dist = Dist.CLIENT)
public class Cliente {
    public Cliente(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(CyberRespawn.CAPSULA.get(), CapsulaRenderer::new));

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> Cinematica.tick());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) ->
                Cinematica.moverCamara(e.getPartialTick().getGameTimeDeltaPartialTick(true)));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> Cinematica.terminar());

        // La pantalla de muerte se cambia por la cinemática (en hardcore se respeta la original)
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (Cinematica.activa()) {
                if (e.getNewScreen() instanceof DeathScreen || e.getNewScreen() instanceof ReceivingLevelScreen) {
                    e.setCanceled(true);
                }
            } else if (e.getNewScreen() instanceof DeathScreen && mc.player != null && mc.level != null
                    && !mc.level.getLevelData().isHardcore()) {
                Cinematica.iniciar();
                e.setNewScreen(new PantallaCinematica());
            }
        });

        // El jugador no se dibuja mientras va dentro de la cápsula en el aire
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> {
            if (e.getEntity().getVehicle() instanceof CapsulaEntity c && !c.aterrizada()) e.setCanceled(true);
        });

        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            double t = Cinematica.ticks + e.getPartialTick();
            float fuerza = 0;
            if (Cinematica.fase == Cinematica.Fase.SUBIDA) {
                fuerza = (float) (t / Cinematica.T_SUBIDA) * 4f;
            } else if (Cinematica.ticksAterrizada > 0 && Cinematica.activa()) {
                fuerza = Math.max(0, 6f - Cinematica.ticksAterrizada * .4f);
            }
            e.setRoll(e.getRoll() + (float) Math.sin(t * 2.7) * fuerza);
        });

        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (Cinematica.fase == Cinematica.Fase.SUBIDA) {
                double p = Math.min(1, (Cinematica.ticks + e.getPartialTick()) / Cinematica.T_SUBIDA);
                e.setFOV(e.getFOV() + 30 * p * p);
            }
        });
    }
}
