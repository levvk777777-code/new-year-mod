package com.newyear;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Клиентская часть катсцены: затемнение, камера кино, печатающиеся реплики со звуком, автоходьба. */
@EventBusSubscriber(modid = NewYear.MODID, value = Dist.CLIENT)
public class ClientScene {
    private static float alpha = 0f, target = 0f, speed = 0.02f;
    private static String title = "";
    private static int titleScale = 3;

    // реплики (печатная машинка + звук как в Undertale)
    private static String subName = "", subMsg = "";
    private static int revealed = 0, typeTimer = 0, hold = 0;
    private static boolean subActive = false;
    private static float subPitch = 1f;

    private static boolean sceneActive = false, walking = false, camOn = false;
    private static double lateral;
    private static boolean pendingMenu = false;

    // кинокамера
    private static ArmorStand camEnt;
    private static double camX, camY, camZ;
    private static float camYaw;
    private static boolean camInit;

    public static String title() {
        return title;
    }

    public static void handle(ScenePacket p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.kind()) {
            case ScenePacket.BLACK -> {
                sceneActive = true;
                alpha = 1f;
                target = 1f;
                if (!(mc.screen instanceof NewYearScreen)) mc.setScreen(new NewYearScreen());
                if (mc.screen instanceof NewYearScreen s) s.setPrep();
            }
            case ScenePacket.FADE_IN -> {
                target = 0f;
                speed = 0.007f;
                if (mc.screen instanceof NewYearScreen) mc.setScreen(null);
                camOn = true;
                camInit = false;
            }
            case ScenePacket.FADE_OUT -> {
                target = 1f;
                speed = 0.02f;
            }
            case ScenePacket.SUBTITLE -> {
                String t = p.text();
                int idx = t.indexOf(": ");
                subName = idx > 0 ? t.substring(0, idx + 2) : "";
                subMsg = idx > 0 ? t.substring(idx + 2) : t;
                subPitch = p.b() / 100f;
                revealed = 0;
                typeTimer = 0;
                hold = -1;
                subActive = true;
            }
            case ScenePacket.WALK_ON -> {
                walking = true;
                lateral = p.c() / 10.0;
            }
            case ScenePacket.WALK_OFF -> walking = false;
            case ScenePacket.TITLE -> {
                title = p.text();
                titleScale = Math.max(1, p.c());
            }
            case ScenePacket.RESET -> {
                sceneActive = false;
                walking = false;
                camOn = false;
                title = "";
                subActive = false;
                alpha = 0f;
                target = 0f;
                speed = 0.02f;
                stopCamera(mc);
                mc.setScreen(new NewYearScreen());
            }
            case ScenePacket.MENU -> mc.setScreen(new NewYearScreen());
            default -> {
            }
        }
    }

    private static void stopCamera(Minecraft mc) {
        if (camEnt != null) {
            camEnt.discard();
            camEnt = null;
        }
        if (mc.player != null) mc.setCameraEntity(mc.player);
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
        sceneActive = false;
        camOn = false;
        camEnt = null;
        title = "";
        subActive = false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (alpha < target) alpha = Math.min(target, alpha + speed);
        else if (alpha > target) alpha = Math.max(target, alpha - speed);
        if (pendingMenu && mc.player != null && mc.level != null && mc.screen == null) {
            pendingMenu = false;
            mc.setScreen(new NewYearScreen());
        }
        tickSubtitle(mc);
        if (walking && mc.player != null) {
            LocalPlayer pl = mc.player;
            double tx = PathMath.centerX(pl.getZ() + 5.0) + lateral;
            double dx = tx - pl.getX();
            float yaw = (float) (Mth.atan2(-dx, 5.0) * (180.0 / Math.PI));
            float cur = pl.getYRot();
            pl.setYRot(cur + Mth.wrapDegrees(yaw - cur) * 0.15f);
            pl.setXRot(Mth.lerp(0.1f, pl.getXRot(), 6f));
        }
        updateCamera(mc);
    }

    private static void tickSubtitle(Minecraft mc) {
        if (!subActive) return;
        if (revealed < subMsg.length()) {
            typeTimer++;
            if (typeTimer >= 2) {
                typeTimer = 0;
                revealed++;
                char c = subMsg.charAt(revealed - 1);
                if (c != ' ') {
                    float pitch = subPitch + (mc.level != null ? (mc.level.random.nextFloat() - 0.5f) * 0.1f : 0f);
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), pitch, 0.5f));
                }
                if (revealed >= subMsg.length()) hold = 80;
            }
        } else if (hold > 0) {
            hold--;
            if (hold == 0) subActive = false;
        }
    }

    private static void updateCamera(Minecraft mc) {
        if (!camOn || mc.level == null || mc.player == null) return;
        if (camEnt == null || camEnt.level() != mc.level || camEnt.isRemoved()) {
            camEnt = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
            camEnt.setInvisible(true);
            camEnt.setNoGravity(true);
            camEnt.noPhysics = true;
            camEnt.setId(-1234567);
            mc.level.addEntity(camEnt);
            camInit = false;
        }
        if (mc.getCameraEntity() != camEnt) mc.setCameraEntity(camEnt);

        double sx = 0, sy = 0, sz = 0;
        int n = 0;
        for (AbstractClientPlayer pl : mc.level.players()) {
            sx += pl.getX();
            sy += pl.getY();
            sz += pl.getZ();
            n++;
        }
        if (n == 0) return;
        double cx = sx / n, cy = sy / n, cz = sz / n;

        double tang = PathMath.centerX(cz + 1) - PathMath.centerX(cz);
        double len = Math.sqrt(tang * tang + 1.0);
        double dirX = tang / len, dirZ = 1.0 / len;
        double perpX = dirZ, perpZ = -dirX;
        // спереди-сбоку в лесу, потом плавно переходим назад-сбоку, чтобы видеть замок
        double t = Mth.clamp((cz - 108.0) / 10.0, 0.0, 1.0);
        double f = Mth.lerp(t, 4.2, -5.0);
        double lat = 2.6;
        double wx = cx + dirX * f + perpX * lat;
        double wz = cz + dirZ * f + perpZ * lat;
        double wy = cy + 1.5;
        if (!camInit) {
            camX = wx;
            camY = wy;
            camZ = wz;
            camInit = true;
        } else {
            camX += (wx - camX) * 0.12;
            camY += (wy - camY) * 0.12;
            camZ += (wz - camZ) * 0.12;
        }
        camEnt.setPos(camX, camY - camEnt.getEyeHeight(), camZ);

        double tx = cx + dirX * (f < 0 ? 2.0 : 0.0);
        double tz = cz + dirZ * (f < 0 ? 2.0 : 0.0);
        double ddx = tx - camX, ddy = (cy + 1.0) - camY, ddz = tz - camZ;
        double hd = Math.sqrt(ddx * ddx + ddz * ddz);
        float yaw = (float) (Mth.atan2(-ddx, ddz) * (180.0 / Math.PI));
        float pitch = (float) (-(Mth.atan2(ddy, hd) * (180.0 / Math.PI)));
        camYaw = camInit ? camYaw + Mth.wrapDegrees(yaw - camYaw) : yaw;
        camEnt.setYRot(camYaw);
        camEnt.setXRot(pitch);
        camEnt.setYHeadRot(camYaw);
    }

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent e) {
        if (walking) {
            e.getInput().forwardImpulse = 0.5f;
            e.getInput().leftImpulse = 0.0f;
            e.getInput().up = true;
            e.getInput().jumping = false;
        }
    }

    @SubscribeEvent
    public static void onLayer(RenderGuiLayerEvent.Pre e) {
        if (sceneActive && "minecraft".equals(e.getName().getNamespace())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent e) {
        if (sceneActive) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScreenOpen(ScreenEvent.Opening e) {
        if (sceneActive && e.getNewScreen() instanceof PauseScreen) e.setCanceled(true);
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
        if (!title.isEmpty() && mc.screen == null) {
            PoseStack ps = g.pose();
            ps.pushPose();
            ps.translate(w / 2f, h / 2f - 20, 0);
            ps.scale(titleScale, titleScale, 1f);
            g.drawCenteredString(mc.font, title, 0, -4, 0xFFFFFFFF);
            ps.popPose();
        }
        if (subActive && !subMsg.isEmpty()) {
            Component full = Component.literal(subName).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(subMsg));
            int tw = mc.font.width(full);
            int x = (w - tw) / 2, y = h - 70;
            g.fill(x - 8, y - 5, x + tw + 8, y + 13, 0x99000000);
            Component shown = Component.literal(subName).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(subMsg.substring(0, Math.min(revealed, subMsg.length()))).withStyle(ChatFormatting.WHITE));
            g.drawString(mc.font, shown, x, y, 0xFFFFFFFF);
        }
    }
}
