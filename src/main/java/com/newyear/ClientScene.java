package com.newyear;

import com.mojang.blaze3d.vertex.PoseStack;

import org.lwjgl.glfw.GLFW;

import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Клиентская часть катсцены: вид от первого лица, затемнение, реплики со звуком, автоходьба, письмо. */
@EventBusSubscriber(modid = NewYear.MODID, value = Dist.CLIENT)
public class ClientScene {
    private static final float LOOK_LIMIT = 75f;

    private static float alpha = 0f, target = 0f, speed = 0.02f;
    private static String title = "";
    private static int titleScale = 3;

    private static String subName = "", subMsg = "";
    private static int revealed = 0, typeTimer = 0, hold = 0;
    private static boolean subActive = false;
    private static float subPitch = 1f;

    private static boolean sceneActive = false, walking = false, pov = false;
    private static double lateral;
    private static CameraType prevCam = null;
    private static boolean letterHint = false;
    private static boolean cutscene = false;
    private static double[] lookT = null;
    private static boolean lookLimited = false;
    private static int lookTicks = 0;
    private static float lookSpeed = 0.1f;
    private static boolean camOn = false, camInit = false;
    private static final double[] camTarget = new double[6], camCur = new double[6];
    private static float camLerp = 0.1f;
    private static String task = "";
    private static int slip = 0, boost = 0, lastSide = 0, clock = 0;
    private static boolean prevL, prevR;
    private static final java.util.ArrayDeque<Integer> presses = new java.util.ArrayDeque<>();
    private static int flash = 0, flashMax = 1, flicker = 0, backstep = 0, ropeLock = 0, tumble = 0;

    /** Пока true, стартовое меню возвращается после закрытия паузы/других экранов. */
    public static boolean menuLocked = false;

    public static String title() {
        return title;
    }

    public static void openLetter() {
        Minecraft.getInstance().setScreen(new LetterScreen());
    }

    public static void letterClosed() {
        letterHint = false;
    }

