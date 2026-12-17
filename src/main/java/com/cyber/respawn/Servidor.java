package com.cyber.respawn;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class Servidor {
    /** Jugadores protegidos mientras ven la escena y ticks máximos de espera. */
    private static final Map<UUID, Integer> PENDIENTES = new HashMap<>();

    @SubscribeEvent
    public static void alReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (!e.isEndConquered() && e.getEntity() instanceof ServerPlayer p && !p.isSpectator()
                && !p.serverLevel().getLevelData().isHardcore()
                && !p.serverLevel().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)) {
            PENDIENTES.put(p.getUUID(), 600);
        }
    }

    public static void soltarCapsula(Player jugador) {
        if (!(jugador instanceof ServerPlayer p) || PENDIENTES.remove(p.getUUID()) == null || !p.isAlive()) return;
        ServerLevel nivel = p.serverLevel();
        Vec3 destino = p.position();
        int radio = CyberRespawn.RADIO.get();
        if (radio > 0 && !nivel.dimensionType().hasCeiling()) {
            int x = p.getBlockX() + p.getRandom().nextInt(radio * 2 + 1) - radio;
            int z = p.getBlockZ() + p.getRandom().nextInt(radio * 2 + 1) - radio;
            nivel.getChunk(x >> 4, z >> 4);
            int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > nivel.getMinBuildHeight()) destino = new Vec3(x + 0.5, y, z + 0.5);
        }
        double altura = nivel.dimensionType().hasCeiling() ? 10 : 110;

        p.stopRiding();
        p.teleportTo(destino.x, destino.y, destino.z);
        CapsulaEntity capsula = new CapsulaEntity(CyberRespawn.CAPSULA.get(), nivel);
        capsula.preparar(destino, altura);
        nivel.addFreshEntity(capsula);
        p.startRiding(capsula, true);
    }

    @SubscribeEvent
    public static void cadaTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            PENDIENTES.computeIfPresent(p.getUUID(), (id, t) -> t > 1 ? t - 1 : null);
        }
    }

    @SubscribeEvent
    public static void alRecibirDano(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p
                && (PENDIENTES.containsKey(p.getUUID()) || p.getVehicle() instanceof CapsulaEntity)) {
            e.setCanceled(true);
        }
    }

    /** No se puede salir de la cápsula con shift mientras está cayendo. */
    @SubscribeEvent
    public static void alDesmontar(EntityMountEvent e) {
        if (e.isDismounting() && !e.getLevel().isClientSide()
                && e.getEntityBeingMounted() instanceof CapsulaEntity c && c.bloqueada() && !c.isRemoved()
                && e.getEntityMounting().isAlive()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        PENDIENTES.remove(e.getEntity().getUUID());
        if (e.getEntity().getVehicle() instanceof CapsulaEntity c) {
            Vec3 destino = c.destino();
            c.soltar();
            c.discard();
            e.getEntity().setPos(destino.x, destino.y, destino.z);
        }
    }
}
