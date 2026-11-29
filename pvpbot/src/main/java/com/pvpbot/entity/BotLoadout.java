package com.pvpbot.entity;

import com.pvpbot.logic.Kit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The actual items behind each kit. Edit this file to change what a kit contains. */
public record BotLoadout(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet,
                         ItemStack weapon, ItemStack axe, ItemStack offhand) {

    public static BotLoadout of(Kit kit, ServerPlayer player) {
        return switch (kit) {
            case IRON -> new BotLoadout(
                    stack(Items.IRON_HELMET), stack(Items.IRON_CHESTPLATE),
                    stack(Items.IRON_LEGGINGS), stack(Items.IRON_BOOTS),
                    stack(Items.IRON_SWORD), ItemStack.EMPTY, ItemStack.EMPTY);
            case DIAMOND -> new BotLoadout(
                    stack(Items.DIAMOND_HELMET), stack(Items.DIAMOND_CHESTPLATE),
                    stack(Items.DIAMOND_LEGGINGS), stack(Items.DIAMOND_BOOTS),
                    stack(Items.DIAMOND_SWORD), ItemStack.EMPTY, ItemStack.EMPTY);
            case AXE_SHIELD -> new BotLoadout(
                    stack(Items.DIAMOND_HELMET), stack(Items.DIAMOND_CHESTPLATE),
                    stack(Items.DIAMOND_LEGGINGS), stack(Items.DIAMOND_BOOTS),
                    stack(Items.DIAMOND_SWORD), stack(Items.DIAMOND_AXE), stack(Items.SHIELD));
            case NETHERITE -> new BotLoadout(
                    stack(Items.NETHERITE_HELMET), stack(Items.NETHERITE_CHESTPLATE),
                    stack(Items.NETHERITE_LEGGINGS), stack(Items.NETHERITE_BOOTS),
                    stack(Items.NETHERITE_SWORD), stack(Items.NETHERITE_AXE), stack(Items.SHIELD));
            case NO_ARMOR -> new BotLoadout(
                    ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                    stack(Items.STONE_SWORD), ItemStack.EMPTY, ItemStack.EMPTY);
            case MIRROR -> mirror(player);
        };
    }

    private static BotLoadout mirror(ServerPlayer player) {
        ItemStack weapon = copy(player, EquipmentSlot.MAINHAND);
        if (weapon.isEmpty()) {
            weapon = stack(Items.IRON_SWORD);
        }
        return new BotLoadout(
                copy(player, EquipmentSlot.HEAD), copy(player, EquipmentSlot.CHEST),
                copy(player, EquipmentSlot.LEGS), copy(player, EquipmentSlot.FEET),
                weapon, ItemStack.EMPTY, copy(player, EquipmentSlot.OFFHAND));
    }

    private static ItemStack copy(ServerPlayer player, EquipmentSlot slot) {
        return player.getItemBySlot(slot).copy();
    }

    private static ItemStack stack(Item item) {
        return new ItemStack(item);
    }
}
