package com.newyear;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Сценарий второй части: двери, Дедо Мраз, три задания в комнатах замка, финал с санями Гринча. */
public class Part2 {
    private static Part2 current;

    private static final int F = PathMath.DOOR_Z;
    private static final int RZ = Part2Builder.ROT_Z;
    private static final int TZ = Part2Builder.TERRACE_Z0;
    private static final String SANTA = "Дедо Мраз";

    private static class Task {
        int delay;
        BooleanSupplier cond;
        Runnable run;
    }

    private record Move(NpcEntity npc, double x, double z, double speed, Runnable done) {}

    private final MinecraftServer server;
    private final ServerLevel level;
    private final List<UUID> ids;
    private final int oy;
    public boolean finished;

    private final List<Task> tasks = new ArrayList<>();
    private final List<Task> pending = new ArrayList<>();
    private final List<Move> moves = new ArrayList<>();
    private Runnable stageTick = () -> {};
    private final Random rnd = new Random();

    private Pen castle;
    private NpcEntity santa;
    private boolean santaFree;
    private double[] santaHome = {0.5, F + 12.5};
    private final List<NpcEntity> elves = new ArrayList<>();
    private final List<double[]> elfHome = new ArrayList<>();
    private double elfRange = 4;
    private final List<ArmorStand> labels = new ArrayList<>();
    private final Map<BlockPos, ArmorStand> partLabels = new HashMap<>();
    private int stage = 0;
    private int tickCount = 0;
    private int hintIdx = 0;

    // этап 1
    private final Set<BlockPos> parts = new HashSet<>();
    private boolean installed;
    private int beltPhase;

    // этап 2
    private int g2;
    private final List<UUID> carriers = new ArrayList<>();

    // этап 3
    private final boolean[] gameDone = new boolean[3];
    private boolean decorating;
    private int decoCount;
    private boolean mountainBuilt;
    private final List<long[]> forced = new ArrayList<>();

    // сани
    private final List<FallingBlockEntity> sleigh = new ArrayList<>();
    private Vec3 sleighVel = Vec3.ZERO;
    private int sleighTicks;
    private double sleighX, sleighY, sleighZ;

    public Part2(MinecraftServer server, ServerLevel level, List<UUID> ids, int oy) {
        this.server = server;
        this.level = level;
        this.ids = ids;
        this.oy = oy;
    }

    // ================================================================ служебное

    private List<ServerPlayer> players() {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : ids) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    private void send(ScenePacket pk) {
        for (ServerPlayer p : players()) PacketDistributor.sendToPlayer(p, pk);
    }

    private void task(String t) {
        send(new ScenePacket(ScenePacket.TASK, t, 0, 0, 0));
    }

    private void look(double x, double y, double z, float speed) {
        send(new ScenePacket(ScenePacket.LOOK, x + ";" + y + ";" + z + ";" + speed, 0, 0, 0));
    }

    private void lookOff() {
        send(new ScenePacket(ScenePacket.LOOK, "", 0, 0, 0));
    }

    /** third = true: камера отдельно от игрока и показывает его со стороны. */
    private void cam(double x, double y, double z, double lx, double ly, double lz, float lerp, boolean third) {
        send(new ScenePacket(ScenePacket.CAM, x + ";" + y + ";" + z + ";" + lx + ";" + ly + ";" + lz + ";" + lerp, third ? 1 : 0, 0, 0));
    }

    private void cutscene(boolean on) {
        send(new ScenePacket(ScenePacket.CUTSCENE, "", on ? 1 : 0, 0, 0));
    }

    private void after(int ticks, Runnable r) {
        Task t = new Task();
        t.delay = ticks;
        t.run = r;
        pending.add(t);
    }

    private void when(BooleanSupplier c, Runnable r) {
        Task t = new Task();
        t.cond = c;
        t.run = r;
        pending.add(t);
    }

    private String pname(int i) {
        List<ServerPlayer> ps = players();
        if (ps.size() == 1) return i % 2 == 0 ? "Ты" : "Голос в голове";
        if (ps.isEmpty()) return "Игрок";
        return ps.get(i % ps.size()).getGameProfile().getName();
    }

    private float ppitch(int i) {
        float[] pitches = {1.0F, 1.3F, 0.8F, 1.15F, 0.9F};
        return pitches[i % pitches.length];
    }

    private void say(String name, String text, float pitch, Runnable then) {
        send(new ScenePacket(ScenePacket.SUBTITLE, name + ": " + text, 0, Math.round(pitch * 100), 0));
        if (name.equals(SANTA)) {
            for (int k = 10; k < text.length() * 2; k += 30) after(k, () -> {
                if (santa != null) santa.swing(InteractionHand.MAIN_HAND);
            });
        }
        after(text.length() * 2 + 55, then);
    }

    private void chain(List<String[]> lines, int i, Runnable done) {
        if (i >= lines.size()) {
            done.run();
            return;
        }
        String[] l = lines.get(i);
        say(l[0], l[1], Float.parseFloat(l[2]), () -> chain(lines, i + 1, done));
    }

    private static String[] L(String n, String t, String p) {
        return new String[]{n, t, p};
    }

    private NpcEntity npc(int variant, double scale, double x, double y, double z, float yaw) {
        NpcEntity e = (variant == 2 ? ModEntities.ELF : ModEntities.NPC).get().create(level);
        e.setPos(x, y, z);
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.yBodyRot = yaw;
        e.setVariant(variant);
        e.setBodyScale(scale);
        level.addFreshEntity(e);
        return e;
    }

