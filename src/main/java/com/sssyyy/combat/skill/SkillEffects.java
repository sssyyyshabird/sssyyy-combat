package com.sssyyy.combat.skill;

import com.sssyyy.combat.CombatValues;

/** 由技能等级计算各项属性数值 */
public final class SkillEffects {
    private SkillEffects() {}

    /** 全局属性倍率:0级 = 70%,每级按技能自己的步进成长 */
    public static float attributeMultiplier(CombatSkill skill, int level) {
        int clamped = Math.min(Math.max(level, 0), skill.getMaxLevel());
        return CombatValues.ATTRIBUTE_BASE + skill.getStepPerLevel() * clamped;
    }

    /** 力量:近战(弹射物之外)伤害倍率。40级:70% -> 200% */
    public static float meleeDamage(int level) {
        return attributeMultiplier(CombatSkill.STRENGTH, level);
    }

    /** 速度:移动速度倍率。20级:70% -> 120% */
    public static float movementSpeed(int level) {
        return attributeMultiplier(CombatSkill.SPEED, level);
    }

    /** 弓法:弹射物伤害倍率。40级:70% -> 200% */
    public static float projectileDamage(int level) {
        return attributeMultiplier(CombatSkill.BOW, level);
    }

    /** 弓法:弹射物散布倍率。0级=原版100% -> 满级=50%(随弓法等级线性下降) */
    public static float spreadMultiplier(int level) {
        float perLevel = CombatValues.SPREAD_TOTAL_REDUCTION / CombatSkill.BOW.getMaxLevel();
        return Math.max(0.05F, CombatValues.SPREAD_BASE - perLevel * Math.min(level, CombatSkill.BOW.getMaxLevel()));
    }

    /** 挖掘:挖掘速度倍率。20级:70% -> 120% */
    public static float miningSpeed(int level) {
        return attributeMultiplier(CombatSkill.MINING, level);
    }

    /** 体魄:体力上限。40级:70 -> 200(原版100的70%~200%) */
    public static float maxStamina(int level) {
        return CombatValues.VANILLA_MAX_STAMINA * attributeMultiplier(CombatSkill.STAMINA, level);
    }

    /** 体魄:最大生命值。40级:14 -> 40(原版20的70%~200%) */
    public static float maxHealth(int level) {
        return CombatValues.VANILLA_MAX_HEALTH * attributeMultiplier(CombatSkill.STAMINA, level);
    }
}
