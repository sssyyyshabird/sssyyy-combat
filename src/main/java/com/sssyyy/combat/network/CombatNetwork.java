package com.sssyyy.combat.network;

import com.sssyyy.combat.CombatModifiers;
import com.sssyyy.combat.CombatValues;
import com.sssyyy.combat.data.CombatAttachments;
import com.sssyyy.combat.data.CombatClientCache;
import com.sssyyy.combat.data.CombatData;
import com.sssyyy.combat.skill.CombatSkill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class CombatNetwork {
    private CombatNetwork() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(CombatPayloads.SkillActionPayload.TYPE,
                        CombatPayloads.SkillActionPayload.STREAM_CODEC,
                        CombatNetwork::handleSkillAction)
                .playToServer(CombatPayloads.HeavyStrikePayload.TYPE,
                        CombatPayloads.HeavyStrikePayload.STREAM_CODEC,
                        CombatNetwork::handleHeavyStrike)
                .playToClient(CombatPayloads.CombatDataPayload.TYPE,
                        CombatPayloads.CombatDataPayload.STREAM_CODEC,
                        CombatNetwork::handleCombatData);
    }

    /** 技能升级/降级:消耗或返还1级经验 */
    public static void applySkillAction(ServerPlayer player, byte skillId, boolean upgrade) {
        CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
        CombatSkill skill = CombatSkill.byId(skillId);
        int level = data.getLevel(skill);

        if (upgrade) {
            if (level >= skill.getMaxLevel()) { return; }
            if (player.experienceLevel < 1) { return; }
            player.giveExperienceLevels(-1);
            data.setLevel(skill, level + 1);
        } else {
            if (level <= 0) { return; }
            data.setLevel(skill, level - 1);
            player.giveExperienceLevels(1);
        }

        CombatModifiers.apply(player, data);
        sync(player, data);
    }

    /** 同步体力、气势、技能等级给指定玩家 */
    public static void sync(ServerPlayer player, CombatData data) {
        data.setLastSyncedStamina(data.getStamina());
        data.setLastSyncedMomentum(data.getMomentum());
        int[] levels = data.getLevels();
        byte[] levelsBytes = new byte[levels.length];
        for (int i = 0; i < levelsBytes.length; i++) {
            levelsBytes[i] = (byte) levels[i];
        }
        player.connection.send(new ClientboundCustomPayloadPacket(
                new CombatPayloads.CombatDataPayload(data.getStamina(), data.getMaxStamina(),
                        (byte) data.getMomentum(), levelsBytes)));
    }

    /** 重击伤害倍率:气势刚过阈值=2倍,满值=4倍 */
    public static float heavyDamageMultiplier(int momentum) {
        float span = CombatValues.MOMENTUM_MAX - CombatValues.MOMENTUM_HEAVY_THRESHOLD;
        float t = Math.max(0.0F, Math.min(1.0F, (momentum - CombatValues.MOMENTUM_HEAVY_THRESHOLD) / span));
        return CombatValues.HEAVY_DAMAGE_MIN + (CombatValues.HEAVY_DAMAGE_MAX - CombatValues.HEAVY_DAMAGE_MIN) * t;
    }

    /** 发动重击:武装"下一次近战命中",命中时按气势倍率提高伤害。
     *  攻击动作本身由客户端模拟原版攻击键完成(动作优化模组会播放武器攻击动画)。 */
    public static void tryStartHeavyStrike(ServerPlayer player) {
        CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
        if (data.isPendingHeavyStrike()) { return; }
        if (data.getMomentum() <= CombatValues.MOMENTUM_HEAVY_THRESHOLD) { return; }
        // 需主手持武器/工具(攻击力高于空手基础值即视为持械)
        if (player.getMainHandItem().isEmpty() || player.getAttributeValue(Attributes.ATTACK_DAMAGE) <= 1.0D) { return; }

        data.setPendingHeavyStrike(true);
        data.setPendingHeavyTicks(0);
        data.setPendingHeavyMultiplier(heavyDamageMultiplier(data.getMomentum()));
        data.setHeavyHitTick(-1);
    }

    /** 重击命中结算(伤害事件中首个命中目标调用):
     *  清零体力与气势、开启恢复期,并播放命中反馈。
     *  倍率保留到本tick结束,同一次挥击(横扫/连击)的其余目标同样享受加成。 */
    public static void onHeavyStrikeHit(ServerPlayer player, CombatData data, LivingEntity target) {
        data.setPendingHeavyStrike(false);
        data.setHeavyHitTick(player.tickCount); // 同一次挥击(同tick)的其余目标仍享受倍率
        data.setLastMomentumTick(player.tickCount); // 重击命中不再返还气势
        // 恢复期:期间无视低体力对普通攻击/拉弓的限制
        data.setHeavyRecoveryUntilTick(player.tickCount + CombatValues.HEAVY_RECOVERY_TICKS);

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    40, 0.6D, 0.6D, 0.6D, 0.2D);
            serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    15, 0.5D, 0.5D, 0.5D, 0.2D);
        }
        player.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                SoundSource.PLAYERS, 1.2F, 0.75F);

        data.setStamina(0.0F);
        data.setMomentum(0);
        sync(player, data);
    }

    private static void handleSkillAction(CombatPayloads.SkillActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            applySkillAction(player, payload.skillId(), payload.upgrade());
        }
    }

    private static void handleHeavyStrike(CombatPayloads.HeavyStrikePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            tryStartHeavyStrike(player);
        }
    }

    private static void handleCombatData(CombatPayloads.CombatDataPayload payload, IPayloadContext context) {
        CombatClientCache.apply(payload);
    }
}