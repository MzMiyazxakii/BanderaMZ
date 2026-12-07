package com.mzmiyazxakii.banderamz;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BanderaMZ.MOD_ID);
    public static final RegistryObject<Item> MILITARY_MEDKIT = ITEMS.register("military_medkit", () -> new MedkitItem(new Item.Properties().stacksTo(16)));
    private ModItems() {}
    public static void register(IEventBus bus) { ITEMS.register(bus); }
}