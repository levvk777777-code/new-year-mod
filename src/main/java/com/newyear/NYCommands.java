package com.newyear;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = NewYear.MODID)
public class NYCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("newyear")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    PacketDistributor.sendToPlayer(p, ScenePacket.of(ScenePacket.MENU));
                    return 1;
                })
                .then(Commands.literal("stop").executes(c -> {
                    Scene.abort();
                    return 1;
                })));
    }
}
