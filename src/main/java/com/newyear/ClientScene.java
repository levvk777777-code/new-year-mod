package com.newyear;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Клиентская часть катсцены: затемнение, титры, автоходьба по тропинке. */
@EventBusSubscriber(modid = NewYear.MODID, value = Dist.CLIENT)
public class ClientScene {
    private static float alpha = 0f, target = 0f, speed = 0.02f;
    private static String subtitle = "", title = "";
    private static int subTicks = 0, titleScale = 3;
    private static boolean walking = false;
    private static int ox, oz;
    private static double lateral;
    private static boolean pendingMenu = false;
    private static CameraType prevCam = null;

    public static void handle(ScenePacket p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.kind()) {
            case ScenePacket.BLACK -> {
                alpha = 1f;
                target = 1f;
                if (mc.screen instanceof NewYearScreen) mc.setScreen(null);
            }
            case ScenePacket.FADE_IN -> {
                target = 0f;
                speed = 0.007f;
            }
            case ScenePacket.FADE_OUT -> {
                target = 1f;
                speed = 0.02f;
            }
            case ScenePacket.SUBTITLE -> {
                subtitle = p.text();
                subTicks = p.a();
            }
            case ScenePacket.WALK_ON -> {
                walking = true;
                ox = p.a();
                oz = p.b();
                lateral = p.c() / 10.0;
                if (prevCam == null) prevCam = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case ScenePacket.WALK_OFF -> walking = false;
            case ScenePacket.TITLE -> {
                title = p.text();
                titleScale = Math.max(1, p.c());
            }
            case ScenePacket.RESET -> {
                walking = false;
                title = "";
                subtitle = "";
                target = 0f;
                speed = 0.02f;
                if (prevCam != null) {
                    mc.options.setCameraType(prevCam);
                    prevCam = null;
                }
            }
            case ScenePacket.MENU -> mc.setScreen(new NewYearScreen());
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        pendingMenu = true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        alpha = 0f;
        target = 0f;
        walking = false;
        title = "";
        subtitle = "";
        prevCam = null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (alpha < target) alpha = Math.min(target, alpha + speed);
        else if (alpha > target) alpha = Math.max(target, alpha - speed);
        if (subTicks > 0) subTicks--;
        if (pendingMenu && mc.player != null && mc.level != null && mc.screen == null) {
            pendingMenu = false;
            mc.setScreen(new NewYearScreen());
        }
        if (walking && mc.player != null) {
            LocalPlayer pl = mc.player;
            double rz = pl.getZ() - oz;
            double tx = ox + PathMath.centerX(rz + 5.0) + lateral;
            double dx = tx - pl.getX();
            float yaw = (float) (Mth.atan2(-dx, 5.0) * (180.0 / Math.PI));
            float cur = pl.getYRot();
            pl.setYRot(cur + Mth.wrapDegrees(yaw - cur) * 0.15f);
            pl.setXRot(Mth.lerp(0.1f, pl.getXRot(), 6f));
        }
    }

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent e) {
        if (walking) {
            e.getInput().forwardImpulse = 1.0f;
            e.getInput().leftImpulse = 0.0f;
            e.getInput().up = true;
            e.getInput().jumping = false;
        }
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        GuiGraphics g = e.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        if (alpha > 0.003f) {
            int a = (int) (Math.min(1f, alpha) * 255f);
            g.fill(0, 0, w, h, a << 24);
        }
        if (!title.isEmpty()) {
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(w / 2f, h / 2f - 20, 0);
            ps.scale(titleScale, titleScale, 1f);
            g.drawCenteredString(mc.font, title, 0, -4, 0xFFFFFFFF);
            ps.popPose();
        }
        if (subTicks > 0 && !subtitle.isEmpty()) {
            int idx = subtitle.indexOf(": ");
            Component c = idx > 0
                    ? Component.literal(subtitle.substring(0, idx + 2)).withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(subtitle.substring(idx + 2)).withStyle(ChatFormatting.WHITE))
                    : Component.literal(subtitle);
            int tw = mc.font.width(c);
            int x = (w - tw) / 2, y = h - 70;
            g.fill(x - 8, y - 5, x + tw + 8, y + 13, 0x99000000);
            g.drawString(mc.font, c, x, y, 0xFFFFFFFF);
        }
    }
}
