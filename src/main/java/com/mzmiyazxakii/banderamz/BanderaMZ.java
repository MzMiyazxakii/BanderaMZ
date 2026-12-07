package com.mzmiyazxakii.banderamz;

import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(BanderaMZ.MOD_ID)
public final class BanderaMZ {
    public static final String MOD_ID = "banderamz";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BanderaMZ() {
        ModItems.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        KnockoutNetwork.register();
        LOGGER.info("BanderaMZ is starting.");
    }
}
