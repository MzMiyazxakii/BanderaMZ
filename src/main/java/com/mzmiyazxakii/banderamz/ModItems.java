package com.mzmiyazxakii.banderamz;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BanderaMZ.MOD_ID);
    public static final RegistryObject<Item> MILITARY_MEDKIT = ITEMS.register("military_medkit", () -> new MedkitItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> GOTING_RIFLE = ITEMS.register("goting_rifle", () -> new GotingRifleItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GOTING_AMMO = ITEMS.register("goting_ammo", () -> new Item(new Item.Properties().stacksTo(64)));

    private ModItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    @Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class CreativeTabEvents {
        private CreativeTabEvents() {}

        @SubscribeEvent
        public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
            if (event.getTabKey() == CreativeModeTabs.COMBAT) {
                event.accept(GOTING_RIFLE);
                event.accept(GOTING_AMMO);
            }
        }
    }
}
