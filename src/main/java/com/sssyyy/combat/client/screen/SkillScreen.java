package com.sssyyy.combat.client.screen;

import com.sssyyy.combat.SssyyyCombat;
import com.sssyyy.combat.client.ClientCombatEvents;
import com.sssyyy.combat.data.CombatClientCache;
import com.sssyyy.combat.network.CombatPayloads;
import com.sssyyy.combat.skill.CombatSkill;
import com.sssyyy.combat.skill.SkillEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 独立的技能升级界面(默认按 K 打开),原版容器风格:
 * 浅灰斜面面板 + 原版按钮 + 悬停提示。升级消耗1级经验,降级返还1级经验。
 */
public class SkillScreen extends Screen {
    private static final int PANEL_W = 250;
    private static final int PANEL_H = 230;
    private static final int ROW_H = 28;
    private static final int ROWS_Y = 34;
    private static final int BTN_SIZE = 20;

    private static final int COL_BODY = 0xFFC6C6C6;
    private static final int COL_HIGHLIGHT = 0xFFFFFFFF;
    private static final int COL_SHADOW = 0xFF555555;
    private static final int COL_TEXT = 0xFF404040;
    private static final int COL_SUBTEXT = 0xFF555555;
    private static final int COL_XP = 0xFF7EFC20;
    private static final int COL_MAXED = 0xFFFFAA00;
    private static final int COL_ENGRAVE_DARK = 0xFF8B8B8B;

