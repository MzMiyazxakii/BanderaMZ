package com.mzmiyazxakii.banderamz.client;

import com.mzmiyazxakii.banderamz.BanderaMZ;
import com.mzmiyazxakii.banderamz.KnockoutNetwork;
import net.minecraft.world.entity.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = BanderaMZ.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KnockoutOverlay {
    private static boolean knocked;
    private static int seconds;
    private static boolean lastQ;

    private KnockoutOverlay() {}

    public static void setState(boolean state, int remainingSeconds) {
        knocked = state;
        seconds = remainingSeconds;
        if (!state) {
            lastQ = false;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                if (mc.player.isSwimming()) mc.player.setSwimming(false);
                if (mc.player.getPose() == Pose.SWIMMING) mc.player.setPose(Pose.STANDING);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return;

        if (knocked) {
            if (mc.player.isSwimming()) mc.player.setSwimming(false);
            if (mc.player.getPose() != Pose.SWIMMING) mc.player.setPose(Pose.SWIMMING);
        }

        boolean down = knocked
                && GLFW.glfwGetKey(mc.getWindow().getWindow(), GLFW.GLFW_KEY_Q) == GLFW.GLFW_PRESS;

        // Send a heartbeat every tick while held. This makes the server-side
        // 3-second hold independent of a single press packet being lost.
        if (down || down != lastQ) {
            KnockoutNetwork.sendSuicideKey(down);
        }
        lastQ = down;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!knocked || !event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics gui = event.getGuiGraphics();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        gui.fill(0, 0, w, h, 0x77000000);
        String label = "ВЫ В ТЯЖЁЛОМ СОСТОЯНИИ";
        String timer = "До смерти: " + seconds + " сек.";
        gui.drawString(mc.font, "Зажмите Q чтоб умереть", 8, 8, 0xFFFF7777, true);
        gui.drawCenteredString(mc.font, label, w / 2, h - 58, 0xFFFF5555);
        gui.drawCenteredString(mc.font, timer, w / 2, h - 44, 0xFFFFFFFF);
    }
}