    private ArmorStand label(double x, double y, double z, String text) {
        ArmorStand a = new ArmorStand(level, x, y, z);
        a.setInvisible(true);
        a.setNoGravity(true);
        a.setCustomName(Component.literal(text));
        a.setCustomNameVisible(true);
        level.addFreshEntity(a);
        labels.add(a);
        return a;
    }

    private void clearLabels() {
        for (ArmorStand a : labels) a.discard();
        labels.clear();
        partLabels.clear();
    }

    private void addLabels(List<Part2Builder.Label> ls) {
        for (Part2Builder.Label l : ls) label(l.x(), oy + l.y(), l.z(), l.text());
    }

    private void walk(NpcEntity e, double x, double z, double speed, Runnable done) {
        moves.add(new Move(e, x, z, speed, done));
    }

    private double lead() {
        double z = -1000;
        for (ServerPlayer p : players()) z = Math.max(z, p.getZ());
        return z;
    }

    private boolean anyNear(double x, double y, double z, double r) {
        for (ServerPlayer p : players()) if (p.distanceToSqr(x, y, z) <= r * r) return true;
        return false;
    }

    private void walkAll() {
        List<ServerPlayer> ps = players();
        int n = ps.size();
        for (int i = 0; i < n; i++) {
            int off10 = (int) Math.round((i - (n - 1) / 2.0) * 9.0);
            PacketDistributor.sendToPlayer(ps.get(i), new ScenePacket(ScenePacket.WALK_ON, "", 0, 0, off10));
        }
    }

    private void nameSanta() {
        santa.setCustomName(Component.literal(SANTA));
        santa.setCustomNameVisible(true);
    }

    // ================================================================ тик

    public void tick() {
        tickCount++;
        if (players().isEmpty()) {
            finished = true;
            return;
        }
        for (Iterator<Move> it = moves.iterator(); it.hasNext(); ) {
            Move m = it.next();
            if (m.npc().stepTo(m.x(), m.z(), m.speed())) {
                it.remove();
                if (m.done() != null) after(0, m.done());
            }
        }
        for (Iterator<Task> it = tasks.iterator(); it.hasNext(); ) {
            Task t = it.next();
            boolean go;
            if (t.cond != null) go = t.cond.getAsBoolean();
            else go = --t.delay <= 0;
            if (go) {
                it.remove();
                t.run.run();
            }
        }
        tasks.addAll(pending);
        pending.clear();
        stageTick.run();
        npcTick();
        tickSleigh();
    }

    private boolean isMoving(NpcEntity e) {
        for (Move m : moves) if (m.npc() == e) return true;
        return false;
    }

    /** Эльфы бегают, Дедо Мраз ходит рядом и смотрит на игроков. */
    private void npcTick() {
        for (int i = 0; i < elves.size(); i++) {
            NpcEntity e = elves.get(i);
            double[] h = elfHome.get(i);
            if (!isMoving(e) && rnd.nextInt(18) == 0)
                walk(e, h[0] + (rnd.nextDouble() * 2 - 1) * elfRange, h[1] + (rnd.nextDouble() * 2 - 1) * elfRange, 0.22, null);
            if (rnd.nextInt(40) == 0) e.swing(InteractionHand.MAIN_HAND);
        }
        if (santa != null && santaFree) {
            boolean moving = isMoving(santa);
            if (!moving && tickCount % 100 == 0)
                walk(santa, santaHome[0] + rnd.nextInt(7) - 3, santaHome[1] + rnd.nextInt(7) - 3, 0.07, null);
            if (!moving) {
                ServerPlayer near = null;
                double best = 400;
                for (ServerPlayer p : players()) {
                    double d = p.distanceToSqr(santa);
                    if (d < best) {
                        best = d;
                        near = p;
                    }
                }
                if (near != null) santa.faceTo(near.getX(), near.getZ());
            }
            if (tickCount % 160 == 0) santa.swing(InteractionHand.MAIN_HAND);
        }
    }

    private void addElf(double x, double z, double homeX, double homeZ) {
        NpcEntity e = npc(2, 0.8, x, oy + 1, z, rnd.nextInt(360));
        e.setCustomName(Component.literal("Эльф"));
        e.setCustomNameVisible(true);
        elves.add(e);
        elfHome.add(new double[]{homeX, homeZ});
    }

    private void relocateElves(double cx, double cz, double range, double spread) {
        for (int i = 0; i < elves.size(); i++) {
            double ex = cx + (rnd.nextDouble() * 2 - 1) * spread, ez = cz + (rnd.nextDouble() * 2 - 1) * spread;
            elves.get(i).setPos(ex, oy + 1, ez);
            elfHome.set(i, new double[]{cx, cz});
        }
        elfRange = range;
        moves.removeIf(m -> m.npc() != santa);
    }

    private void moveSanta(double x, double z) {
        santaHome = new double[]{x, z};
        if (santa != null) {
            moves.removeIf(m -> m.npc() == santa);
            walk(santa, x, z, 0.14, null);
        }
    }

    public void release() {
        if (santa != null) santa.discard();
        for (NpcEntity e : elves) e.discard();
        for (ArmorStand a : labels) a.discard();
        for (FallingBlockEntity f : sleigh) f.discard();
        for (long[] c : forced) level.setChunkForced((int) c[0], (int) c[1], false);
        current = null;
    }

