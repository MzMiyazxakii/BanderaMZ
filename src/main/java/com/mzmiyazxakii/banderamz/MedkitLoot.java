package com.mzmiyazxakii.banderamz;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MedkitLoot {
    private MedkitLoot() {}
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation id = event.getName();
        if (!id.getPath().startsWith("chests/")) return;
        LootPool pool = LootPool.lootPool().name("banderamz_military_medkit")
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(ModItems.MILITARY_MEDKIT.get()).setWeight(1))
                .build();
        event.getTable().addPool(pool);
    }
}