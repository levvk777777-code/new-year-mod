package com.newyear;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серверная часть катсцены. Всё происходит в мире мода (пустое измерение), в обычный мир игроки не возвращаются. */
@EventBusSubscriber(modid = NewYear.MODID)
public class Scene {
    public static final ResourceKey<Level> DIM =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "scene"));
    public static final ResourceKey<DimensionType> SCENE_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "scene"));
    public static final BlockPos LOBBY = new BlockPos(3000, 100, 3000);

    private static Scene active;

    private enum Phase { PREP, FADEIN, WALK, KNOCK, PART2 }
    private Part2 part2;

    private static final int[] LINE_Z = {PathMath.START_Z + 14, PathMath.START_Z + 30, PathMath.START_Z + 46, PathMath.START_Z + 62};
    private static final String[] LINES = {
            "Ты точно уверен, что это здесь?",
            "Уверен. Почти пришли.",
            "А кто тебе вообще отправил это приглашение?",
            "Не знаю. Просто лежало в почтовом ящике."
    };

    private final MinecraftServer server;
    private final ServerLevel level;
    private final List<UUID> ids = new ArrayList<>();
    private final int oy = 64;
    private final SceneBuilder builder;
    private final int prevTick;
    private Phase phase = Phase.PREP;
    private int timer = 0;
    private int lineIdx = 0;

    private UUID envId;
    private int envSlot;
    private ItemStack envPrev = ItemStack.EMPTY;
    private int envTick = -1;

    // ---------- уровень сцены и лобби ----------

    /** Мир мода: если выбран тип мира New Year, это обычное измерение мира, иначе отдельное измерение мода. */
    public static ServerLevel sceneLevel(MinecraftServer s) {
        ServerLevel ow = s.overworld();
        if (ow.dimensionTypeRegistration().is(SCENE_TYPE)) return ow;
        return s.getLevel(DIM);
    }

    public static boolean isSceneLevel(Level l) {
        return l.dimension() == DIM || l.dimensionTypeRegistration().is(SCENE_TYPE);
    }

    public static boolean nearScene(ServerPlayer p, ServerLevel sl) {
        if (p.level() != sl) return false;
        boolean onStage = Math.abs(p.getX()) <= 100 && p.getZ() >= -40 && p.getZ() <= 340 && p.getY() >= 50;
        boolean inLobby = Math.abs(p.getX() - LOBBY.getX()) < 30 && Math.abs(p.getZ() - LOBBY.getZ()) < 30;
        return onStage || inLobby;
    }

    public static void toLobby(ServerPlayer p, ServerLevel sl) {
        buildLobby(sl);
        if (sl == sl.getServer().overworld()) sl.setDefaultSpawnPos(LOBBY, 0.0F);
        p.teleportTo(sl, LOBBY.getX() + 0.5, LOBBY.getY(), LOBBY.getZ() + 0.5, 0.0F, 0.0F);
        p.setInvulnerable(true);
    }

    private static void buildLobby(ServerLevel sl) {
        if (!sl.getBlockState(LOBBY.below()).isAir()) return;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                sl.setBlock(LOBBY.offset(dx, -1, dz), Blocks.BLACKSTONE.defaultBlockState(), 2);
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++)
                if (Math.max(Math.abs(dx), Math.abs(dz)) == 5)
                    for (int dy = 0; dy <= 4; dy++)
                        sl.setBlock(LOBBY.offset(dx, dy, dz), Blocks.BARRIER.defaultBlockState(), 2);
    }

    // ---------- запуск ----------

    private Scene(MinecraftServer server, ServerLevel level, List<ServerPlayer> players) {
        this.server = server;
        this.level = level;
        this.builder = new SceneBuilder(level, 0, oy, 0);
        // чтобы фонари и светящиеся блоки не растапливали снег
        this.prevTick = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
        for (ServerPlayer p : players) {
            ids.add(p.getUUID());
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
        ServerLevel lvl = sceneLevel(server);
        if (lvl == null) {
            p.sendSystemMessage(Component.literal("Мир New Year не найден. Перезапусти мир."));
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
        tickEnvelope();
        timer++;
        switch (phase) {
            case PREP -> tickPrep(ps);
            case FADEIN -> {
                if (timer >= 150) {
                    int n = ps.size();
                    for (int i = 0; i < n; i++) {
                        int off10 = (int) Math.round((i - (n - 1) / 2.0) * 9.0);
                        PacketDistributor.sendToPlayer(ps.get(i), new ScenePacket(ScenePacket.WALK_ON, "", 0, 1, off10));
                    }
                    phase = Phase.WALK;
                    timer = 0;
                }
            }
            case WALK -> tickWalk(ps);
            case KNOCK -> {
                if (timer == 50 || timer == 68 || timer == 86) {
                    level.playSound(null, 0.5, oy + 3, PathMath.DOOR_Z, SoundType.WOOD.getHitSound(), SoundSource.MASTER, 4.0F, 0.9F);
                    level.playSound(null, 0.5, oy + 3, PathMath.DOOR_Z, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.MASTER, 3.0F, 0.6F);
                    for (ServerPlayer p : ps) p.swing(InteractionHand.MAIN_HAND, true);
                }
                if (timer >= 130) {
                    part2 = new Part2(server, level, ids, oy);
                    part2.begin();
                    phase = Phase.PART2;
                    timer = 0;
                }
            }
            case PART2 -> {
                part2.tick();
                if (part2.finished) finish();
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
                ps.get(i).teleportTo(level, PathMath.centerX(PathMath.START_Z + 2) + off + 0.5, oy + 1, PathMath.START_Z + 2.5, 0.0F, 8.0F);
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
            if (lineIdx == 3) startEnvelope(ps);
            lineIdx++;
        }
        if (lead >= PathMath.DOOR_Z - 5) {
            sendAll(ScenePacket.of(ScenePacket.WALK_OFF));
            phase = Phase.KNOCK;
            timer = 0;
        }
    }

    // ---------- конверт и письмо ----------

    private void startEnvelope(List<ServerPlayer> ps) {
        ServerPlayer sp = ps.get(ps.size() >= 2 ? 1 : 0);
        envId = sp.getUUID();
        envSlot = sp.getInventory().selected;
        envPrev = sp.getInventory().getItem(envSlot).copy();
        sp.getInventory().setItem(envSlot, new ItemStack(ModItems.ENVELOPE.get()));
        envTick = 0;
    }

    private void tickEnvelope() {
        if (envTick < 0) return;
        ServerPlayer sp = server.getPlayerList().getPlayer(envId);
        if (sp == null) {
            envTick = -1;
            return;
        }
        envTick++;
        if (envTick == 70) {
            sp.getInventory().setItem(envSlot, new ItemStack(ModItems.PAPER.get()));
            sendAll(ScenePacket.of(ScenePacket.LETTER));
            for (ServerPlayer q : players()) q.getInventory().add(new ItemStack(ModItems.PAPER.get()));
        }
        if (envTick >= 500) endEnvelope(sp);
    }

    private void endEnvelope(ServerPlayer sp) {
        sp.getInventory().setItem(envSlot, envPrev);
        envTick = -1;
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
        if (part2 != null) part2.release();
        if (envTick >= 0) {
            ServerPlayer sp = server.getPlayerList().getPlayer(envId);
            if (sp != null) endEnvelope(sp);
        }
        for (ServerPlayer p : players()) {
            p.setInvulnerable(false);
            PacketDistributor.sendToPlayer(p, ScenePacket.of(ScenePacket.RESET));
        }
        active = null;
    }
}