    public static void handle(ScenePacket p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.kind()) {
            case ScenePacket.BLACK -> {
                sceneActive = true;
                cutscene = true;
                menuLocked = false;
                alpha = 1f;
                target = 1f;
                if (!(mc.screen instanceof NewYearScreen)) mc.setScreen(new NewYearScreen());
                if (mc.screen instanceof NewYearScreen s) s.setPrep();
            }
            case ScenePacket.FADE_IN -> {
                target = 0f;
                speed = p.a() > 0 ? p.a() / 1000f : 0.007f;
                if (mc.screen instanceof NewYearScreen) mc.setScreen(null);
                if (prevCam == null) prevCam = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                pov = true;
            }
            case ScenePacket.FADE_OUT -> {
                target = 1f;
                speed = p.a() > 0 ? p.a() / 1000f : 0.02f;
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
                lookLimited = p.b() == 1;
            }
            case ScenePacket.WALK_OFF -> walking = false;
            case ScenePacket.TITLE -> {
                title = p.text();
                titleScale = Math.max(1, p.c());
            }
            case ScenePacket.LETTER -> letterHint = true;
            case ScenePacket.LOOK -> {
                if (p.text().isEmpty()) lookT = null;
                else {
                    String[] t = p.text().split(";");
                    lookT = new double[]{Double.parseDouble(t[0]), Double.parseDouble(t[1]), Double.parseDouble(t[2])};
                    lookSpeed = Float.parseFloat(t[3]);
                    lookTicks = 45;
                }
            }
            case ScenePacket.CAM -> {
                String[] t = p.text().split(";");
                for (int i = 0; i < 6; i++) camTarget[i] = Double.parseDouble(t[i]);
                camLerp = Float.parseFloat(t[6]);
                if (!camOn) {
                    camOn = true;
                    camInit = false;
                }
                mc.options.setCameraType(p.a() == 1 ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            }
            case ScenePacket.CAM_OFF -> {
                camOn = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case ScenePacket.TASK -> task = p.text();
            case ScenePacket.FLASH -> {
                flash = p.b() > 0 ? p.b() : p.a();
                flashMax = Math.max(1, flash);
            }
            case ScenePacket.CUTSCENE -> cutscene = p.a() == 1;
            case ScenePacket.GAME -> mc.setScreen(MiniGames.make(p.a()));
            case ScenePacket.BACKSTEP -> backstep = p.a();
            case ScenePacket.FLICKER -> flicker = p.a();
            case ScenePacket.SLIP -> slip = 30;
            case ScenePacket.RESET -> {
                sceneActive = false;
                cutscene = false;
                lookT = null;
                lookLimited = false;
                lookTicks = 0;
                camOn = false;
                task = "";
                flash = 0;
                flicker = 0;
                backstep = 0;
                menuLocked = false;
                walking = false;
                pov = false;
                letterHint = false;
                title = "";
                subActive = false;
                alpha = 0f;
                target = 0f;
                speed = 0.02f;
                if (prevCam != null) {
                    mc.options.setCameraType(prevCam);
                    prevCam = null;
                }
                mc.setScreen(null);
            }
            case ScenePacket.MENU -> {
                menuLocked = true;
                mc.setScreen(new NewYearScreen());
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        menuLocked = true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        alpha = 0f;
        target = 0f;
        walking = false;
        sceneActive = false;
        cutscene = false;
        camOn = false;
        lookT = null;
        task = "";
        pov = false;
        menuLocked = false;
        letterHint = false;
        title = "";
        subActive = false;
        prevCam = null;
    }

    private static boolean inSqueeze(double z) {
        return z >= PathMath.WALL_Z - 1.5 && z <= PathMath.COURT_Z + 0.5;
    }

    private static float pathYaw(double z) {
        double tang = PathMath.centerX(z + 1) - PathMath.centerX(z);
        return (float) Math.toDegrees(Mth.atan2(-tang, 1.0));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (alpha < target) alpha = Math.min(target, alpha + speed);
        else if (alpha > target) alpha = Math.max(target, alpha - speed);
        if (menuLocked && !sceneActive && mc.player != null && mc.level != null && mc.screen == null) {
            mc.setScreen(new NewYearScreen());
        }
        tickSubtitle(mc);
        if (flash > 0) flash--;
        if (flicker > 0) flicker--;
        if (backstep > 0) backstep--;
        if (ropeLock > 0) ropeLock--;
        if (tumble > 0) tumble--;
        if (slip > 0) slip--;
        clock++;
        if (lookT != null && mc.player != null) {
            LocalPlayer pl = mc.player;
            double dx = lookT[0] - pl.getX(), dy = lookT[1] - pl.getEyeY(), dz = lookT[2] - pl.getZ();
            double hd = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Mth.atan2(-dx, dz) * (180.0 / Math.PI));
            float pitch = (float) (-(Mth.atan2(dy, hd) * (180.0 / Math.PI)));
            pl.setYRot(pl.getYRot() + Mth.wrapDegrees(yaw - pl.getYRot()) * lookSpeed);
            pl.setXRot(pl.getXRot() + Mth.wrapDegrees(pitch - pl.getXRot()) * lookSpeed);
            pl.yRotO = pl.getYRot();
            pl.xRotO = pl.getXRot();
            if (--lookTicks <= 0) lookT = null;
        }
        if (camOn) {
            if (!camInit) {
                for (int i = 0; i < 6; i++) camCur[i] = camTarget[i];
                camInit = true;
            } else {
                for (int i = 0; i < 6; i++) camCur[i] += (camTarget[i] - camCur[i]) * camLerp;
            }
        }
        if (walking && lookLimited && lookT == null && !camOn && mc.player != null) {
            // взгляд свободный, но назад посмотреть нельзя
            LocalPlayer pl = mc.player;
            float yawPath = pathYaw(pl.getZ());
            float diff = Mth.wrapDegrees(pl.getYRot() - yawPath);
            if (diff > LOOK_LIMIT) {
                pl.setYRot(yawPath + LOOK_LIMIT);
                pl.yRotO = pl.getYRot();
            } else if (diff < -LOOK_LIMIT) {
                pl.setYRot(yawPath - LOOK_LIMIT);
                pl.yRotO = pl.getYRot();
            }
            pl.setXRot(Mth.clamp(pl.getXRot(), -45f, 55f));
            pl.xRotO = pl.getXRot();
        }
        squeezeEffects(mc);
    }

    /** Протискивание сквозь ветки: листья летят вокруг игроков, тихий шорох. */
    private static void squeezeEffects(Minecraft mc) {
        if (!pov || mc.level == null) return;
        BlockParticleOption leaf = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_LEAVES.defaultBlockState());
        for (AbstractClientPlayer pl : mc.level.players()) {
            if (!inSqueeze(pl.getZ())) continue;
            for (int i = 0; i < 2; i++) {
                mc.level.addParticle(leaf, pl.getX() + (mc.level.random.nextDouble() - 0.5), pl.getY() + 0.3 + mc.level.random.nextDouble() * 1.4,
                        pl.getZ() + (mc.level.random.nextDouble() - 0.5), 0, 0.02, 0);
            }
            if (mc.level.getGameTime() % 5 == 0) {
                mc.level.playLocalSound(pl.getX(), pl.getY(), pl.getZ(), SoundType.GRASS.getStepSound(), SoundSource.AMBIENT, 0.35f, 0.6f, false);
            }
        }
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
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), pitch, 0.3f));
                }
                if (revealed >= subMsg.length()) hold = 80;
            }
        } else if (hold > 0) {
            hold--;
            if (hold == 0) subActive = false;
        }
    }

    /** Автоходьба по тропинке в сторону, куда нужно, независимо от того, куда смотрит игрок. */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        LocalPlayer pl = mc.player;
        if (slip > 0) {
            e.getInput().forwardImpulse = 0f;
            e.getInput().leftImpulse = 0f;
            e.getInput().jumping = false;
            return;
        }
        if (backstep > 0) {
            e.getInput().forwardImpulse = -0.5f;
            e.getInput().leftImpulse = 0f;
            return;
        }
        if (!walking) {
            ropeInput(e, pl);
            return;
        }
        boolean sq = inSqueeze(pl.getZ());
        double lat = sq ? lateral * 0.1 : lateral;
        double tx = PathMath.centerX(pl.getZ() + 5.0) + 0.5 + lat;
        double dx = tx - pl.getX();
        double yawT = Math.toDegrees(Mth.atan2(-dx, 5.0));
        double d = Math.toRadians(Mth.wrapDegrees((float) (yawT - pl.getYRot())));
        float v = sq ? 0.25f : 0.4f;
        e.getInput().forwardImpulse = (float) (v * Math.cos(d));
        e.getInput().leftImpulse = (float) (-v * Math.sin(d));
        e.getInput().up = true;
        e.getInput().jumping = false;
    }

    /** Верёвка: W вверх, S вниз, либо A и D по очереди. Слишком быстро жать A/D нельзя: упадёшь кубарем (урона нет). */
    private static void ropeInput(MovementInputUpdateEvent e, LocalPlayer pl) {
        var in = e.getInput();
        boolean pressL = in.left && !prevL, pressR = in.right && !prevR;
        prevL = in.left;
        prevR = in.right;
        if (ropeLock > 0 || !pl.onClimbable()) return;
        if (in.jumping && boost == 0) {
            double yaw = Math.toRadians(pl.getYRot());
            pl.setDeltaMovement(Math.sin(yaw) * 0.35, 0.42, -Math.cos(yaw) * 0.35);
            ropeLock = 12;
            return;
        }
        if (pressL || pressR) {
            int side = pressL ? 1 : 2;
            if (side != lastSide) {
                lastSide = side;
                boost = 6;
                presses.addLast(clock);
                while (!presses.isEmpty() && clock - presses.peekFirst() > 20) presses.removeFirst();
                if (presses.size() > 7) {
                    double yaw = Math.toRadians(pl.getYRot());
                    double sx = Math.cos(yaw) * (pressL ? 1 : -1), sz = Math.sin(yaw) * (pressL ? 1 : -1);
                    pl.setPos(pl.getX() + sx * 0.9, pl.getY(), pl.getZ() + sz * 0.9);
                    pl.setDeltaMovement(sx * 0.3, -0.4, sz * 0.3);
                    tumble = 30;
                    ropeLock = 40;
                    presses.clear();
                    boost = 0;
                    return;
                }
            }
        }
        in.forwardImpulse = 0f;
        in.leftImpulse = 0f;
        if (in.up || boost > 0) {
            in.jumping = true;
            if (boost > 0) boost--;
        } else if (in.down) {
            in.shiftKeyDown = false;
            pl.setDeltaMovement(0, -0.18, 0);
        } else in.shiftKeyDown = true;
    }

    /** Мышка работает, но плавно и без разворота назад. */
    @SubscribeEvent
    public static void onTurn(CalculatePlayerTurnEvent e) {
        if (lookT != null) e.setMouseSensitivity(0.0);
        else if (walking && lookLimited) {
            e.setCinematicCameraEnabled(true);
            e.setMouseSensitivity(e.getMouseSensitivity() * 0.7);
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (camOn && camInit) {
            e.getCamera().setPosition(camCur[0], camCur[1], camCur[2]);
            double dx = camCur[3] - camCur[0], dy = camCur[4] - camCur[1], dz = camCur[5] - camCur[2];
            double hd = Math.sqrt(dx * dx + dz * dz);
            e.setYaw((float) (Mth.atan2(-dx, dz) * (180.0 / Math.PI)));
            e.setPitch((float) (-(Mth.atan2(dy, hd) * (180.0 / Math.PI))));
            return;
        }
        if (walking && lookLimited && lookT == null) {
            float yawPath = pathYaw(mc.player.getZ());
            float diff = Mth.clamp(Mth.wrapDegrees(e.getYaw() - yawPath), -LOOK_LIMIT, LOOK_LIMIT);
            e.setYaw(yawPath + diff);
            e.setPitch(Mth.clamp(e.getPitch(), -45f, 55f));
        }
        if (slip > 0) {
            float k = slip > 22 ? (30 - slip) / 8f : (slip < 8 ? slip / 8f : 1f);
            e.setPitch(Mth.lerp(k, e.getPitch(), -80f));
            e.setRoll(k * 12f);
            return;
        }
        if (tumble > 0) e.setRoll(tumble * 16f);
        else if (inSqueeze(mc.player.getZ()) && mc.level != null) {
            e.setRoll((float) (Math.sin((mc.level.getGameTime() + e.getPartialTick()) * 0.35) * 1.4));
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getKey() != GLFW.GLFW_KEY_X || e.getAction() != GLFW.GLFW_PRESS || mc.screen != null || mc.player == null) return;
        if (letterHint) {
            mc.setScreen(new LetterScreen());
            return;
        }
        HitResult hr = mc.hitResult;
        if (hr instanceof BlockHitResult b && hr.getType() == HitResult.Type.BLOCK
                && mc.level != null && mc.level.getBlockState(b.getBlockPos()).is(Blocks.GOLD_BLOCK)) {
            PacketDistributor.sendToServer(new ActionPacket(1, b.getBlockPos().getX(), b.getBlockPos().getY(), b.getBlockPos().getZ()));
        }
    }

    @SubscribeEvent
    public static void onLayer(RenderGuiLayerEvent.Pre e) {
        if (cutscene && "minecraft".equals(e.getName().getNamespace())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent e) {
        if (cutscene && (alpha > 0.5f || camOn)) e.setCanceled(true);
    }

    /** Меню паузы до и во время сцены показывает чёрный фон, а не мир за ним. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre e) {
        if ((menuLocked || cutscene) && e.getScreen() instanceof PauseScreen) {
            e.getGuiGraphics().fill(0, 0, e.getScreen().width, e.getScreen().height, 0xFF000000);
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
        if (!title.isEmpty() && mc.screen == null) {
            String[] tl = title.split("\n");
            PoseStack ps = g.pose();
            for (int i = 0; i < tl.length; i++) {
                ps.pushPose();
                ps.translate(w / 2f, h / 2f - 40 + i * (titleScale * 12 + 4), 0);
                ps.scale(i == 0 ? titleScale : Math.max(1, titleScale - 1), i == 0 ? titleScale : Math.max(1, titleScale - 1), 1f);
                g.drawCenteredString(mc.font, tl[i], 0, -4, 0xFFFFFFFF);
                ps.popPose();
            }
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
        if (flash > 0) {
            int fa = (int) (255f * flash / flashMax);
            g.fill(0, 0, w, h, (fa << 24) | 0xFFFFFF);
        }
        if (flicker > 0 && (flicker / 4) % 2 == 0) g.fill(0, 0, w, h, 0xFF000000);
        if (!task.isEmpty() && mc.screen == null) {
            String[] lines = task.split("\n");
            int maxw = 0;
            for (String ln : lines) maxw = Math.max(maxw, mc.font.width(ln));
            g.fill(w - maxw - 16, 6, w - 4, 12 + lines.length * 11, 0x99000000);
            for (int i = 0; i < lines.length; i++)
                g.drawString(mc.font, lines[i], w - maxw - 10, 10 + i * 11, i == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
        }
        if (letterHint && mc.screen == null) {
            String t = "Нажмите X, чтобы посмотреть";
            int tw = mc.font.width(t);
            g.fill(w - tw - 20, h - 32, w - 6, h - 8, 0x99000000);
            g.drawString(mc.font, t, w - tw - 13, h - 24, 0xFFFFFFFF);
        }
    }
}