    // ================================================================ вступление: двери и Дедо Мраз

    public void begin() {
        current = this;
        castle = new Pen(level, 0, oy, 0);
        cutscene(true);
        santa = npc(1, 1.8, 0.5, oy + 1, F + 1.5, 180F);
        elfRange = 4;
        for (int i = 0; i < 6; i++) addElf(16 + i * 2, F + 6 + (i % 3) * 6, 20, F + 13);
        addLabels(Part2Builder.castleLabels());
        look(0.5, oy + 5, F + 0.5, 0.06F);
        after(30, () -> say("???", "Кто пришёл в мои владения?", 0.5F, this::backAway));
    }

    private void backAway() {
        double cx = 0, cy = 0, cz = 0;
        List<ServerPlayer> ps = players();
        for (ServerPlayer p : ps) {
            cx += p.getX();
            cy += p.getY();
            cz += p.getZ();
        }
        int n = Math.max(1, ps.size());
        cx /= n;
        cy /= n;
        cz /= n;
        cam(cx + 3.5, cy + 1.7, Math.min(cz + 4.0, F - 1.0), cx, cy + 1.0, cz, 0.12F, true);
        send(new ScenePacket(ScenePacket.BACKSTEP, "", 30, 0, 0));
        after(50, () -> {
            send(ScenePacket.of(ScenePacket.CAM_OFF));
            look(0.5, oy + 5, F + 0.5, 0.1F);
            openDoors();
        });
    }

