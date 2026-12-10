package com.newyear;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;

public class NewYearScreen extends Screen {
    private Button friends;
    private Button open;

    public NewYearScreen() {
        super(Component.literal("New Year"));
    }

    private boolean isHost() {
        return Minecraft.getInstance().getSingleplayerServer() != null;
    }

    @Override
    protected void init() {
        if (!isHost()) return;
        int cx = width / 2;
        int y = height / 2 - 20;
        addRenderableWidget(Button.builder(Component.literal("Играть одному"),
                b -> PacketDistributor.sendToServer(new StartPacket(false)))
                .bounds(cx - 110, y, 220, 20).build());
        friends = addRenderableWidget(Button.builder(Component.literal("Играть с друзьями"),
                b -> PacketDistributor.sendToServer(new StartPacket(true)))
                .bounds(cx - 110, y + 26, 220, 20).build());
        open = addRenderableWidget(Button.builder(Component.literal("Открыть мир для друзей по сети"), b -> {
            Minecraft mc = Minecraft.getInstance();
            IntegratedServer srv = mc.getSingleplayerServer();
            if (srv != null && !srv.isPublished()) {
                srv.publishServer(GameType.SURVIVAL, false, HttpUtil.getAvailablePort());
                mc.gui.getChat().addMessage(Component.literal("Мир открыт для сети. Друзья увидят его в разделе «Сетевая игра»."));
            }
        }).bounds(cx - 110, y + 52, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(cx - 110, y + 86, 220, 20).build());
    }

    private int online() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() == null ? 1 : mc.getConnection().getOnlinePlayers().size();
    }

    @Override
    public void tick() {
        if (friends != null) friends.active = online() >= 2;
        if (open != null) {
            IntegratedServer srv = Minecraft.getInstance().getSingleplayerServer();
            open.active = srv != null && !srv.isPublished();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f - 85, 0);
        g.pose().scale(3f, 3f, 1f);
        g.drawCenteredString(font, "NEW YEAR", 0, 0, 0xFFE6B800);
        g.pose().popPose();
        if (isHost()) {
            g.drawCenteredString(font, "Игроков онлайн: " + online() + " из 5", width / 2, height / 2 - 48, 0xFFFFFFFF);
            g.drawCenteredString(font, "Сначала откройте мир для сети, дождитесь друзей и нажмите «Играть с друзьями»",
                    width / 2, height / 2 + 82, 0xFFAAAAAA);
        } else {
            g.drawCenteredString(font, "Ждём, пока хозяин мира начнёт историю...", width / 2, height / 2, 0xFFFFFFFF);
        }
    }
}
