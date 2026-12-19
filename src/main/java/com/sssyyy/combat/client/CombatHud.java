package com.sssyyy.combat.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sssyyy.combat.CombatValues;
import com.sssyyy.combat.SssyyyCombat;
import com.sssyyy.combat.data.CombatClientCache;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * HUD(原版贴图风格):
 * - 经验条位置平时显示体力条(青色,低于20变红),经验变化时短暂显示真实经验;
 * - 右下角显示气势条,气势>5且持械时可按C发动重击(金色充盈提示)。
 */
public final class CombatHud {
    private static final ResourceLocation XP_BAR_BACKGROUND =
            ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation XP_BAR_PROGRESS =
            ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");
    private static final ResourceLocation STAMINA_BACKGROUND = sprite("hud/stamina_bar_background");
    private static final ResourceLocation STAMINA_PROGRESS = sprite("hud/stamina_bar_progress");
    private static final ResourceLocation STAMINA_LOW = sprite("hud/stamina_bar_progress_low");
    private static final ResourceLocation MOMENTUM_BACKGROUND = sprite("hud/momentum_bar_background");
    private static final ResourceLocation MOMENTUM_NORMAL = sprite("hud/momentum_bar_progress_normal");
    private static final ResourceLocation MOMENTUM_READY = sprite("hud/momentum_bar_progress");

    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    private static final int MOMENTUM_BAR_WIDTH = 90;
    private static final int MOMENTUM_BAR_HEIGHT = 5;

    private CombatHud() {}

    private static ResourceLocation sprite(String path) {
        return ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, path);
    }

    /** 替换原版经验条层后由游戏每帧调用 */
    public static void renderStaminaBar(GuiGraphics gui) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.options.hideGui) {
            return;
        }
        if (!mc.gameMode.hasExperience() || mc.player.isSpectator() || mc.player.jumpableVehicle() != null) {
            return;
        }
        int x = gui.guiWidth() / 2 - 91;
        int y = gui.guiHeight() - 32 + 3;
        RenderSystem.enableBlend();
        if (ClientCombatEvents.isXpFlashing()) {
            renderXpBar(gui, mc.player, x, y);
        } else {
            renderStamina(gui, x, y);
        }
        RenderSystem.disableBlend();
    }

    private static void renderStamina(GuiGraphics gui, int x, int y) {
        float stamina = CombatClientCache.stamina;
        float max = CombatClientCache.maxStamina;
        float ratio = max > 0.0F ? Math.min(1.0F, stamina / max) : 0.0F;
        gui.blitSprite(STAMINA_BACKGROUND, x, y, BAR_WIDTH, BAR_HEIGHT);
        int fillWidth = (int) (ratio * 183.0F);
        if (fillWidth > 0) {
            ResourceLocation fill = stamina < CombatValues.SPRINT_MIN_STAMINA ? STAMINA_LOW : STAMINA_PROGRESS;
            gui.blitSprite(fill, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, fillWidth, BAR_HEIGHT);
        }
    }

    private static void renderXpBar(GuiGraphics gui, Player player, int x, int y) {
        int progress = (int) (player.experienceProgress * 183.0F);
        gui.blitSprite(XP_BAR_BACKGROUND, x, y, BAR_WIDTH, BAR_HEIGHT);
        if (progress > 0) {
            gui.blitSprite(XP_BAR_PROGRESS, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, progress, BAR_HEIGHT);
        }
    }

    /** 右下角气势显示 */
    public static void renderMomentumHud(GuiGraphics gui) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        int cur = CombatClientCache.momentum;
        int max = CombatValues.MOMENTUM_MAX;
        boolean ready = cur > CombatValues.MOMENTUM_HEAVY_THRESHOLD;
        int barW = MOMENTUM_BAR_WIDTH;
        int x = gui.guiWidth() - barW - 5;
        int y = gui.guiHeight() - 40;

        String label = Component.translatable("gui.sssyyy_combat.momentum_label", cur, max).getString();
        gui.drawString(mc.font, label, x, y - 11, ready ? 0xFFFF55 : 0xFFFFFF, true);

        RenderSystem.enableBlend();
        gui.blitSprite(MOMENTUM_BACKGROUND, x, y, barW, MOMENTUM_BAR_HEIGHT);
        float ratio = Math.min(1.0F, cur / (float) max);
        int fillWidth = (int) (ratio * 91.0F);
        if (fillWidth > 0) {
            gui.blitSprite(ready ? MOMENTUM_READY : MOMENTUM_NORMAL,
                    barW, MOMENTUM_BAR_HEIGHT, 0, 0, x, y, fillWidth, MOMENTUM_BAR_HEIGHT);
        }
        RenderSystem.disableBlend();

        int notchX = x + (int) ((CombatValues.MOMENTUM_HEAVY_THRESHOLD / (float) max) * 91.0F);
        gui.fill(notchX, y + 1, notchX + 1, y + MOMENTUM_BAR_HEIGHT - 1, 0xCCFFFFFF);

        if (ready) {
            Component text = Component.translatable("gui.sssyyy_combat.heavy_ready");
            float pulse = (float) Math.sin(Util.getMillis() / 1000.0F * (float) Math.PI * 2.0F / 1.5F);
            int alpha = (int) (160.0F + 95.0F * pulse);
            int color = (alpha << 24) | 0xFFE08A;
            gui.drawString(mc.font, text, x + barW - mc.font.width(text), y + MOMENTUM_BAR_HEIGHT + 3, color, true);
        }
    }
}
