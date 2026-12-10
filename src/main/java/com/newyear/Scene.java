package com.newyear;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серверная часть катсцены: сборка декораций, телепорт, диалоги, финал. */
@EventBusSubscriber(modid = NewYear.MODID)
public class Scene {
    private static Scene active;

    private enum Phase { PREP, FADEIN, WALK, KNOCK, FADEOUT, TITLE }

    private record Saved(ServerLevel level, double x, double y, double z, float yRot, float xRot) {}

    private static final int[] LINE_Z = {25, 55, 85, 108};
    private static final String[] LINES = {
            "Ты точно уверен, что это здесь?",
            "Уверен. Почти пришли.",
            "А кто тебе вообще отправил это приглашение?",
            "Не знаю. Просто лежало в почтовом ящике."
    };

    private final MinecraftServer server;
    private final ServerLevel level;
    private final List<UUID> ids = new ArrayList<>();
    private final Map<UUID, Saved> saved = new HashMap<>();
    private final int ox, oy = 200, oz;
    private final SceneBuilder builder;
    private final boolean prevSpawning;
    private final long prevTime;
    private Phase phase = Phase.PREP;
    private int timer = 0;
    private int lineIdx = 0;
    private boolean wallBroken = false;

    private Scene(MinecraftServer server, List<ServerPlayer> players) {
        this.server = server;
        this.level = server.overworld();
        BlockPos sp = level.getSharedSpawnPos();
        this.ox = sp.getX() + 20000;
        this.oz = sp.getZ();
        this.builder = new SceneBuilder(level, ox, oy, oz);
        this.prevSpawning = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        this.prevTime = level.getDayTime();
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        for (ServerPlayer p : players) {
            ids.add(p.getUUID());
            saved.put(p.getUUID(), new Saved(p.serverLevel(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()));
            p.setInvulnerable(true);
        }
        sendAll(ScenePacket.of(ScenePacket.BLACK));
        sendAll(new ScenePacket(ScenePacket.TITLE, "Подготовка... 0%", 0, 0, 2));
    }

    public static void requestStart(ServerPlayer p, boolean withFriends) {
        if (active != null) {
            p.sendSystemMessage(Component.literal("История уже идёт."));
            return;
        }
        MinecraftServer server = p.server;
        List<ServerPlayer> list = new ArrayList<>();
        list.add(p);
        if (withFriends) {
            for (ServerPlayer o : server.getPlayerList().getPlayers()) {
                if (o != p && list.size() < 5) list.add(o);
            }
        }
        active = new Scene(server, list);
    }

    public static void abort() {
        if (active != null) active.finish();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (active != null) active.tick();
    }

    private List<ServerPlayer> players() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private void sendAll(ScenePacket pk) {
        for (ServerPlayer p : players()) PacketDistributor.sendToPlayer(p, pk);
    }

    private void tick() {
        List<ServerPlayer> ps = players();
        if (ps.isEmpty()) {
            finish();
            return;
        }
        if (phase != Phase.PREP) {
            level.setWeatherParameters(6000, 0, false, false);
        }
        if (phase == Phase.FADEIN || phase == Phase.WALK || phase == Phase.KNOCK) {
            if (timer % 2 == 0) {
                for (ServerPlayer p : ps) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 3, p.getZ(), 30, 8, 3, 8, 0.02);
                }
            }
        }
        timer++;
        switch (phase) {
            case PREP -> tickPrep(ps);
            case FADEIN -> {
                if (timer >= 150) {
                    int n = ps.size();
                    for (int i = 0; i < n; i++) {
                        int off10 = (int) Math.round((i - (n - 1) / 2.0) * 9.0);
                        PacketDistributor.sendToPlayer(ps.get(i), new ScenePacket(ScenePacket.WALK_ON, "", ox, oz, off10));
                    }
                    phase = Phase.WALK;
                    timer = 0;
                }
            }
            case WALK -> tickWalk(ps);
            case KNOCK -> {
                BlockPos door = new BlockPos(ox, oy + 3, oz + PathMath.DOOR_Z);
                if (timer == 20 || timer == 45 || timer == 70) {
                    level.playSound(null, door, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 2.0F, 0.8F);
                }
                if (timer >= 130) {
                    sendAll(ScenePacket.of(ScenePacket.FADE_OUT));
                    phase = Phase.FADEOUT;
                    timer = 0;
                }
            }
            case FADEOUT -> {
                if (timer >= 70) {
                    sendAll(new ScenePacket(ScenePacket.TITLE, "Конец 1 части", 0, 0, 3));
                    phase = Phase.TITLE;
                    timer = 0;
                }
            }
            case TITLE -> {
                if (timer >= 120) finish();
            }
        }
    }

    private void tickPrep(List<ServerPlayer> ps) {
        long end = System.nanoTime() + 30_000_000L;
        boolean done;
        do {
            done = builder.step();
        } while (!done && System.nanoTime() < end);
        if (timer % 10 == 0 && !done) {
            int pct = builder.done * 100 / Math.max(1, builder.total);
            sendAll(new ScenePacket(ScenePacket.TITLE, "Подготовка... " + pct + "%", 0, 0, 2));
        }
        if (done) {
            level.setDayTime(12500);
            level.setWeatherParameters(6000, 0, false, false);
            int n = ps.size();
            for (int i = 0; i < n; i++) {
                double off = (i - (n - 1) / 2.0) * 0.9;
                ps.get(i).teleportTo(level, ox + PathMath.centerX(2) + off + 0.5, oy + 1, oz + 2.5, 0.0F, 8.0F);
            }
            sendAll(new ScenePacket(ScenePacket.TITLE, "", 0, 0, 1));
            sendAll(ScenePacket.of(ScenePacket.FADE_IN));
            phase = Phase.FADEIN;
            timer = 0;
        }
    }

    private void tickWalk(List<ServerPlayer> ps) {
        double lead = -1000;
        for (ServerPlayer p : ps) lead = Math.max(lead, p.getZ() - oz);
        if (lineIdx < LINE_Z.length && lead >= LINE_Z[lineIdx]) {
            say(ps, lineIdx);
            lineIdx++;
        }
        if (!wallBroken && lead >= PathMath.WALL_Z - 5) {
            wallBroken = true;
            for (int rx = -2; rx <= 2; rx++)
                for (int ry = 1; ry <= 4; ry++)
                    for (int rz = PathMath.WALL_Z; rz <= PathMath.WALL_Z + 2; rz++)
                        level.destroyBlock(new BlockPos(ox + rx, oy + ry, oz + rz), false);
        }
        if (lead >= PathMath.DOOR_Z - 3) {
            sendAll(ScenePacket.of(ScenePacket.WALK_OFF));
            phase = Phase.KNOCK;
            timer = 0;
        }
    }

    private void say(List<ServerPlayer> ps, int idx) {
        int n = ps.size();
        String name;
        if (n >= 3) {
            int[] who = {0, 1, 2, 1};
            name = ps.get(who[idx]).getGameProfile().getName();
        } else if (n == 2) {
            int[] who = {0, 1, 0, 1};
            name = ps.get(who[idx]).getGameProfile().getName();
        } else {
            name = idx % 2 == 0 ? "Ты" : "Голос в голове";
        }
        sendAll(new ScenePacket(ScenePacket.SUBTITLE, name + ": " + LINES[idx], 110, 0, 0));
    }

    private void finish() {
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(prevSpawning, server);
        if (phase != Phase.PREP) level.setDayTime(prevTime);
        for (ServerPlayer p : players()) {
            Saved s = saved.get(p.getUUID());
            p.setInvulnerable(false);
            if (s != null) p.teleportTo(s.level(), s.x(), s.y(), s.z(), s.yRot(), s.xRot());
            PacketDistributor.sendToPlayer(p, ScenePacket.of(ScenePacket.RESET));
        }
        active = null;
    }
}
