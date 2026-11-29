package com.pvpbot;

import com.pvpbot.entity.PvpBotEntity;
import com.pvpbot.server.PracticeCommands;
import com.pvpbot.server.PracticeManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class PvpBotMod implements ModInitializer {
    public static final String MOD_ID = "pvpbot";

    public static final ResourceKey<DamageType> BOT_ATTACK =
            ResourceKey.create(Registries.DAMAGE_TYPE, id("bot_attack"));

    public static final ResourceKey<EntityType<?>> BOT_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, id("bot"));

    public static final EntityType<PvpBotEntity> BOT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            BOT_KEY,
            EntityType.Builder.<PvpBotEntity>of(PvpBotEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .eyeHeight(1.62f)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(BOT_KEY));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(BOT, PvpBotEntity.createBotAttributes());
        PracticeCommands.register();
        PracticeManager.registerEvents();
    }
}
