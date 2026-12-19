package com.sssyyy.combat.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sssyyy.combat.skill.CombatSkill;
import com.sssyyy.combat.skill.SkillEffects;

import java.util.Arrays;
import java.util.stream.IntStream;

/** 玩家的战斗数据附件:当前体力、气势、五项技能等级 */
public class CombatData {
    private float stamina;
    private int momentum;
    private final int[] levels = new int[CombatSkill.COUNT];

    /** 客户端同步阈值用:上次向客户端发送的数值,小于0表示强制同步 */
    private transient float lastSyncedStamina = -1.0F;
    private transient int lastSyncedMomentum = -1;
    /** 记录玩家上次挖掘动画发生的tick,处于挖掘状态时体力不增减 */
    private transient int lastMiningTick = -100;
    /** 记录上次获得气势的tick(同一次攻击的多个受击目标只计1点) */
    private transient int lastMomentumTick = -100;

    /** 重击流程状态(瞬态,不存档):武装后等待下一次近战命中 */
    private transient boolean pendingHeavyStrike;
    private transient int pendingHeavyTicks;
    private transient float pendingHeavyMultiplier = 1.0F;
    /** 重击首次命中的tick;同tick内的后续目标(横扫/连击)同样享受倍率,-1表示未命中 */
    private transient int heavyHitTick = -1;
    /** 重击命中后的恢复期(期间无视低体力攻击限制),tickCount上限 */
    private transient int heavyRecoveryUntilTick = 0;

    public CombatData() {
        this.stamina = SkillEffects.maxStamina(0);
    }

    private CombatData(float stamina, byte momentum, int[] levels) {
        this.stamina = stamina;
        this.momentum = momentum;
        if (levels != null && levels.length == CombatSkill.COUNT) {
            System.arraycopy(levels, 0, this.levels, 0, CombatSkill.COUNT);
        }
    }

    public float getStamina() { return stamina; }
    public void setStamina(float stamina) { this.stamina = stamina; }
    public float getMaxStamina() { return SkillEffects.maxStamina(this.getLevel(CombatSkill.STAMINA)); }

    public int getMomentum() { return momentum; }
    /** 加一点气势并返回是否发生变化 */
    public boolean addMomentum(int amount, int max) {
        int old = this.momentum;
        this.momentum = Math.max(0, Math.min(max, this.momentum + amount));
        return this.momentum != old;
    }
    public void setMomentum(int momentum) { this.momentum = momentum; }

    public int getLevel(CombatSkill skill) { return levels[skill.ordinal()]; }
    public void setLevel(CombatSkill skill, int level) {
        this.levels[skill.ordinal()] = Math.max(0, Math.min(skill.getMaxLevel(), level));
    }
    public int[] getLevels() { return levels.clone(); }

    public float getLastSyncedStamina() { return lastSyncedStamina; }
    public void setLastSyncedStamina(float value) { lastSyncedStamina = value; }
    public int getLastSyncedMomentum() { return lastSyncedMomentum; }
    public void setLastSyncedMomentum(int value) { lastSyncedMomentum = value; }
    public int getLastMiningTick() { return lastMiningTick; }
    public void setLastMiningTick(int tick) { lastMiningTick = tick; }
    public int getLastMomentumTick() { return lastMomentumTick; }
    public void setLastMomentumTick(int tick) { lastMomentumTick = tick; }

    /** 最近3个tick内都在挖掘(服务端挖掘进度逐tick计算,因此可用时间戳判断) */
    public boolean isMining(int currentTick) { return currentTick - lastMiningTick < 3; }

    public boolean isPendingHeavyStrike() { return pendingHeavyStrike; }
    public void setPendingHeavyStrike(boolean value) { pendingHeavyStrike = value; }
    public int getPendingHeavyTicks() { return pendingHeavyTicks; }
    public void setPendingHeavyTicks(int value) { pendingHeavyTicks = value; }
    public float getPendingHeavyMultiplier() { return pendingHeavyMultiplier; }
    public void setPendingHeavyMultiplier(float value) { pendingHeavyMultiplier = value; }
    public int getHeavyHitTick() { return heavyHitTick; }
    public void setHeavyHitTick(int value) { heavyHitTick = value; }
    public int getHeavyRecoveryUntilTick() { return heavyRecoveryUntilTick; }
    public void setHeavyRecoveryUntilTick(int value) { heavyRecoveryUntilTick = value; }

    public CombatData copy() {
        CombatData copy = new CombatData(this.stamina, (byte) this.momentum, this.levels);
        return copy;
    }

    public static final Codec<CombatData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("stamina").orElse(70.0F).forGetter(CombatData::getStamina),
            Codec.BYTE.fieldOf("momentum").orElse((byte) 0).forGetter(d -> (byte) d.getMomentum()),
            Codec.INT_STREAM.fieldOf("levels").orElse(IntStream.empty()).xmap(
                    stream -> {
                        int[] values = stream.toArray();
                        int[] arr = new int[CombatSkill.COUNT];
                        for (int i = 0; i < Math.min(arr.length, values.length); i++) {
                            arr[i] = values[i];
                        }
                        return arr;
                    },
                    Arrays::stream
            ).forGetter(CombatData::getLevels)
    ).apply(instance, CombatData::new));
}