    private static final ResourceLocation LIGHTNING_SPRITE =
            ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "lightning");

    private int panelX;
    private int panelY;
    private final Button[] minusButtons = new Button[CombatSkill.COUNT];
    private final Button[] plusButtons = new Button[CombatSkill.COUNT];
    private final int[] lastPlusSig = new int[CombatSkill.COUNT];
    private final int[] lastMinusSig = new int[CombatSkill.COUNT];

    public SkillScreen() {
        super(Component.translatable("gui.sssyyy_combat.skills"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_W) / 2;
        this.panelY = Math.max(2, (this.height - PANEL_H) / 2);
        for (int i = 0; i < CombatSkill.COUNT; i++) {
            final int idx = i;
            int rowY = this.panelY + ROWS_Y + i * ROW_H;
            this.minusButtons[i] = this.addRenderableWidget(Button.builder(Component.literal("-"),
                            b -> sendSkillAction(idx, false))
                    .bounds(this.panelX + PANEL_W - 58, rowY + 4, BTN_SIZE, BTN_SIZE).build());
            this.plusButtons[i] = this.addRenderableWidget(Button.builder(Component.literal("+"),
                            b -> sendSkillAction(idx, true))
                    .bounds(this.panelX + PANEL_W - 32, rowY + 4, BTN_SIZE, BTN_SIZE).build());
            this.lastPlusSig[i] = Integer.MIN_VALUE;
            this.lastMinusSig[i] = Integer.MIN_VALUE;
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(this.panelX + PANEL_W / 2 - 50, this.panelY + 204, 100, 20).build());
    }

    // ---------------------------------------------------------------- 渲染

    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 背景与面板已在 render() 中先行绘制,这里跳过原版菜单背景
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(gui);
        this.updateButtonStates();
        this.renderPanel(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        this.handleRowTooltip(mouseX, mouseY);
    }

    /** 每帧刷新按钮可用状态与动态提示(仅在状态变化时重设提示,避免重置悬停延迟) */
    private void updateButtonStates() {
        Minecraft mc = this.minecraft;
        int xp = mc != null && mc.player != null ? mc.player.experienceLevel : 0;
        for (int i = 0; i < CombatSkill.COUNT; i++) {
            CombatSkill skill = CombatSkill.values()[i];
            int level = CombatClientCache.levels[skill.ordinal()];
            int max = skill.getMaxLevel();
            this.plusButtons[i].active = level < max && xp >= 1;
            this.minusButtons[i].active = level > 0;

            int plusSig = level * 4 + (level >= max ? 0 : (xp < 1 ? 1 : 2));
            if (plusSig != this.lastPlusSig[i]) {
                this.lastPlusSig[i] = plusSig;
                if (level >= max) {
                    this.plusButtons[i].setTooltip(Tooltip.create(
                            Component.translatable("gui.sssyyy_combat.tooltip.maxed").withStyle(ChatFormatting.GOLD)));
                } else if (xp < 1) {
                    this.plusButtons[i].setTooltip(Tooltip.create(
                            Component.translatable("gui.sssyyy_combat.tooltip.no_xp").withStyle(ChatFormatting.RED)));
                } else {
                    MutableComponent tip = Component.translatable("gui.sssyyy_combat.tooltip.cost")
                            .withStyle(ChatFormatting.YELLOW);
                    tip.append(Component.literal("\n"));
                    tip.append(Component.translatable("gui.sssyyy_combat.tooltip.next", effectComponent(skill, level + 1))
                            .withStyle(ChatFormatting.GREEN));
                    this.plusButtons[i].setTooltip(Tooltip.create(tip));
                }
            }

            int minusSig = level > 0 ? 1 : 0;
            if (minusSig != this.lastMinusSig[i]) {
                this.lastMinusSig[i] = minusSig;
                this.minusButtons[i].setTooltip(level > 0
                        ? Tooltip.create(Component.translatable("gui.sssyyy_combat.tooltip.downgrade").withStyle(ChatFormatting.GRAY))
                        : null);
            }
        }
    }

    private void renderPanel(GuiGraphics gui) {
        int x = this.panelX;
        int y = this.panelY;
        // 原版容器斜面:黑边 + 浅灰主体 + 左上高光 + 右下阴影
        gui.fill(x - 1, y - 1, x + PANEL_W + 1, y + PANEL_H + 1, 0xFF000000);
        gui.fill(x, y, x + PANEL_W, y + PANEL_H, COL_BODY);
        gui.fill(x, y, x + PANEL_W - 1, y + 1, COL_HIGHLIGHT);
        gui.fill(x, y, x + 1, y + PANEL_H - 1, COL_HIGHLIGHT);
        gui.fill(x, y + PANEL_H - 1, x + PANEL_W, y + PANEL_H, COL_SHADOW);
        gui.fill(x + PANEL_W - 1, y, x + PANEL_W, y + PANEL_H, COL_SHADOW);

        gui.drawCenteredString(this.font, this.title, x + PANEL_W / 2, y + 7, COL_TEXT);

        Minecraft mc = this.minecraft;
        int xp = mc != null && mc.player != null ? mc.player.experienceLevel : 0;
        String label = Component.translatable("gui.sssyyy_combat.xp_level", "").getString();
        String value = String.valueOf(xp);
        int totalW = this.font.width(label) + this.font.width(value);
        int sx = x + PANEL_W / 2 - totalW / 2;
        gui.drawString(this.font, label, sx, y + 20, COL_TEXT, false);
        gui.drawString(this.font, value, sx + this.font.width(label), y + 20, COL_XP, true);

        this.drawSeparator(gui, x, y + 31);

        for (int i = 0; i < CombatSkill.COUNT; i++) {
            CombatSkill skill = CombatSkill.values()[i];
            int rowY = y + ROWS_Y + i * ROW_H;
            int level = CombatClientCache.levels[skill.ordinal()];
            drawSkillIcon(gui, skill, x + 8, rowY + 6);
            gui.drawString(this.font, Component.translatable(skill.getTranslationKey()), x + 30, rowY + 3, COL_TEXT, false);
            String lvl = level + "/" + skill.getMaxLevel();
            int lw = this.font.width(lvl);
            gui.drawString(this.font, lvl, x + PANEL_W - 62 - lw, rowY + 3,
                    level >= skill.getMaxLevel() ? COL_MAXED : COL_TEXT, false);
            gui.drawString(this.font, effectComponent(skill, level).getString(), x + 30, rowY + 15, COL_SUBTEXT, false);
            if (i < CombatSkill.COUNT - 1) {
                this.drawSeparator(gui, x, rowY + ROW_H - 2);
            }
        }

        this.drawSeparator(gui, x, y + 175);
        gui.drawCenteredString(this.font, Component.translatable("gui.sssyyy_combat.cost_hint"),
                x + PANEL_W / 2, y + 180, COL_SUBTEXT);
        gui.drawCenteredString(this.font, Component.translatable("gui.sssyyy_combat.stamina_display",
                        String.format(Locale.ROOT, "%.1f", CombatClientCache.stamina),
                        String.format(Locale.ROOT, "%.1f", CombatClientCache.maxStamina)),
                x + PANEL_W / 2, y + 191, COL_TEXT);
    }

    /** 原版凹刻分隔线:上暗下亮 */
    private void drawSeparator(GuiGraphics gui, int x, int lineY) {
        gui.fill(x + 6, lineY, x + PANEL_W - 6, lineY + 1, COL_ENGRAVE_DARK);
        gui.fill(x + 6, lineY + 1, x + PANEL_W - 6, lineY + 2, COL_HIGHLIGHT);
    }

    /** 悬停技能行(图标/名称/效果区域)时显示说明 + 当前/下一级效果 + 消耗 */
    private void handleRowTooltip(int mouseX, int mouseY) {
        int x = this.panelX;
        int y = this.panelY;
        for (int i = 0; i < CombatSkill.COUNT; i++) {
            int rowY = y + ROWS_Y + i * ROW_H;
            if (mouseX >= x + 28 && mouseX < x + PANEL_W - 62 && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
                CombatSkill skill = CombatSkill.values()[i];
                int level = CombatClientCache.levels[skill.ordinal()];
                int max = skill.getMaxLevel();
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable(skill.getTranslationKey()).withStyle(ChatFormatting.WHITE));
                lines.add(Component.translatable("gui.sssyyy_combat.desc." + skill.getKey()).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.sssyyy_combat.tooltip.current", effectComponent(skill, level))
                        .withStyle(ChatFormatting.AQUA));
                if (level < max) {
                    lines.add(Component.translatable("gui.sssyyy_combat.tooltip.next", effectComponent(skill, level + 1))
                            .withStyle(ChatFormatting.GREEN));
                    lines.add(Component.translatable("gui.sssyyy_combat.tooltip.cost").withStyle(ChatFormatting.YELLOW));
                } else {
                    lines.add(Component.translatable("gui.sssyyy_combat.tooltip.maxed").withStyle(ChatFormatting.GOLD));
                }
                this.setTooltipForNextRenderPass(lines.stream().map(Component::getVisualOrderText).toList());
                return;
            }
        }
    }

    private static Component effectComponent(CombatSkill skill, int level) {
        return Component.translatable("gui.sssyyy_combat.effect." + skill.getKey(),
                String.format(Locale.ROOT, "%.2f", SkillEffects.attributeMultiplier(skill, level)));
    }

    private static void drawSkillIcon(GuiGraphics gui, CombatSkill skill, int x, int y) {
        switch (skill) {
            case STRENGTH -> gui.blit(x, y, 0, 16, 16, effectSprite(MobEffects.DAMAGE_BOOST));
            case SPEED -> gui.blit(x, y, 0, 16, 16, effectSprite(MobEffects.MOVEMENT_SPEED));
            case BOW -> gui.renderItem(new ItemStack(Items.BOW), x, y);
            case MINING -> gui.renderItem(new ItemStack(Items.IRON_PICKAXE), x, y);
            case STAMINA -> gui.blitSprite(LIGHTNING_SPRITE, x, y, 16, 16);
        }
    }

    private static TextureAtlasSprite effectSprite(Holder<MobEffect> effect) {
        return Minecraft.getInstance().getMobEffectTextures().get(effect);
    }

    // ---------------------------------------------------------------- 交互

    private void sendSkillAction(int skillId, boolean upgrade) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return;
        }
        mc.getConnection().send(new ServerboundCustomPayloadPacket(
                new CombatPayloads.SkillActionPayload((byte) skillId, upgrade)));
        ClientCombatEvents.markXpChanged();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
    }
}
