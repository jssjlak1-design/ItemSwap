package ru.itemswap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Item Swap: on the key you choose in Options > Controls, swaps the item in your left hand
 * (e.g. a sphere) with a totem of undying from your inventory. Press again to swap back.
 * The key is unbound by default.
 */
public class ItemSwapClient implements ClientModInitializer {
    public static final String MOD_ID = "itemswap";

    private static KeyMapping swapKey;

    /** Menu slot (in the player inventory menu) the totem was taken from, or -1. */
    private static int lastTotemMenuSlot = -1;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        swapKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.itemswap.swap",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (swapKey.consumeClick()) {
                swapOffhandTotem(client);
            }
        });
    }

    /** Inventory index (0-8 hotbar, 9-35 main) -> slot id in the player inventory menu. */
    private static int toMenuSlot(int invIndex) {
        return invIndex < 9 ? 36 + invIndex : invIndex;
    }

    private static void swapOffhandTotem(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null) {
            return;
        }
        if (player.containerMenu != player.inventoryMenu) {
            return; // another container is open
        }

        int containerId = player.inventoryMenu.containerId;
        boolean holdingTotem = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);

        int menuSlot = -1;
        if (holdingTotem) {
            // swap back: put the totem where it came from, bring the previous item back
            menuSlot = lastTotemMenuSlot;
        } else {
            Inventory inv = player.getInventory();
            for (int i = 0; i < 36; i++) {
                if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    menuSlot = toMenuSlot(i);
                    break;
                }
            }
        }

        if (menuSlot == -1) {
            player.displayClientMessage(Component.translatable("message.itemswap.no_totem"), true);
            return;
        }

        // button 40 = swap the clicked slot with the offhand
        client.gameMode.handleInventoryMouseClick(containerId, menuSlot, 40, ClickType.SWAP, player);
        lastTotemMenuSlot = holdingTotem ? -1 : menuSlot;
    }
}
