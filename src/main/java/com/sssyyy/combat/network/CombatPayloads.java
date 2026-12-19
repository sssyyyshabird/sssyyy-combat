package com.sssyyy.combat.network;

import com.sssyyy.combat.SssyyyCombat;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class CombatPayloads {
    private CombatPayloads() {}

    /** 客户端 -> 服务端:技能升级/降级请求 */
    public record SkillActionPayload(byte skillId, boolean upgrade) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SkillActionPayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "skill_action"));
        public static final StreamCodec<ByteBuf, SkillActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, SkillActionPayload::skillId,
                ByteBufCodecs.BOOL, SkillActionPayload::upgrade,
                SkillActionPayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 客户端 -> 服务端:发动重击(无字段) */
    public record HeavyStrikePayload() implements CustomPacketPayload {
        public static final HeavyStrikePayload INSTANCE = new HeavyStrikePayload();
        public static final CustomPacketPayload.Type<HeavyStrikePayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "heavy_strike"));
        public static final StreamCodec<ByteBuf, HeavyStrikePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 服务端 -> 客户端:体力、气势与技能等级同步 */
    public record CombatDataPayload(float stamina, float maxStamina, byte momentum, byte[] levels)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<CombatDataPayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "combat_data"));
        public static final StreamCodec<ByteBuf, CombatDataPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, CombatDataPayload::stamina,
                ByteBufCodecs.FLOAT, CombatDataPayload::maxStamina,
                ByteBufCodecs.BYTE, CombatDataPayload::momentum,
                ByteBufCodecs.BYTE_ARRAY, CombatDataPayload::levels,
                CombatDataPayload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}