package com.sssyyy.combat;

import com.mojang.logging.LogUtils;
import com.sssyyy.combat.data.CombatAttachments;
import com.sssyyy.combat.event.ServerCombatEvents;
import com.sssyyy.combat.network.CombatNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(SssyyyCombat.MOD_ID)
public class SssyyyCombat {
    public static final String MOD_ID = "sssyyy_combat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SssyyyCombat(IEventBus modEventBus) {
        // 注册玩家数据附件(体力、技能等级)
        CombatAttachments.register(modEventBus);
        // 注册自定义网络包(技能升级操作 / 体力技能数据同步)
        modEventBus.addListener(CombatNetwork::registerPayloads);
        // 显式注册服务端游戏事件(与GokiSkills一致,不依赖注解自动扫描)
        NeoForge.EVENT_BUS.register(ServerCombatEvents.class);
        LOGGER.info("[sssyyy] mod initialized, server events registered");
    }
}
