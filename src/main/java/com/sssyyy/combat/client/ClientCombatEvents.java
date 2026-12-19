package com.sssyyy.combat.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sssyyy.combat.client.screen.SkillScreen;
import com.sssyyy.combat.network.CombatPayloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * 客户端游戏事件(由 SssyyyCombatClient 在客户端入口显式注册到游戏事件总线)。
 */
public final class ClientCombatEvents {
    /** 经验变化后显示真实经验条的时间(帧) */
    static int xpFlashTicks = 0;
    private static long lastTotalXp = Long.MIN_VALUE;
    private static float lastXpProgress = -1.0F;

    private ClientCombatEvents() {}

    public static boolean isXpFlashing() {
        return xpFlashTicks > 0;
    }

    /** 技能升级等操作消耗经验等级后,让经验条显示真实经验 */
    public static void markXpChanged() {
        xpFlashTicks = 40;
    }

    /** 按 K 打开/关闭技能升级界面;按 C 发动重击 */
    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() != InputConstants.PRESS) {
            return;
        }
        // K:技能升级界面
        if (CombatKeys.OPEN_SKILLS.matches(event.getKey(), event.getScanCode())) {
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(new SkillScreen());
            } else if (mc.screen instanceof SkillScreen) {
                mc.screen.onClose();
            }
            return;
        }
        // C:发动重击(一次伤害更高的普通攻击)
        if (CombatKeys.HEAVY_STRIKE.matches(event.getKey(), event.getScanCode())
                && mc.screen == null && mc.player != null && mc.player.connection != null && mc.level != null) {
            // 1) 先发送重击包:服务端武装"下一次近战命中按气势倍率加成"。
            //    先武装、后攻击,保证攻击到达服务端时倍率已经就绪
            mc.player.connection.send(new ServerboundCustomPayloadPacket(CombatPayloads.HeavyStrikePayload.INSTANCE));
            // 2) 模拟一次原版攻击键点击:本tick稍后由 Minecraft.handleKeybinds -> startAttack
            //    走完整的原版攻击流程。Better Combat 会在 startAttack 处接管,播放武器
            //    连招动画(突刺/横扫等),攻击时机、音效、粒子与普通攻击完全一致;
            //    未安装动作优化模组时则退化为一次原版攻击,行为同样正确
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
    }

    /** 每帧检测经验变化:经验变化时经验条短暂显示真实经验 */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        long total = mc.player.totalExperience;
        float progress = mc.player.experienceProgress;
        if (total != lastTotalXp || progress != lastXpProgress) {
            lastTotalXp = total;
            lastXpProgress = progress;
            xpFlashTicks = 40;
        }
        if (xpFlashTicks > 0) {
            xpFlashTicks--;
        }
    }
}