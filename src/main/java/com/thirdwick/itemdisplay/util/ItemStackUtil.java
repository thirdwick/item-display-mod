package com.thirdwick.itemdisplay.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public final class ItemStackUtil {
    private ItemStackUtil() {
    }

    public static ItemStack create(String itemId, int metadata, int stackSize) {
        if (itemId == null || itemId.trim().isEmpty()) {
            return null;
        }

        Item item;
        try {
            item = Item.itemRegistry.getObject(new net.minecraft.util.ResourceLocation(itemId.trim()));
        } catch (IllegalArgumentException exception) {
            return null;
        }
        if (item == null) {
            return null;
        }
        return new ItemStack(item, Math.max(1, Math.min(64, stackSize)), Math.max(0, metadata));
    }

    public static int countInventory(EntityPlayer player, ItemStack target) {
        return countInventory(player, target, false, false);
    }

    public static int countInventory(EntityPlayer player, ItemStack target, boolean countArmor, boolean countShulkers) {
        if (player == null || target == null) {
            return 0;
        }

        int count = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            count += countMatchingStack(stack, target, countShulkers);
        }
        if (countArmor) {
            for (ItemStack stack : player.inventory.armorInventory) {
                count += countMatchingStack(stack, target, countShulkers);
            }
        }
        return count;
    }

    public static int countStacks(EntityPlayer player, ItemStack target, boolean countArmor, boolean countShulkers) {
        if (player == null || target == null) {
            return 0;
        }

        int count = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            count += countMatchingStackCount(stack, target, countShulkers);
        }
        if (countArmor) {
            for (ItemStack stack : player.inventory.armorInventory) {
                count += countMatchingStackCount(stack, target, countShulkers);
            }
        }
        return count;
    }

    private static int countMatchingStack(ItemStack stack, ItemStack target, boolean countShulkers) {
        if (stack == null) {
            return 0;
        }
        int count = matches(stack, target) ? stack.stackSize : 0;
        return count + (countShulkers ? countShulkerContents(stack, target, false) : 0);
    }

    private static int countMatchingStackCount(ItemStack stack, ItemStack target, boolean countShulkers) {
        if (stack == null) {
            return 0;
        }
        int count = matches(stack, target) ? 1 : 0;
        return count + (countShulkers ? countShulkerContents(stack, target, true) : 0);
    }

    private static int countShulkerContents(ItemStack container, ItemStack target, boolean countStacks) {
        if (!container.hasTagCompound()) {
            return 0;
        }
        NBTTagCompound blockEntityTag = container.getTagCompound().getCompoundTag("BlockEntityTag");
        NBTTagList items = blockEntityTag.getTagList("Items", 10);
        int count = 0;
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound itemTag = items.getCompoundTagAt(i);
            Item item = Item.getByNameOrId(itemTag.getString("id"));
            if (item != null && item == target.getItem() && itemTag.getInteger("Damage") == target.getItemDamage()) {
                count += countStacks ? 1 : itemTag.getByte("Count");
            }
        }
        return count;
    }

    private static boolean matches(ItemStack stack, ItemStack target) {
        return stack.getItem() == target.getItem() && stack.getItemDamage() == target.getItemDamage();
    }
}