    private void openDoors() {
        level.playSound(null, 0.5, oy + 3, F, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.MASTER, 3.0F, 0.7F);
        for (int k = 0; k < 4; k++) {
            int kk = k;
            after(8 * k, () -> {
                for (int y = 1; y <= 11; y++) {
                    castle.air(-1 - kk, y, F);
                    castle.air(kk, y, F);
                }
                level.playSound(null, 0.5, oy + 3, F, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.MASTER, 2.0F, 0.6F);
            });
        }
        final int[] smoke = {0};
        stageTick = () -> {
            if (smoke[0]++ < 170) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, 0.5, oy + 2.5, F + 1.0, 4, 2.5, 2.5, 0.8, 0.01);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, 0.5, oy + 2.0, F + 0.5, 3, 2.5, 1.5, 1.5, 0.01);
            }
        };
        after(120, () -> {
            santa.setVariant(0);
            santa.setBodyScale(1.0);
            nameSanta();
            say(SANTA, "А, так это вы, путники! Проходите, не стойте на морозе.", 0.6F, this::walkIn);
        });
    }

    private void walkIn() {
        walk(santa, 0.5, F - 1.5, 0.12, () -> walk(santa, -7.5, F - 2.0, 0.12, () -> santa.faceTo(0.5, F + 3)));
        after(45, () -> {
            santa.swing(InteractionHand.MAIN_HAND);
            lookOff();
            walkAll();
        });
        when(() -> lead() >= F + 3, () -> send(new ScenePacket(ScenePacket.FLASH, "", 60, 0, 0)));
        when(() -> lead() >= F + 5, () -> {
            walk(santa, 0.5, F - 1.0, 0.2, () -> walk(santa, 0.5, F + 12.5, 0.2, () -> santa.faceTo(0.5, F + 9)));
            when(() -> santa.getZ() >= F + 4, () -> {
                for (int y = 1; y <= 11; y++)
                    for (int x = -4; x <= 3; x++) castle.set(x, y, F, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                level.playSound(null, 0.5, oy + 3, F, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.MASTER, 3.0F, 0.7F);
            });
        });
        when(() -> lead() >= F + 10, () -> {
            send(ScenePacket.of(ScenePacket.WALK_OFF));
            when(() -> santa.getZ() >= F + 12, this::tour);
        });
    }

    private void tour() {
        santaFree = true;
        santa.faceTo(0.5, F + 9);
        List<String[]> l1 = new ArrayList<>();
        l1.add(L(SANTA, "Добро пожаловать на мою фабрику подарков!", "0.6"));
        chain(l1, 0, () -> {
            look(-20, oy + 18, F + 12, 0.07F);
            say(SANTA, "Но, как видите, всё сломалось. Вон слева гирлянды, они больше не горят.", 0.6F, () -> {
                look(20, oy + 3, F + 12, 0.07F);
                say(SANTA, "А справа встали конвейеры. Эльфы бегают и бьются, а починить не могут.", 0.6F, () -> {
                    look(0.5, oy + 12, F + 60, 0.07F);
                    say(SANTA, "А там, дальше, огромный зал, где должна стоять ёлка. Она голая: наряжать нечем.", 0.6F, () -> {
                        look(0.5, oy + 3, F + 14, 0.1F);
                        List<String[]> l2 = new ArrayList<>();
                        l2.add(L(SANTA, "Это всё сделал мистер Гринч. Его никак не поймают.", "0.6"));
                        l2.add(L(SANTA, "Он украл шесть самых важных подарков.", "0.6"));
                        l2.add(L(SANTA, "Если вы нам поможете, то мы, думаю, тоже сможем помочь вам.", "0.6"));
                        l2.add(L(pname(0), "Да, давайте поможем!", String.valueOf(ppitch(0))));
                        chain(l2, 0, this::startFactory);
                    });
                });
            });
        });
    }

    // ================================================================ этап 1: комната конвейеров

    private void startFactory() {
        stage = 1;
        cutscene(false);
        List<int[]> pl = new ArrayList<>();
        Part2Builder.conveyorQuest(castle, pl);
        parts.clear();
        for (int[] pt : pl) {
            BlockPos bp = castle.pos(pt[0], pt[1], pt[2]);
            parts.add(bp);
            partLabels.put(bp, label(bp.getX() + 0.5, bp.getY() + 1.6, bp.getZ() + 0.5, "Деталь! Смотри и жми X"));
        }
        addLabels(Part2Builder.conveyorLabels());
        installed = false;
        moveSanta(0.5, F + 12.5);
        updateFactoryTask();
        stageTick = this::factoryTick;
        say(SANTA, "Идите в комнату конвейеров, справа. Три золотые детали лежат на платформах наверху.", 0.6F, () -> {});
    }

    private void updateFactoryTask() {
        if (!parts.isEmpty()) {
            task("Задание: комната конвейеров (справа от входа)\nНайди три золотые детали на платформах\n(смотри на деталь и нажми X)\nНайдено: " + (3 - parts.size()) + " из 3");
        } else if (!installed) {
            task("Задание: вставь детали в конвейер\n(подойди к железной машине в дальнем конце комнаты)");
        }
    }

    private void factoryTick() {
        if (!installed) {
            if (parts.isEmpty() && anyNear(Part2Builder.INSTALL_X + 0.5, oy + 2, Part2Builder.INSTALL_Z + 0.5, 6)) install();
        } else if (tickCount % 4 == 0) {
            beltPhase++;
            for (int[] c : Part2Builder.beltCells()) {
                castle.set(c[0], 0, c[1], ((c[0] + beltPhase) / 2) % 2 == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
            }
        }
    }

    private void install() {
        installed = true;
        task("");
        for (int z : Part2Builder.BELT_Z) castle.set(Part2Builder.INSTALL_X, 5, z, Blocks.GOLD_BLOCK.defaultBlockState());
        level.playSound(null, Part2Builder.INSTALL_X + 0.5, oy + 3, Part2Builder.INSTALL_Z, SoundEvents.ANVIL_USE, SoundSource.MASTER, 1.0F, 1.2F);
        List<String[]> l = new ArrayList<>();
        l.add(L(SANTA, "Конвейеры снова работают! Спасибо вам, путники!", "0.6"));
        l.add(L(SANTA, "Держите ботинки кролика: они помогут прыгать выше и бегать быстрее.", "0.6"));
        chain(l, 0, () -> {
            giveBoots();
            after(30, this::startGarland);
        });
    }

    private void giveBoots() {
        for (ServerPlayer p : players()) {
            ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
            boots.set(DataComponents.CUSTOM_NAME, Component.literal("Ботинки кролика"));
            boots.set(DataComponents.DYED_COLOR, new DyedItemColor(0xFFFFFF, false));
            boots.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(Attributes.JUMP_STRENGTH, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "rabbit_jump"),
                            0.15, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
                    .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(NewYear.MODID, "rabbit_speed"),
                            0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.FEET)
                    .build());
            p.setItemSlot(EquipmentSlot.FEET, boots);
        }
    }

    // ================================================================ этап 2: комната гирлянд

    private void startGarland() {
        stage = 2;
        clearLabels();
        Part2Builder.garlandQuest(castle);
        addLabels(Part2Builder.garlandLabels());
        addLabels(Part2Builder.castleLabels());
        relocateElves(-21, F + 15, 3, 2);
        moveSanta(0.5, F + 12.5);
        g2 = 0;
        carriers.clear();
        task("Задание: комната гирлянд (слева от входа)\nЗалезь по верёвке на верхнюю площадку\n(W вверх, S вниз, или A и D по очереди, но не слишком быстро;\nпробел: спрыгнуть)");
        stageTick = this::garlandTick;
        say(SANTA, "Теперь комната гирлянд, слева. Верёвки у стены, лезьте наверх.", 0.6F, () -> {});
    }

    private void removePlugs(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(ModItems.PLUG.get())) p.getInventory().setItem(i, ItemStack.EMPTY);
    }

    private void resetPlug(String why) {
        for (ServerPlayer p : players()) removePlugs(p);
        carriers.clear();
        g2 = 1;
        task("Вилка выскользнула: " + why + "\nВозьмите её снова: встаньте рядом с вилкой наверху");
    }

    private boolean inPool(ServerPlayer c) {
        return c.getX() >= Part2Builder.POOL_X - 1.0 && c.getX() <= Part2Builder.POOL_X + 2.0
                && c.getZ() >= Part2Builder.POOL_Z - 1.0 && c.getZ() <= Part2Builder.POOL_Z + 2.0
                && c.getY() >= oy + 0.9 && c.getY() <= oy + 4.6;
    }

    private void garlandTick() {
        List<ServerPlayer> ps = players();
        int n = ps.size();
        double px = -24.5, py = oy + Part2Builder.TOP_Y + 2, pz = F + 6.0;
        if (g2 == 0) {
            boolean all = true;
            for (ServerPlayer p : ps) if (p.getY() < oy + Part2Builder.TOP_Y + 0.9) all = false;
            if (all) {
                g2 = 1;
                task("Задание: возьмите большую вилку\n(встаньте рядом с ней; нужно двое, если вы не один)");
                say(SANTA, "Молодцы! Возьмите большую вилку и воткните её в розетку внизу, в бассейне.", 0.6F, () -> {});
            }
        } else if (g2 == 1) {
            List<ServerPlayer> near = new ArrayList<>();
            for (ServerPlayer p : ps) if (p.distanceToSqr(px, py, pz) <= 36) near.add(p);
            if (near.size() >= Math.min(2, n)) {
                carriers.clear();
                for (int i = 0; i < Math.min(2, n); i++) {
                    ServerPlayer c = near.get(i);
                    carriers.add(c.getUUID());
                    c.getInventory().add(new ItemStack(ModItems.PLUG.get()));
                }
                g2 = 2;
                task("Задание: донесите вилку по полосе препятствий и прыгайте вниз в бассейн\n(не расходитесь дальше 6 блоков, не роняйте, не падайте)");
            }
        } else if (g2 == 2) {
            List<ServerPlayer> cs = new ArrayList<>();
            for (UUID id : carriers) {
                ServerPlayer c = server.getPlayerList().getPlayer(id);
                if (c != null) cs.add(c);
            }
            boolean bad = cs.size() < carriers.size();
            String why = "кто-то пропал";
            for (ServerPlayer c : cs) {
                boolean has = false;
                for (int i = 0; i < c.getInventory().getContainerSize(); i++)
                    if (c.getInventory().getItem(i).is(ModItems.PLUG.get())) has = true;
                if (!has) {
                    bad = true;
                    why = "её выронили";
                }
                double dx = c.getX() - (Part2Builder.POOL_X + 0.5), dz = c.getZ() - (Part2Builder.POOL_Z + 0.5);
                if (c.getY() < oy + Part2Builder.TOP_Y - 4 && Math.sqrt(dx * dx + dz * dz) > 7) {
                    bad = true;
                    why = "кто-то упал с полосы препятствий";
                }
            }
            if (cs.size() == 2 && cs.get(0).distanceTo(cs.get(1)) > 6.0) {
                bad = true;
                why = "вы разошлись слишком далеко";
            }
            if (bad) {
                resetPlug(why);
                return;
            }
            boolean all = !cs.isEmpty();
            for (ServerPlayer c : cs) if (!inPool(c)) all = false;
            if (all) {
                g2 = 3;
                task("Задание: почини розетку\n(пробел, когда маркер в зелёной зоне; или ПКМ по красной лампе)");
                PacketDistributor.sendToPlayer(cs.get(0), new ScenePacket(ScenePacket.GAME, "", 4, 0, 0));
            }
        }
    }

    private void finishGarland() {
        g2 = 4;
        for (ServerPlayer p : players()) removePlugs(p);
        BlockState[] cols = {Blocks.OCHRE_FROGLIGHT.defaultBlockState(), Blocks.VERDANT_FROGLIGHT.defaultBlockState(), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()};
        List<int[]> cells = Part2Builder.castleGarlands();
        for (int i = 0; i < cells.size(); i++)
            if (cells.get(i)[0] <= -13) castle.set(cells.get(i)[0], cells.get(i)[1], cells.get(i)[2], cols[i % cols.length]);
        castle.set(Part2Builder.POOL_X, 2, Part2Builder.POOL_Z - 2, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        level.playSound(null, Part2Builder.POOL_X + 0.5, oy + 3, Part2Builder.POOL_Z, SoundEvents.BEACON_ACTIVATE, SoundSource.MASTER, 3.0F, 1.0F);
        task("");
        List<String[]> l = new ArrayList<>();
        l.add(L(SANTA, "Гирлянды снова горят! Вы настоящие герои.", "0.6"));
        l.add(L(SANTA, "Вот банановая пушка: раз в пять секунд кидает кожурку, на которой можно поскользнуться.", "0.6"));
        chain(l, 0, () -> {
            for (ServerPlayer p : players()) p.getInventory().add(new ItemStack(ModItems.BANANA_GUN.get()));
            after(30, this::startTree);
        });
    }

    // ================================================================ этап 3: ёлка

    private static final String[] GAME_NAMES = {"Игрушки (красная станция)", "Гирлянды (зелёная станция)", "Мишура (жёлтая станция)"};

    private void startTree() {
        stage = 3;
        send(new ScenePacket(ScenePacket.FADE_OUT, "", 25, 0, 0));
        after(45, () -> {
            clearLabels();
            if (!mountainBuilt) {
                mountainBuilt = true;
                for (int cx = -5; cx <= 4; cx++)
                    for (int cz = 25; cz <= 34; cz++) {
                        level.setChunkForced(cx, cz, true);
                        forced.add(new long[]{cx, cz});
                    }
                Part2Builder.mountain(castle);
            }
            addLabels(Part2Builder.castleLabels());
            relocateElves(0.5, RZ - 18, 3, 3);
            santaHome = new double[]{0.5, RZ - 19};
            santa.setPos(0.5, oy + 1, RZ - 19);
            moves.removeIf(m -> m.npc() == santa);
            updateTreeTask();
            send(new ScenePacket(ScenePacket.FADE_IN, "", 30, 0, 0));
            stageTick = () -> {};
            say(SANTA, "Теперь самое главное: ёлка! Идите в большой зал за холлом и нажмите правой кнопкой на станции.", 0.6F, () -> {});
        });
    }

    private void updateTreeTask() {
        StringBuilder sb = new StringBuilder("Задание: нарядить ёлку (зал за холлом, три станции)");
        for (int i = 0; i < 3; i++) sb.append("\n").append(gameDone[i] ? "[✓] " : "[ ] ").append(GAME_NAMES[i]);
        task(sb.toString());
    }

    private void decorate(int id) {
        decorating = true;
        cutscene(true);
        task("");
        double ang = decoCount++ * 2.1 + 3.6;
        cam(Math.cos(ang) * 25, oy + 17, RZ + Math.sin(ang) * 25, 0, oy + 14, RZ, 0.06F, false);
        BlockState[] toys = {Blocks.RED_CONCRETE.defaultBlockState(), Blocks.BLUE_CONCRETE.defaultBlockState(),
                Blocks.YELLOW_CONCRETE.defaultBlockState(), Blocks.PURPLE_CONCRETE.defaultBlockState(),
                Blocks.ORANGE_CONCRETE.defaultBlockState(), Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
                Blocks.PINK_CONCRETE.defaultBlockState(), Blocks.LIME_CONCRETE.defaultBlockState()};
        for (int k = 0; k < 80; k++) {
            int kk = k;
            after(k * 2, () -> {
                int y;
                double a;
                BlockState s;
                if (id == 1) {
                    y = 7 + rnd.nextInt(22);
                    a = rnd.nextDouble() * Math.PI * 2;
                    s = toys[rnd.nextInt(toys.length)];
                } else {
                    y = 6 + (int) (kk * 0.3);
                    a = kk * 0.55 + (id == 3 ? 1.5 : 0.0);
                    s = id == 2 ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : Blocks.RAW_GOLD_BLOCK.defaultBlockState();
                }
                double rad = 9.0 * (33 - y) / 28.0 + 0.6;
                int x = (int) Math.round(rad * Math.cos(a)), z = RZ + (int) Math.round(rad * Math.sin(a));
                castle.set(x, y, z, s);
                level.sendParticles(ParticleTypes.END_ROD, castle.ox + x + 0.5, oy + y + 0.5, castle.oz + z + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
                level.playSound(null, x + 0.5, oy + y, z + 0.5, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.MASTER, 4.0F, 0.8F + (kk % 8) / 8.0F);
                if (kk % 10 == 0) for (NpcEntity e : elves) e.swing(InteractionHand.MAIN_HAND);
            });
        }
        after(185, () -> {
            send(ScenePacket.of(ScenePacket.CAM_OFF));
            cutscene(false);
            decorating = false;
            level.playSound(null, 0.5, oy + 10, RZ - 20, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 4.0F, 1.0F);
            boolean all = gameDone[0] && gameDone[1] && gameDone[2];
            if (all) {
                castle.set(0, 33, RZ, Blocks.GOLD_BLOCK.defaultBlockState());
                castle.set(0, 34, RZ, Blocks.LIGHT.defaultBlockState());
                finale();
            } else {
                updateTreeTask();
                say(SANTA, "Красота! Осталось ещё немного.", 0.6F, () -> {});
            }
        });
    }

    // ================================================================ финал

    private void finale() {
        task("");
        cutscene(true);
        look(0.5, oy + 14, RZ, 0.08F);
        for (int[] g : Part2Builder.castleGarlands())
            castle.set(g[0], g[1], g[2], Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        List<String[]> l = new ArrayList<>();
        l.add(L(SANTA, "Вот и всё! Ёлка готова. За это дело я вам подарю...", "0.6"));
        chain(l, 0, () -> {
            level.explode(null, 0.5, oy + 12, RZ - 22, 0.0F, Level.ExplosionInteraction.NONE);
            send(new ScenePacket(ScenePacket.FLICKER, "", 80, 0, 0));
            level.playSound(null, 0.5, oy + 10, RZ - 20, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.MASTER, 4.0F, 0.8F);
            after(70, () -> say(SANTA, "Что это?! За мной, скорее на террасу!", 0.6F, this::toTerrace));
        });
    }

    private void toTerrace() {
        lookOff();
        send(new ScenePacket(ScenePacket.FADE_OUT, "", 30, 0, 0));
        after(40, () -> {
            clearLabels();
            moves.clear();
            santaFree = false;
            List<ServerPlayer> ps = players();
            int n = ps.size();
            for (int i = 0; i < n; i++)
                ps.get(i).teleportTo(level, 0.5 + (i - (n - 1) / 2.0) * 1.3, oy + 1, TZ + 6.5, 0F, 0F);
            santa.setPos(5.5, oy + 1.02, TZ + 5.5);
            santa.faceTo(0.5, TZ + 30);
            for (NpcEntity e : elves) e.discard();
            elves.clear();
            elfHome.clear();
            send(new ScenePacket(ScenePacket.FADE_IN, "", 30, 0, 0));
            after(40, () -> say(SANTA, "Что здесь происходит?!", 0.6F, this::sleighScene));
        });
    }

    // ---- сани Гринча: огромные (каждая клетка 2x2x2), светятся, летят низко над лесом

    private void cell(double sx, double sy, double sz, int cx, int cy, int cz, BlockState s) {
        for (int ox = 0; ox < 2; ox++)
            for (int oyy = 0; oyy < 2; oyy++)
                for (int oz = 0; oz < 2; oz++) {
                    FallingBlockEntity e = FallingBlockEntity.fall(level, BlockPos.containing(sx + cx * 2 + ox, sy + cy * 2 + oyy, sz + cz * 2 + oz), s);
                    e.setNoGravity(true);
                    e.dropItem = false;
                    e.setGlowingTag(true);
                    sleigh.add(e);
                }
    }

    private void sleighScene() {
        double sx = -50, sy = oy + 26, sz = TZ + 36;
        sleighX = sx;
        sleighY = sy;
        sleighZ = sz;
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState(), gold = Blocks.GOLD_BLOCK.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -1; dz <= 1; dz++) cell(sx, sy, sz, dx, 0, dz, red);
        for (int dz = -1; dz <= 1; dz++) {
            cell(sx, sy, sz, -2, 1, dz, red);
            cell(sx, sy, sz, 3, 1, dz, red);
        }
        for (int dx = -3; dx <= 3; dx++) {
            cell(sx, sy, sz, dx, -1, -2, gold);
            cell(sx, sy, sz, dx, -1, 2, gold);
        }
        cell(sx, sy, sz, 0, 1, 0, Blocks.GREEN_WOOL.defaultBlockState());
        cell(sx, sy, sz, 0, 2, 0, Blocks.GREEN_WOOL.defaultBlockState());
        cell(sx, sy, sz, 0, 3, 0, Blocks.LIME_CONCRETE.defaultBlockState());
        cell(sx, sy, sz, 0, 4, 0, Blocks.RED_WOOL.defaultBlockState());
        cell(sx, sy, sz, 1, 1, 0, Blocks.PURPLE_CONCRETE.defaultBlockState());
        cell(sx, sy, sz, -1, 1, 1, Blocks.BLUE_CONCRETE.defaultBlockState());
        Vec3 end = new Vec3(0, oy + Part2Builder.MOUNTAIN_H + 8, Part2Builder.MOUNTAIN_Z);
        sleighVel = end.subtract(sx, sy, sz).scale(1.0 / 520.0);
        sleighTicks = 520;
        look(sx, sy, sz, 0.08F);
        say("Гринч", "Ха-ха-ха! Пока, лузеры!", 0.5F, () -> {});
        after(60, () -> say(SANTA, "Это он... Гринч!", 0.6F, () -> {}));
        when(() -> sleighTicks <= 0, () -> {
            for (FallingBlockEntity f : sleigh) f.discard();
            sleigh.clear();
            level.sendParticles(ParticleTypes.FIREWORK, 0, oy + Part2Builder.MOUNTAIN_H + 9, Part2Builder.MOUNTAIN_Z, 80, 3, 3, 3, 0.1);
            look(0, oy + Part2Builder.MOUNTAIN_H, Part2Builder.MOUNTAIN_Z, 0.05F);
            List<String[]> l = new ArrayList<>();
            l.add(L(SANTA, "Идите на гору, он живёт там. Разберитесь с ним.", "0.6"));
            l.add(L(SANTA, "А я пока посмотрю, что он наделал.", "0.6"));
            chain(l, 0, () -> {
                walk(santa, 0.5, TZ - 8, 0.12, () -> {
                    santa.discard();
                    santa = null;
                });
                after(40, this::lastLines);
            });
        });
    }

    private void tickSleigh() {
        if (sleighTicks <= 0 || sleigh.isEmpty()) return;
        sleighTicks--;
        sleighX += sleighVel.x;
        sleighY += sleighVel.y;
        sleighZ += sleighVel.z;
        for (FallingBlockEntity f : sleigh) {
            f.setDeltaMovement(sleighVel);
            f.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.END_ROD, sleighX - 8 * Math.signum(sleighVel.x), sleighY, sleighZ - 8 * Math.signum(sleighVel.z), 6, 2, 1, 2, 0.02);
        if (sleighTicks % 6 == 0) look(sleighX, sleighY, sleighZ, 0.08F);
    }

    private void lastLines() {
        lookOff();
        double cx = 0, cy = 0, cz = 0;
        List<ServerPlayer> ps = players();
        for (ServerPlayer p : ps) {
            cx += p.getX();
            cy += p.getY();
            cz += p.getZ();
        }
        int n = Math.max(1, ps.size());
        cam(cx / n, cy / n + 2.6, cz / n - 6.5, 0, oy + 100, Part2Builder.MOUNTAIN_Z, 0.05F, true);
        List<String[]> l = new ArrayList<>();
        l.add(L(pname(0), "Ну что, готов?", String.valueOf(ppitch(0))));
        l.add(L(pname(1), "Пошёл нахуй", String.valueOf(ppitch(1))));
        chain(l, 0, () -> {
            send(new ScenePacket(ScenePacket.FADE_OUT, "", 15, 0, 0));
            after(80, () -> {
                send(new ScenePacket(ScenePacket.TITLE, "Конец 2 части", 0, 0, 3));
                after(160, () -> finished = true);
            });
        });
    }

    // ================================================================ события игроков и персонажей

    public static void handleAction(ServerPlayer p, ActionPacket a) {
        Part2 c = current;
        if (c == null) return;
        if (a.kind() == 1) c.pick(p, new BlockPos(a.a(), a.b(), a.c()));
        else if (a.kind() == 2) c.gameDone(p, a.a());
    }

    private void pick(ServerPlayer p, BlockPos pos) {
        if (stage != 1 || !parts.contains(pos)) return;
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100) return;
        parts.remove(pos);
        ArmorStand st = partLabels.remove(pos);
        if (st != null) {
            st.discard();
            labels.remove(st);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, 1.0F, 1.0F);
        updateFactoryTask();
    }

    private void gameDone(ServerPlayer p, int id) {
        if (id == 4) {
            if (stage == 2 && g2 == 3) finishGarland();
            return;
        }
        if (stage != 3 || decorating || id < 1 || id > 3 || gameDone[id - 1]) return;
        gameDone[id - 1] = true;
        decorate(id);
    }

    private String[] hints() {
        return switch (stage) {
            case 1 -> new String[]{
                    "Золотые детали лежат на платформах вдоль стен, лезь по спирали вверх!",
                    "Смотри на золотой блок и жми X, чтобы взять деталь.",
                    "Когда соберёшь три, вставь их в железную машину в конце комнаты."};
            case 2 -> new String[]{
                    "Верёвки у стены слева. Жми W или чередуй A и D, только не слишком быстро.",
                    "Вилку несут вдвоём, не расходитесь далеко. Потом прыгайте вниз, в бассейн!",
                    "Пробел: спрыгнуть с верёвки."};
            case 3 -> new String[]{
                    "Три станции вокруг ёлки: красная, зелёная и жёлтая. Нажми на них правой кнопкой.",
                    "Красная станция: ловим игрушки. Зелёная: чиним гирлянду. Жёлтая: мишура."};
            default -> new String[]{
                    "Конвейеры встали, а запасных деталей нет!",
                    "Дедо Мраз всё объяснит, он добрый."};
        };
    }

    /** Правый клик по персонажу. */
    public static boolean onNpcInteract(ServerPlayer p, NpcEntity n) {
        Part2 c = current;
        if (c == null) return false;
        String[] hs = c.hints();
        if (n == c.santa) {
            String[] lines = {"Хо-хо-хо! Не стойте, у нас много дел!", "Я верю в вас, путники!", "Как там задание, не забыли?"};
            PacketDistributor.sendToPlayer(p, new ScenePacket(ScenePacket.SUBTITLE, SANTA + ": " + lines[c.rnd.nextInt(lines.length)], 0, 60, 0));
            n.swing(InteractionHand.MAIN_HAND);
        } else {
            PacketDistributor.sendToPlayer(p, new ScenePacket(ScenePacket.SUBTITLE, "Эльф: " + hs[c.hintIdx++ % hs.length], 0, 160, 0));
            n.faceTo(p.getX(), p.getZ());
            n.swing(InteractionHand.MAIN_HAND);
            c.level.sendParticles(ParticleTypes.HEART, n.getX(), n.getY() + 2.0, n.getZ(), 4, 0.3, 0.3, 0.3, 0.02);
        }
        return true;
    }

    /** Удар по персонажу: обижается и убегает. */
    public static void onNpcHit(ServerPlayer p, NpcEntity n) {
        Part2 c = current;
        if (c == null) return;
        c.level.sendParticles(ParticleTypes.ANGRY_VILLAGER, n.getX(), n.getY() + 2.0, n.getZ(), 5, 0.3, 0.3, 0.3, 0.02);
        c.level.playSound(null, n.getX(), n.getY(), n.getZ(), SoundEvents.VILLAGER_HURT, SoundSource.NEUTRAL, 1.0F, n == c.santa ? 0.7F : 1.7F);
        String[] els = {"Ай! Не бей, я занят!", "Эй! Я чиню, а не дерусь!", "Хи-хи, щекотно! Но не надо!"};
        String[] sants = {"Ой! За что?!", "Хо-хо, а подарок получить не хочешь?", "Лучше помоги мне, а не дерись!"};
        String t = n == c.santa ? sants[c.rnd.nextInt(sants.length)] : els[c.rnd.nextInt(els.length)];
        PacketDistributor.sendToPlayer(p, new ScenePacket(ScenePacket.SUBTITLE, (n == c.santa ? SANTA : "Эльф") + ": " + t, 0, n == c.santa ? 60 : 170, 0));
        if (n != c.santa) {
            c.moves.removeIf(m -> m.npc() == n);
            double dx = n.getX() - p.getX(), dz = n.getZ() - p.getZ();
            double d = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            c.walk(n, n.getX() + dx / d * 6, n.getZ() + dz / d * 6, 0.4, null);
        }
    }

    /** Правый клик по станции мини-игры или по розетке. true, если событие нужно отменить. */
    public static boolean onStationClick(ServerPlayer p, BlockPos pos) {
        Part2 c = current;
        if (c == null) return false;
        if (c.stage == 2 && c.g2 == 3 && pos.getX() == Part2Builder.POOL_X && pos.getY() == c.oy + 2 && pos.getZ() == Part2Builder.POOL_Z - 2) {
            PacketDistributor.sendToPlayer(p, new ScenePacket(ScenePacket.GAME, "", 4, 0, 0));
            return true;
        }
        if (c.stage != 3) return false;
        for (int i = 0; i < Part2Builder.STATIONS.length; i++) {
            int[] s = Part2Builder.STATIONS[i];
            if (pos.getX() == s[0] && pos.getY() == c.oy + s[1] && pos.getZ() == s[2]) {
                if (!c.decorating && !c.gameDone[i]) {
                    PacketDistributor.sendToPlayer(p, new ScenePacket(ScenePacket.GAME, "", i + 1, 0, 0));
                }
                return true;
            }
        }
        return false;
    }
}
