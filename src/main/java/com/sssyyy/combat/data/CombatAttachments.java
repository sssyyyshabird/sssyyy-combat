package com.sssyyy.combat.data;

import com.sssyyy.combat.SssyyyCombat;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class CombatAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SssyyyCombat.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatData>> PLAYER_COMBAT =
            ATTACHMENTS.register("player_combat",
                    () -> AttachmentType.builder(CombatData::new)
                            .serialize(CombatData.CODEC)
                            .copyOnDeath()
                            .build());

    private CombatAttachments() {}

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
