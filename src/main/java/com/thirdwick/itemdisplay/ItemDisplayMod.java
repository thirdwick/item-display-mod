package com.thirdwick.itemdisplay;

import com.thirdwick.itemdisplay.command.ItemHudCommand;
import com.thirdwick.itemdisplay.config.ItemDisplayConfig;
import com.thirdwick.itemdisplay.data.DisplayStore;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;

@Mod(modid = ItemDisplayMod.MOD_ID, name = ItemDisplayMod.NAME, version = ItemDisplayMod.VERSION, clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class ItemDisplayMod {
    public static final String MOD_ID = "itemdisplay";
    public static final String NAME = "Item Display";
    public static final String VERSION = "1.0.0";

    public static final Logger LOGGER = LogManager.getLogger(NAME);

    public static DisplayStore displayStore;
    public static ItemDisplayConfig config;

    @Mod.EventHandler
    public void onInitialize(FMLInitializationEvent event) {
        displayStore = new DisplayStore(
                new File(net.minecraft.client.Minecraft.getMinecraft().mcDataDir, "config/itemdisplay-items.json"));
        try {
            displayStore.load();
        } catch (IOException exception) {
            LOGGER.error("Could not load item display settings; starting with an empty list.", exception);
        }
        config = new ItemDisplayConfig(displayStore);
        ClientCommandHandler.instance.registerCommand(new ItemHudCommand());
    }
}
