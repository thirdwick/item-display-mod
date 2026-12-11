package com.thirdwick.itemdisplay.command;

import com.thirdwick.itemdisplay.ItemDisplayMod;
import com.thirdwick.itemdisplay.data.DisplayStore;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

public class ItemHudCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "itemhud";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/itemhud [table | capture]";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            ItemDisplayMod.config.openGui();
            return;
        }

        if (args.length == 1 && "table".equalsIgnoreCase(args[0])) {
            ItemDisplayMod.config.openGui();
            return;
        }

        if (args.length == 1 && "capture".equalsIgnoreCase(args[0])) {
            if (Minecraft.getMinecraft().thePlayer == null) {
                throw new CommandException("You must be in a world to capture an item.");
            }
            ItemStack held = Minecraft.getMinecraft().thePlayer.getHeldItem();
            if (held == null) {
                throw new CommandException("Hold an item before capturing it.");
            }
            if (held.getItem().getRegistryName() == null) {
                throw new CommandException("The held item has no registry ID and cannot be captured.");
            }

            boolean hudsReady;
            try {
                DisplayStore.Display display = new DisplayStore.Display();
                display.itemId = held.getItem().getRegistryName().toString();
                display.metadata = held.getItemDamage();
                ItemDisplayMod.displayStore.addDisplay(display);
                hudsReady = ItemDisplayMod.config.refreshDisplayHudElements();
            } catch (java.io.IOException | IllegalArgumentException exception) {
                throw new CommandException("Could not save captured item: " + exception.getMessage());
            }
            if (!hudsReady) {
                throw new CommandException("Item was saved, but its HUD could not be registered. Check the log.");
            }
            sender.addChatMessage(new ChatComponentText("Added " + held.getDisplayName() + " to your item displays."));
            return;
        }

        throw new CommandException(getCommandUsage(sender));
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }
}
