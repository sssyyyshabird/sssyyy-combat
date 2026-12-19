package com.sssyyy.combat.skill;

/**
 * 可升级技能。
 * 枚举顺序即存档中的等级数组下标,不要调整顺序!
 */
public enum CombatSkill {
    /** 力量:近战伤害(不含弹射物)。40级,每级+3.25%,满级200% */
    STRENGTH("strength", 40, 0.0325F),
    /** 速度:移动速度。20级,每级+2.5%,满级120% */
    SPEED("speed", 20, 0.025F),
    /** 弓法:弹射物伤害与精度。40级,每级+3.25%,满级200% */
    BOW("bow", 40, 0.0325F),
    /** 挖掘:挖掘速度。20级,每级+2.5%,满级120% */
    MINING("mining", 20, 0.025F),
    /** 体魄(原"体力"):体力上限与生命值。40级,每级+3.25%,满级200% */
    STAMINA("stamina", 40, 0.0325F);

    public static final int COUNT = values().length;

    private final String key;
    private final int maxLevel;
    private final float stepPerLevel;

    CombatSkill(String key, int maxLevel, float stepPerLevel) {
        this.key = key;
        this.maxLevel = maxLevel;
        this.stepPerLevel = stepPerLevel;
    }

    public String getKey() {
        return key;
    }

    public String getTranslationKey() {
        return "skill.sssyyy_combat." + key;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    /** 每提升一级增加的原版属性比例 */
    public float getStepPerLevel() {
        return stepPerLevel;
    }

    public static CombatSkill byId(int id) {
        if (id < 0 || id >= COUNT) {
            return STRENGTH;
        }
        return values()[id];
    }
}
