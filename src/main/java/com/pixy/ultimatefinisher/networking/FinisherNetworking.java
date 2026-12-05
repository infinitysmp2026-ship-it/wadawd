package com.pixy.ultimatefinisher.networking;

import com.pixy.ultimatefinisher.UltimateFinisher;
import com.pixy.ultimatefinisher.ability.FinisherManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class FinisherNetworking {
    public static final byte START = 0, TELEPORT = 1, IMPACT = 2, END = 3, CANCEL = 4;

    /** C2S: "I pressed the key". Carries NO target and NO damage data; the server decides everything. */
    public record ActivatePayload() implements CustomPacketPayload {
        public static final ActivatePayload INSTANCE = new ActivatePayload();
        public static final Type<ActivatePayload> TYPE = new Type<>(UltimateFinisher.id("activate"));
        public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ActivatePayload> CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** S2C: animation/cosmetic state. Particles and sounds are NOT sent here; vanilla particle/sound packets carry them. */
    public record StatePayload(byte action, int attackerId, int targetId, int duration, boolean lethal) implements CustomPacketPayload {
        public static final Type<StatePayload> TYPE = new Type<>(UltimateFinisher.id("state"));
        public static final StreamCodec<io.netty.buffer.ByteBuf, StatePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, StatePayload::action,
                ByteBufCodecs.VAR_INT, StatePayload::attackerId,
                ByteBufCodecs.VAR_INT, StatePayload::targetId,
                ByteBufCodecs.VAR_INT, StatePayload::duration,
                ByteBufCodecs.BOOL, StatePayload::lethal,
                StatePayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private FinisherNetworking() {}

    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(ActivatePayload.TYPE, ActivatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StatePayload.TYPE, StatePayload.CODEC);
    }

    public static void registerServerReceivers() {
        // Fabric runs receivers on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(ActivatePayload.TYPE,
                (payload, context) -> FinisherManager.request(context.player()));
    }

    public static void broadcast(ServerLevel level, Entity center, StatePayload payload) {
        for (ServerPlayer p : PlayerLookup.around(level, center.position(), 96.0)) {
            ServerPlayNetworking.send(p, payload);
        }
    }
}
