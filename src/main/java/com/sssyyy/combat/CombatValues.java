package com.sssyyy.combat;

/**
 * 所有可调数值集中在这里,方便修改。
 * 属性倍率规则(以原版属性为基准):
 * - 标准组(速度、挖掘):0级 = 70%,每级 +2.5%,20级 = 120%;
 * - 加长组(力量、弓法、体魄):0级 = 70%,每级 +3.25%,40级 = 200%。
 */
public final class CombatValues {
    /** 标准组技能等级上限(速度、挖掘) */
    public static final int MAX_SKILL_LEVEL_STANDARD = 20;
    /** 加长组技能等级上限(力量、弓法、体魄) */
    public static final int MAX_SKILL_LEVEL_EXTENDED = 40;

    /** 属性起点:0级时的倍率 */
    public static final float ATTRIBUTE_BASE = 0.70F;
    /** 标准组每级提升 */
    public static final float ATTRIBUTE_STEP_STANDARD = 0.025F;
    /** 加长组每级提升 */
    public static final float ATTRIBUTE_STEP_EXTENDED = 0.0325F;

    /** 跑步每TICK消耗体力(每秒5点) */
    public static final float STAMINA_SPRINT_COST = 5.0F;
    /** 行走每TICK回复体力(每秒7点) */
    public static final float STAMINA_WALK_REGEN = 7.0F;
    /** 站立(无移动)每TICK回复体力(每秒10点) */
    public static final float STAMINA_IDLE_REGEN = 10.0F;
    /** 体力低于该值时不能跑步 */
    public static final float SPRINT_MIN_STAMINA = 20.0F;
    /** 体力低于该值时不能挖掘、攻击、拉弓 */
    public static final float ACTION_MIN_STAMINA = 10.0F;

    /** 体力上限基准(原版100):体魄0级 = 100 * 70% = 70 */
    public static final float VANILLA_MAX_STAMINA = 100.0F;
    /** 原版最大生命值(20):体魄同时决定生命值 */
    public static final float VANILLA_MAX_HEALTH = 20.0F;

    /** 弓法:散布降低总量(满级时散布为原版的50%) */
    public static final float SPREAD_BASE = 1.0F;
    public static final float SPREAD_TOTAL_REDUCTION = 0.5F;

    /** 气势上限 */
    public static final int MOMENTUM_MAX = 10;
    /** 气势需要"大于"该值才能发动重击 */
    public static final int MOMENTUM_HEAVY_THRESHOLD = 5;
    /** 重击伤害倍率:气势刚过阈值时 */
    public static final float HEAVY_DAMAGE_MIN = 2.0F;
    /** 重击伤害倍率:气势满值时 */
    public static final float HEAVY_DAMAGE_MAX = 4.0F;
    /** 重击结束后恢复期tick数(期间低体力不影响普通攻击/拉弓) */
    public static final int HEAVY_RECOVERY_TICKS = 60;
    /** 重击武装后等待命中的超时tick数(超时解除武装,不消耗体力与气势) */
    public static final int HEAVY_PENDING_TIMEOUT_TICKS = 40;

    /** 高血量暴击:每点目标最大生命值提供的暴击概率(百分比)。500血=50% */
    public static final float CRIT_CHANCE_PER_HP = 0.1F;
    /** 高血量暴击:每点目标最大生命值提供的伤害倍率。500血=3.75倍 */
    public static final float CRIT_MULTIPLIER_PER_HP = 0.0075F;

    private CombatValues() {}
}