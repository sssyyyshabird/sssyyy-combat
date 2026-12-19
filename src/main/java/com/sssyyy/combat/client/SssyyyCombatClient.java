package com.sssyyy.combat.client;

import com.mojang.logging.LogUtils;
import com.sssyyy.combat.SssyyyCombat;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * 客户端专属入口(仅在客户端加载):
 * 参考 GokiSkills 的做法——所有客户端逻辑都在这里显式注册,
 * 不依赖 @EventBusSubscriber 自动扫描。
 */
@Mod(value = SssyyyCombat.MOD_ID, dist = Dist.CLIENT)
public class SssyyyCombatClient {
    public static final Logger LOGGER = LogUtils.getLogger();

    public SssyyyCombatClient(IEventBus modEventBus) {
        modEventBus.addListener(SssyyyCombatClient::registerKeyMappings);
        modEventBus.addListener(SssyyyCombatClient::registerGuiLayers);
        NeoForge.EVENT_BUS.register(ClientCombatEvents.class);
        LOGGER.info("[sssyyy] SssyyyCombatClient initialized, version {}", ModList.get()
                .getModContainerById(SssyyyCombat.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?"));
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        CombatKeys.register(event);
        LOGGER.info("[sssyyy] keybindings registered: {}, {}",
                CombatKeys.OPEN_SKILLS.getName(), CombatKeys.HEAVY_STRIKE.getName());
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.replaceLayer(VanillaGuiLayers.EXPERIENCE_BAR,
                (guiGraphics, partialTick) -> CombatHud.renderStaminaBar(guiGraphics));
        LOGGER.info("[sssyyy] experience bar layer replaced with stamina bar");
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL,
                ResourceLocation.fromNamespaceAndPath(SssyyyCombat.MOD_ID, "momentum_hud"),
                (guiGraphics, partialTick) -> CombatHud.renderMomentumHud(guiGraphics));
        LOGGER.info("[sssyyy] momentum hud layer registered");
    }
}