package com.example.autotorchflower;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class AutoTorchflowerClient implements ClientModInitializer {

    private static final String MOD_ID = "autotorchflower";
    private static final int SEARCH_RADIUS = 4;
    private static final int VERTICAL_RANGE = 2;
    private static final double MAX_REACH_SQ = 4.5 * 4.5;
    private static final int ACTION_DELAY_TICKS = 4;       // 0.2s between actions
    private static final int NO_SEEDS_NOTICE_TICKS = 100;  // Warn at most every 5s

    private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "controls")
    );

    private static KeyMapping toggleKey;

    private boolean enabled = false;
    private int actionCooldownTicks = 0;
    private int noSeedsNoticeCooldown = 0;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autotorchflower.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                KEY_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) {
            return;
        }

        while (toggleKey.consumeClick()) {
            enabled = !enabled;
            actionCooldownTicks = 0;
            noSeedsNoticeCooldown = 0;
            sendStatus(client, enabled ? "§aON" : "§cOFF");
        }

        if (!enabled || client.gui.screen() != null) {
            return;
        }

        if (noSeedsNoticeCooldown > 0) {
            noSeedsNoticeCooldown--;
        }

        if (actionCooldownTicks > 0) {
            actionCooldownTicks--;
            return;
        }

        BlockPos playerPos = client.player.blockPosition();
        Vec3 eyePos = client.player.getEyePosition();

        // 1. Break any fully grown Torchflower standing on farmland within reach
        if (tryBreakMatureTorchflower(client, playerPos, eyePos)) {
            actionCooldownTicks = ACTION_DELAY_TICKS;
            return;
        }

        // 2. Replant Torchflower Seeds onto any empty farmland within reach
        if (tryPlantSeeds(client, playerPos, eyePos)) {
            actionCooldownTicks = ACTION_DELAY_TICKS;
        }
    }

    private boolean tryBreakMatureTorchflower(Minecraft client, BlockPos origin, Vec3 eyePos) {
        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-SEARCH_RADIUS, -VERTICAL_RANGE, -SEARCH_RADIUS),
                origin.offset(SEARCH_RADIUS, VERTICAL_RANGE, SEARCH_RADIUS))) {

            Vec3 center = Vec3.atCenterOf(pos);
            if (eyePos.distanceToSqr(center) > MAX_REACH_SQ) {
                continue;
            }

            BlockState state = client.level.getBlockState(pos);
            // Final growth stage is Blocks.TORCHFLOWER; immature stages are Blocks.TORCHFLOWER_CROP
            if (state.is(Blocks.TORCHFLOWER) && client.level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
                BlockPos target = pos.immutable();
                client.gameMode.startDestroyBlock(target, Direction.UP);
                client.player.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    private boolean tryPlantSeeds(Minecraft client, BlockPos origin, Vec3 eyePos) {
        BlockPos plantableFarmland = findEmptyFarmland(client, origin, eyePos);
        if (plantableFarmland == null) {
            return false;
        }

        InteractionHand seedHand = findAndSelectSeedHand(client);
        if (seedHand == null) {
            // Pull seeds from main inventory (slots 9-35) into the hotbar, then wait one cooldown cycle to sync
            if (pullSeedsFromInventory(client)) {
                return true;
            }

            if (noSeedsNoticeCooldown == 0) {
                sendStatus(client, "§eWaiting for Torchflower Seeds (inventory/hotbar/offhand)");
                noSeedsNoticeCooldown = NO_SEEDS_NOTICE_TICKS;
            }
            return false;
        }

        Vec3 hitVec = new Vec3(
                plantableFarmland.getX() + 0.5,
                plantableFarmland.getY() + 1.0,
                plantableFarmland.getZ() + 0.5
        );
        BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, plantableFarmland, false);

        client.gameMode.useItemOn(client.player, seedHand, hit);
        client.player.swing(seedHand);
        return true;
    }

    private BlockPos findEmptyFarmland(Minecraft client, BlockPos origin, Vec3 eyePos) {
        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-SEARCH_RADIUS, -VERTICAL_RANGE, -SEARCH_RADIUS),
                origin.offset(SEARCH_RADIUS, VERTICAL_RANGE, SEARCH_RADIUS))) {

            if (!client.level.getBlockState(pos).is(Blocks.FARMLAND)) {
                continue;
            }
            if (!client.level.getBlockState(pos.above()).isAir()) {
                continue;
            }

            Vec3 topFace = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            if (eyePos.distanceToSqr(topFace) <= MAX_REACH_SQ) {
                return pos.immutable();
            }
        }
        return null;
    }

    private InteractionHand findAndSelectSeedHand(Minecraft client) {
        if (client.player.getOffhandItem().is(Items.TORCHFLOWER_SEEDS)) {
            return InteractionHand.OFF_HAND;
        }

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (stack.is(Items.TORCHFLOWER_SEEDS)) {
                if (client.player.getInventory().getSelectedSlot() != slot) {
                    client.player.getInventory().setSelectedSlot(slot);
                }
                return InteractionHand.MAIN_HAND;
            }
        }

        return null;
    }

    private boolean pullSeedsFromInventory(Minecraft client) {
        // Avoid clicking slots if another container (chest, crafting table, etc.) is active
        if (client.player.containerMenu != client.player.inventoryMenu) {
            return false;
        }

        // Main inventory indices 9-35 match InventoryMenu slot indices 9-35
        for (int invSlot = 9; invSlot < 36; invSlot++) {
            ItemStack stack = client.player.getInventory().getItem(invSlot);
            if (!stack.is(Items.TORCHFLOWER_SEEDS)) {
                continue;
            }

            int targetHotbarSlot = findTargetHotbarSlot(client);
            client.gameMode.handleInventoryMouseClick(
                    client.player.inventoryMenu.containerId,
                    invSlot,
                    targetHotbarSlot,
                    ContainerInput.SWAP,
                    client.player
            );
            client.player.getInventory().setSelectedSlot(targetHotbarSlot);
            return true;
        }

        return false;
    }

    private int findTargetHotbarSlot(Minecraft client) {
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getItem(slot).isEmpty()) {
                return slot;
            }
        }
        // If all 9 hotbar slots are occupied, swap with the currently selected slot
        return client.player.getInventory().getSelectedSlot();
    }

    private void sendStatus(Minecraft client, String message) {
        client.player.sendOverlayMessage(Component.literal("§7[§6AutoTorchflower§7] " + message));
    }
}
