package com.newyear;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серверная часть катсцены: отдельное измерение, сборка, телепорт, диалоги, финал. */
@EventBusSubscriber(modid = NewYear.MODID)
public class Scene {
    public static final ResourceKey<Level> DIM =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "scene"));

    private static Scene active;

    private enum Phase { PREP, FADEIN, WALK, KNOCK, FADEOUT, TITLE }

    private record Saved(ServerLevel level, double x, double y, double z, float yRot, float xRot) {}

    private static final int[] LINE_Z = {18, 40, 62, 84};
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
    private final int oy = 64;
    private final SceneBuilder builder;
    private final int prevTick;
    private final boolean[] opened = new boolean[PathMath.COURT_Z - PathMath.WALL_Z];
    private Phase phase = Phase.PREP;
    private int timer = 0;
    private int lineIdx = 0;

    private Scene(MinecraftServer server, ServerLevel level, List<ServerPlayer> players) {
        this.server = server;
        this.level = level;
        this.builder = new SceneBuilder(level, 0, oy, 0);
        // чтобы фонари и светящиеся блоки не растапливали снег
        this.prevTick = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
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
        ServerLevel lvl = server.getLevel(DIM);
        if (lvl == null) {
            p.sendSystemMessage(Component.literal("Измерение New Year не найдено. Перезапусти мир."));
            return;
        }
        List<ServerPlayer> list = new ArrayList<>();
        list.add(p);
        if (withFriends) {
            for (ServerPlayer o : server.getPlayerList().getPlayers()) {
                if (o != p && list.size() < 5) list.add(o);
            }
        }
        active = new Scene(server, lvl, list);
    }

    public static boolean isActive() {
        return active != null;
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
        if (phase == Phase.FADEIN || phase == Phase.WALK || phase == Phase.KNOCK) {
            if (timer % 2 == 0) {
                for (ServerPlayer p : ps) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 3, p.getZ(), 40, 9, 4, 9, 0.02);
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
                        PacketDistributor.sendToPlayer(ps.get(i), new ScenePacket(ScenePacket.WALK_ON, "", 0, 0, off10));
                    }
                    phase = Phase.WALK;
                    timer = 0;
                }
            }
            case WALK -> tickWalk(ps);
            case KNOCK -> {
                BlockPos door = new BlockPos(0, oy + 3, PathMath.DOOR_Z);
                if (timer == 50 || timer == 68 || timer == 86) {
                    level.playSound(null, 0.5, oy + 3, PathMath.DOOR_Z, SoundType.WOOD.getHitSound(), SoundSource.MASTER, 4.0F, 0.9F);
                    level.playSound(null, 0.5, oy + 3, PathMath.DOOR_Z, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.MASTER, 3.0F, 0.6F);
                    for (ServerPlayer p : ps) p.swing(InteractionHand.MAIN_HAND, true);
                }
                if (timer >= 170) {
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
            int n = ps.size();
            for (int i = 0; i < n; i++) {
                double off = (i - (n - 1) / 2.0) * 0.9;
                ps.get(i).teleportTo(level, PathMath.centerX(2) + off + 0.5, oy + 1, 2.5, 0.0F, 8.0F);
            }
            sendAll(new ScenePacket(ScenePacket.TITLE, "", 0, 0, 1));
            sendAll(ScenePacket.of(ScenePacket.FADE_IN));
            phase = Phase.FADEIN;
            timer = 0;
        }
    }

    private void tickWalk(List<ServerPlayer> ps) {
        double lead = -1000;
        for (ServerPlayer p : ps) lead = Math.max(lead, p.getZ());
        if (lineIdx < LINE_Z.length && lead >= LINE_Z[lineIdx]) {
            say(ps, lineIdx);
            lineIdx++;
        }
        // стена веток раздвигается мягко, по слою, прямо перед первым игроком
        for (int i = 0; i < opened.length; i++) {
            int rz = PathMath.WALL_Z + i;
            if (!opened[i] && lead >= rz - 3.5) {
                opened[i] = true;
                openSlice(rz);
            }
        }
        if (lead >= PathMath.DOOR_Z - 5) {
            sendAll(ScenePacket.of(ScenePacket.WALK_OFF));
            phase = Phase.KNOCK;
            timer = 0;
        }
    }

    private void openSlice(int rz) {
        for (int rx = -1; rx <= 1; rx++)
            for (int ry = 1; ry <= 3; ry++)
                level.setBlock(new BlockPos(rx, oy + ry, rz), Blocks.AIR.defaultBlockState(), 2);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_LEAVES.defaultBlockState()),
                0.5, oy + 2.0, rz + 0.5, 6, 1.5, 0.8, 0.3, 0.01);
        level.playSound(null, new BlockPos(0, oy + 2, rz), SoundType.GRASS.getStepSound(),
                SoundSource.AMBIENT, 0.5F, 0.55F);
    }

    private void say(List<ServerPlayer> ps, int idx) {
        int n = ps.size();
        String name;
        float pitch;
        float[] pitches = {1.0F, 1.3F, 0.8F};
        if (n >= 3) {
            int[] who = {0, 1, 2, 1};
            name = ps.get(who[idx]).getGameProfile().getName();
            pitch = pitches[who[idx]];
        } else if (n == 2) {
            int[] who = {0, 1, 0, 1};
            name = ps.get(who[idx]).getGameProfile().getName();
            pitch = pitches[who[idx]];
        } else {
            name = idx % 2 == 0 ? "Ты" : "Голос в голове";
            pitch = idx % 2 == 0 ? 1.0F : 0.7F;
        }
        sendAll(new ScenePacket(ScenePacket.SUBTITLE, name + ": " + LINES[idx], 0, Math.round(pitch * 100), 0));
    }

    private void finish() {
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(prevTick, server);
        builder.release();
        for (ServerPlayer p : players()) {
            Saved s = saved.get(p.getUUID());
            p.setInvulnerable(false);
            if (s != null) p.teleportTo(s.level(), s.x(), s.y(), s.z(), s.yRot(), s.xRot());
            PacketDistributor.sendToPlayer(p, ScenePacket.of(ScenePacket.RESET));
        }
        active = null;
    }
}
