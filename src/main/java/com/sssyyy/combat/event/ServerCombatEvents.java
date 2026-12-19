package com.sssyyy.combat.event;

import com.mojang.logging.LogUtils;
import com.sssyyy.combat.CombatModifiers;
import com.sssyyy.combat.CombatValues;
import com.sssyyy.combat.SssyyyCombat;
import com.sssyyy.combat.data.CombatAttachments;
import com.sssyyy.combat.data.CombatData;
import com.sssyyy.combat.network.CombatNetwork;
import com.sssyyy.combat.skill.CombatSkill;
import com.sssyyy.combat.skill.SkillEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;

/**
 * 服务端游戏规则事件:体力消耗/回复、挖掘、攻击、弓法、属性应用。
 * 由 SssyyyCombat 在模组构造函数中显式注册到游戏事件总线(不依赖注解自动扫描)。
 */
public class ServerCombatEvents {
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final float TICK_DELTA = 1.0F / 20.0F;
    private static final double MOVING_EPS = 1.0E-6;

    private ServerCombatEvents() {}

    /** 每tick处理体力消耗与回复(仅在服务端、生存模式下) */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tickHeavyStrike(player);
        }
        if (!(event.getEntity() instanceof ServerPlayer p2) || p2.isCreative() || p2.isSpectator()) {
            return;
        }
        var player = p2;
        CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
        float max = data.getMaxStamina();
        float stamina = data.getStamina();

        if (data.isMining(player.tickCount)) {
            // 挖掘中:体力不消耗;低于动作阈值(10)时缓慢回复,
            // 避免体力耗尽后挖掘倍率恒为0、体力又永不回复造成的"永久无法挖掘"死锁。
            if (stamina < CombatValues.ACTION_MIN_STAMINA) {
                stamina += CombatValues.STAMINA_IDLE_REGEN * TICK_DELTA;
            }
        } else if (player.isSprinting()) {
            if (stamina < CombatValues.SPRINT_MIN_STAMINA) {
                player.setSprinting(false); // 体力不足20,强制停止疾跑
                stamina += CombatValues.STAMINA_IDLE_REGEN * TICK_DELTA;
            } else {
                stamina -= CombatValues.STAMINA_SPRINT_COST * TICK_DELTA;
            }
        } else if (isMoving(player)) {
            stamina += CombatValues.STAMINA_WALK_REGEN * TICK_DELTA;
        } else {
            stamina += CombatValues.STAMINA_IDLE_REGEN * TICK_DELTA;
        }

        stamina = Math.max(0.0F, Math.min(max, stamina));
        data.setStamina(stamina);

        // 体力不足10:不能拉弓/使用弩
        if (stamina < CombatValues.ACTION_MIN_STAMINA && player.isUsingItem()) {
            var useItem = player.getUseItem();
            if (useItem.is(Items.BOW) || useItem.is(Items.CROSSBOW)) {
                player.stopUsingItem();
            }
        }

        // 体力变化时同步给客户端(用于经验条显示)
        if (Math.abs(stamina - data.getLastSyncedStamina()) >= 0.05F) {
            CombatNetwork.sync(player, data);
        }
    }

    /** 重击状态tick:武装超时解除 + 命中后的同tick收尾 */
    private static void tickHeavyStrike(ServerPlayer player) {
        CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
        if (data.isPendingHeavyStrike()) {
            data.setPendingHeavyTicks(data.getPendingHeavyTicks() + 1);
            if (data.getPendingHeavyTicks() > CombatValues.HEAVY_PENDING_TIMEOUT_TICKS) {
                // 一直未命中:解除武装,不消耗体力与气势
                data.setPendingHeavyStrike(false);
                data.setPendingHeavyMultiplier(1.0F);
            }
        } else if (data.getHeavyHitTick() >= 0 && player.tickCount > data.getHeavyHitTick()) {
            // 上次重击挥击的全部目标(同tick横扫/连击)已结算完毕,清掉残留倍率
            data.setHeavyHitTick(-1);
            data.setPendingHeavyMultiplier(1.0F);
        }
    }

    /** 玩家进入世界:应用属性修饰符并同步数据(覆盖登录、重生、跨维度) */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof ServerPlayer player) {
            CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
            float max = data.getMaxStamina();
            if (data.getStamina() > max) {
                data.setStamina(max);
            }
            if (data.getStamina() < 0.0F) {
                data.setStamina(0.0F);
            }
            CombatModifiers.apply(player, data);
            CombatNetwork.sync(player, data);
        } else if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer owner) {
            // 弓法:提高玩家射出的弹射物精度(速度方向向瞄准方向收敛)
            float spread = SkillEffects.spreadMultiplier(
                    owner.getData(CombatAttachments.PLAYER_COMBAT).getLevel(CombatSkill.BOW));
            if (spread < 0.999F) {
                Vec3 velocity = arrow.getDeltaMovement();
                if (velocity.lengthSqr() > 1.0E-6) {
                    Vec3 ideal = owner.getLookAngle();
                    Vec3 blended = ideal.scale(1.0F - spread).add(velocity.normalize().scale(spread)).normalize();
                    arrow.setDeltaMovement(blended.scale(velocity.length()));
                }
            }
        }
    }

    /** 死亡重生后保留体力与技能(武器:copyOnDeath + 显式复制) */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getEntity().setData(CombatAttachments.PLAYER_COMBAT,
                event.getOriginal().getData(CombatAttachments.PLAYER_COMBAT).copy());
    }

    /** 体力不足10:不能攻击(重击武装期间与重击后的恢复期除外) */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
            boolean recovery = player.tickCount < data.getHeavyRecoveryUntilTick();
            if (!recovery && !data.isPendingHeavyStrike()
                    && data.getStamina() < CombatValues.ACTION_MIN_STAMINA) {
                event.setCanceled(true);
            }
        }
    }

    /** 挖掘:仅记录挖掘状态(体力不回复不消耗的依据)。
     * 挖掘速度倍率与体力<10禁止挖掘,统一由 BlockBehaviourMixin 处理(客户端+服务端同时生效)。 */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getData(CombatAttachments.PLAYER_COMBAT).setLastMiningTick(player.tickCount);
        }
    }

    /** 体力不足10:不能释放弓箭(弩)(重击命中后的恢复期除外) */
    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatData data = player.getData(CombatAttachments.PLAYER_COMBAT);
            boolean recovery = player.tickCount < data.getHeavyRecoveryUntilTick();
            if (!recovery && data.getStamina() < CombatValues.ACTION_MIN_STAMINA) {
                event.setCanceled(true);
            }
        }
    }

    /** 重击加成 + 高血量生物暴击 + 弓法倍率 + 近战气势获取 */
    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        LivingEntity target = event.getEntity();
        CombatData data = attacker.getData(CombatAttachments.PLAYER_COMBAT);
        boolean meleeHit = direct == attacker; // 直接近战命中(非弹射物)

        // 1) 重击:武装状态下的首次近战命中,伤害按气势倍率加成;
        //    首个目标结算时清零体力与气势并进入恢复期,
        //    同一次挥击(同tick横扫/连击)的其余目标同样享受倍率
        if (meleeHit && (data.isPendingHeavyStrike() || data.getHeavyHitTick() == attacker.tickCount)) {
            event.setAmount(event.getAmount() * data.getPendingHeavyMultiplier());
            if (data.isPendingHeavyStrike()) {
                CombatNetwork.onHeavyStrikeHit(attacker, data, target);
            }
        }

        // 2) 高血量生物暴击:概率=最大生命x0.1%(上限100%),倍率=最大生命x0.0075(下限1.0)
        float targetMaxHealth = target.getMaxHealth();
        float critChance = Math.min(1.0F, targetMaxHealth * CombatValues.CRIT_CHANCE_PER_HP / 100.0F);
        if (attacker.getRandom().nextFloat() < critChance) {
            float critMultiplier = Math.max(1.0F, targetMaxHealth * CombatValues.CRIT_MULTIPLIER_PER_HP);
            event.setAmount(event.getAmount() * critMultiplier);
            // 暴击反馈:目标处爆一圈暴击粒子 + 清脆音效
            if (attacker.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                        20, 0.5D, 0.5D, 0.5D, 0.25D);
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                        SoundSource.PLAYERS, 1.0F, 1.5F);
            }
        }

        // 3) 弓法:玩家弹射物伤害倍率
        if (direct instanceof Projectile projectile && projectile.getOwner() == attacker) {
            float multiplier = SkillEffects.projectileDamage(
                    data.getLevel(CombatSkill.BOW));
            event.setAmount(event.getAmount() * multiplier);
            return;
        }

        // 4) 近战命中:+1气势(同一次攻击只计一次;重击挥击不返还气势)
        if (meleeHit && data.getLastMomentumTick() != attacker.tickCount
                && data.getHeavyHitTick() != attacker.tickCount) {
            data.setLastMomentumTick(attacker.tickCount);
            if (data.addMomentum(1, CombatValues.MOMENTUM_MAX)) {
                CombatNetwork.sync(attacker, data);
            }
        }
    }

    private static boolean isMoving(ServerPlayer player) {
        return !player.isPassenger() && player.getDeltaMovement().horizontalDistanceSqr() > MOVING_EPS;
    }
}
