package com.sssyyy.combat.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** 模组键位 */
public final class CombatKeys {
    /** 默认按 K 打开技能升级界面 */
    public static final KeyMapping OPEN_SKILLS = new KeyMapping(
            "key.sssyyy_combat.skills",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.sssyyy_combat");

    /** 默认按 C 发动重击(需要气势>5且手持武器工具) */
    public static final KeyMapping HEAVY_STRIKE = new KeyMapping(
            "key.sssyyy_combat.heavy_strike",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.sssyyy_combat");

    private CombatKeys() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SKILLS);
        event.register(HEAVY_STRIKE);
    }
}