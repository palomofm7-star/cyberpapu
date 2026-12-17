package com.cyber.respawn;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CyberRespawn.ID)
public class CyberRespawn {
    public static final String ID = "cyberrespawn";

    private static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SONIDOS = DeferredRegister.create(Registries.SOUND_EVENT, ID);

    public static final DeferredHolder<EntityType<?>, EntityType<CapsulaEntity>> CAPSULA = ENTIDADES.register("capsula",
            () -> EntityType.Builder.<CapsulaEntity>of(CapsulaEntity::new, MobCategory.MISC)
                    .sized(1.6f, 2.6f).clientTrackingRange(16).updateInterval(20).fireImmune().build("capsula"));

    public static final DeferredHolder<SoundEvent, SoundEvent> ESTATICA = sonido("estatica");
    public static final DeferredHolder<SoundEvent, SoundEvent> NAVE = sonido("nave");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAIDA = sonido("caida");
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACTO = sonido("impacto");

    /** Radio en bloques alrededor del punto de reaparición donde puede caer la cápsula. */
    public static final ModConfigSpec.IntValue RADIO;
    private static final ModConfigSpec CONFIG;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        RADIO = b.comment("0 = cae en tu cama o en el spawn. Mayor que 0 = cae en un punto aleatorio cercano.")
                .defineInRange("radio_dispersion", 0, 0, 200);
        CONFIG = b.build();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sonido(String nombre) {
        return SONIDOS.register(nombre, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(ID, nombre)));
    }

    /** El cliente avisa que terminó la escena de la nave. */
    public record PedirCapsula() implements CustomPacketPayload {
        public static final Type<PedirCapsula> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "pedir_capsula"));
        public static final StreamCodec<ByteBuf, PedirCapsula> CODEC = StreamCodec.unit(new PedirCapsula());

        @Override
        public Type<PedirCapsula> type() {
            return TYPE;
        }
    }

    public CyberRespawn(IEventBus bus, ModContainer contenedor) {
        ENTIDADES.register(bus);
        SONIDOS.register(bus);
        contenedor.registerConfig(ModConfig.Type.SERVER, CONFIG);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(
                PedirCapsula.TYPE, PedirCapsula.CODEC,
                (paquete, ctx) -> ctx.enqueueWork(() -> Servidor.soltarCapsula(ctx.player()))));
        NeoForge.EVENT_BUS.register(Servidor.class);
    }
}
