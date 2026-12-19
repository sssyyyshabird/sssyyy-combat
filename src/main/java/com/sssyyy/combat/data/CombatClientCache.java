package com.sssyyy.combat.data;

import com.sssyyy.combat.network.CombatPayloads;
import com.sssyyy.combat.skill.CombatSkill;

/**
 * 客户端侧缓存的服务端同步数据(体力、气势、技能等级)。
 * 放在common包以避免服务端加载客户端类。
 * 字段 volatile:同步在网络线程写入、渲染线程读取,保证可见性。
 */
public final class CombatClientCache {
    public static volatile float stamina = 70.0F;
    public static volatile float maxStamina = 70.0F;
    public static volatile int momentum = 0;
    public static volatile int[] levels = new int[CombatSkill.COUNT];

    private CombatClientCache() {}

    public static void apply(CombatPayloads.CombatDataPayload payload) {
        byte[] levelsBytes = payload.levels();
        int[] newLevels = new int[CombatSkill.COUNT];
        for (int i = 0; i < newLevels.length && i < levelsBytes.length; i++) {
            newLevels[i] = levelsBytes[i];
        }
        levels = newLevels;          // volatile 发布整份等级数组
        momentum = payload.momentum();
        maxStamina = payload.maxStamina();
        stamina = payload.stamina();
    }
}
