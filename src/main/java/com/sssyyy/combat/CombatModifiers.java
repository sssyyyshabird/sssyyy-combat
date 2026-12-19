package com.sssyyy.combat;

import com.sssyyy.combat.data.CombatData;
import com.sssyyy.combat.skill.CombatSkill;
import com.sssyyy.combat.skill.SkillEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 将技能等级以属性修饰符的形式应用到玩家属性上 */
public final class CombatModifiers {
    private static final ResourceLocation MAX_HEALTH_KEY = ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "max_health");
    private static final ResourceLocation SPEED_KEY = ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "movement_speed");
    private static final ResourceLocation ATTACK_KEY = ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "attack_damage");

    private CombatModifiers() {}

    public static void apply(ServerPlayer player, CombatData data) {
        // 最大生命:体力技能(0级14点 -> 20级24点)
        setModifier(player, Attributes.MAX_HEALTH, MAX_HEALTH_KEY,
                SkillEffects.maxHealth(data.getLevel(CombatSkill.STAMINA)) - CombatValues.VANILLA_MAX_HEALTH,
                AttributeModifier.Operation.ADD_VALUE);
        // 移动速度:速度技能(0级70% -> 20级120%)
        setModifier(player, Attributes.MOVEMENT_SPEED, SPEED_KEY,
                SkillEffects.movementSpeed(data.getLevel(CombatSkill.SPEED)) - 1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        // 近战攻击伤害:力量技能(不含弹射物)
        setModifier(player, Attributes.ATTACK_DAMAGE, ATTACK_KEY,
                SkillEffects.meleeDamage(data.getLevel(CombatSkill.STRENGTH)) - 1.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        // 降级体力技能后,把当前生命值限制在新上限内
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && player.getHealth() > health.getValue()) {
            player.setHealth((float) health.getValue());
        }
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute,
                                    ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
    }
}
