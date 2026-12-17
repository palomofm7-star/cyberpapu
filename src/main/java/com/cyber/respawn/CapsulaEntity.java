package com.cyber.respawn;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CapsulaEntity extends Entity {
    public static final int DURACION_CAIDA = 90;
    private static final EntityDataAccessor<Float> SUELO =
            SynchedEntityData.defineId(CapsulaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ALTURA =
            SynchedEntityData.defineId(CapsulaEntity.class, EntityDataSerializers.FLOAT);

    private int edad;
    private boolean liberada;

    public CapsulaEntity(EntityType<? extends CapsulaEntity> tipo, Level nivel) {
        super(tipo, nivel);
        noPhysics = true;
    }

    public void preparar(Vec3 destino, double altura) {
        entityData.set(SUELO, (float) destino.y);
        entityData.set(ALTURA, (float) altura);
        setPos(destino.x, destino.y + altura, destino.z);
    }

    public boolean aterrizada() {
        return edad >= DURACION_CAIDA;
    }

    public boolean bloqueada() {
        return !liberada;
    }

    public void soltar() {
        liberada = true;
        ejectPassengers();
    }

    public Vec3 destino() {
        return new Vec3(getX(), entityData.get(SUELO), getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SUELO, 0f);
        b.define(ALTURA, 0f);
    }

    @Override
    public void tick() {
        super.tick();
        edad++;
        double suelo = entityData.get(SUELO);
        double p = Math.min(1.0, edad / (double) DURACION_CAIDA);
        // Cae acelerando; cliente y servidor calculan lo mismo para que se vea fluido.
        if (entityData.get(ALTURA) > 0) {
            setPos(getX(), suelo + entityData.get(ALTURA) * (1 - p * p), getZ());
        }
        if (level().isClientSide) {
            if (!aterrizada()) {
                for (int i = 0; i < 6; i++) {
                    level().addParticle(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                            getX() + (random.nextDouble() - .5), getY() + 2.8, getZ() + (random.nextDouble() - .5),
                            0, 0.1, 0);
                }
            }
            return;
        }
        ServerLevel nivel = (ServerLevel) level();
        if (edad == DURACION_CAIDA) {
            nivel.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + .5, getZ(), 6, 1.2, .3, 1.2, 0);
            nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + .2, getZ(), 60, 1.5, .1, 1.5, .03);
            nivel.playSound(null, getX(), getY(), getZ(), CyberRespawn.IMPACTO.get(), SoundSource.PLAYERS, 3f, 1f);
        }
        if (edad == DURACION_CAIDA + 40) {
            soltar();
        }
        if (edad > DURACION_CAIDA + 160) {
            discard();
        }
    }

    @Override
    protected void positionRider(Entity pasajero, MoveFunction mover) {
        if (hasPassenger(pasajero)) mover.accept(pasajero, getX(), getY() + 0.2, getZ());
    }

    /** Al salir, el jugador queda donde cayó la cápsula y no encima de ella. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity pasajero) {
        return new Vec3(getX(), getY() + 0.1, getZ());
    }

    /** El cliente calcula su propia caída; ignoramos las correcciones del servidor. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int pasos) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
