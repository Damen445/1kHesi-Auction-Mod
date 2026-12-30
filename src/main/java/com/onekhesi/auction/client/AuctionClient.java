package com.onekhesi.auction.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.onekhesi.auction.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

public class AuctionClient implements ClientModInitializer {
    private static boolean openRequested;
    private int ticks;

    @Override
    public void onInitializeClient() {
        Data.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("onekhesi", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.onekhesi.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        KeyMapping dump = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.onekhesi.dump", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("khah").executes(context -> {
                    openRequested = true; // opened next tick, after the chat screen has closed
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ticks++;
            while (open.consumeClick()) openRequested = true;
            if (openRequested) {
                openRequested = false;
                client.setScreen(new AuctionScreen());
            }
            if (ticks % 5 == 0 && client.screen instanceof AbstractContainerScreen<?> screen && isAuction(screen)) {
                Data.scan(screen.getMenu());
            }
            if (ticks % 20 == 0) Data.prune();
            if (ticks % 600 == 0) Data.saveIfDirty();
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Data.onChat(message.getString());
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Data.saveIfDirty());

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("onekhesi", "toasts"), (graphics, delta) -> {
            if (Minecraft.getInstance().screen == null) {
                Hologram.render(graphics);
                Toasts.render(graphics);
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || !isAuction(container)) return;
            Screens.getButtons(screen).add(Button.builder(Component.literal("1kHesi Browser"), button -> {
                // close the server container properly before opening our own screen
                if (client.player != null) client.player.closeContainer();
                client.setScreen(new AuctionScreen());
            }).bounds(6, 6, 100, 20).build());
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> overlay(graphics, container));
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!dump.matches(event)) return true;
                Slot slot = ((AbstractContainerScreenAccessor) container).onekhesi$hoveredSlot();
                if (slot != null && slot.hasItem()) Data.dump(container.getTitle().getString(), slot.getItem());
                return false;
            });
        });
    }

    private static boolean isAuction(AbstractContainerScreen<?> screen) {
        return Data.onServer() && Data.isAuctionTitle(screen.getTitle().getString());
    }

    /** Only draws the mod title (and the tooltip-saved message) over the server screen. */
    private static void overlay(GuiGraphics g, AbstractContainerScreen<?> screen) {
        Minecraft mc = Minecraft.getInstance();
        AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
        g.drawCenteredString(mc.font, Ui.TITLE, screen.width / 2, Math.max(2, pos.onekhesi$topPos() - 12), Ui.TITLE_GREEN);
        Toasts.render(g);
    }
}
