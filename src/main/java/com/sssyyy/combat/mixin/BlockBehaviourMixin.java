package com.sssyyy.combat.mixin;

import com.sssyyy.combat.CombatValues;
import com.sssyyy.combat.data.CombatAttachments;
import com.sssyyy.combat.data.CombatClientCache;
import com.sssyyy.combat.skill.CombatSkill;
import com.sssyyy.combat.skill.SkillEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 参考 GokiSkills 的做法:直接修改 BlockBehaviour#getDestroyProgress 的返回值。
 * 该方法同时被客户端(破坏进度模拟)与服务端(破坏判定)使用,
 * 因此在这里应用"挖掘"技能倍率,两端一致,挖掘时间才会真正变化。
 * 体力不足10时倍率为0(无法挖掘)。
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {
    @Inject(
            method = "getDestroyProgress(Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/level/BlockGetter;"
                    + "Lnet/minecraft/core/BlockPos;)F",
            at = @At("RETURN"),
            cancellable = true
    )
    private void sssyyy$applyMiningSkill(BlockState state, Player player, BlockGetter level, BlockPos pos,
                                         CallbackInfoReturnable<Float> cir) {
        float multiplier;
        if (player instanceof ServerPlayer serverPlayer) {
            var data = serverPlayer.getData(CombatAttachments.PLAYER_COMBAT);
            multiplier = SkillEffects.miningSpeed(data.getLevel(CombatSkill.MINING));
            if (data.getStamina() < CombatValues.ACTION_MIN_STAMINA) {
                multiplier = 0.0F;
            }
        } else {
            multiplier = SkillEffects.miningSpeed(CombatClientCache.levels[CombatSkill.MINING.ordinal()]);
            if (CombatClientCache.stamina < CombatValues.ACTION_MIN_STAMINA) {
                multiplier = 0.0F;
            }
        }
        cir.setReturnValue(cir.getReturnValue() * multiplier);
    }
}
