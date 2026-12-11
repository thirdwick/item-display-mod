package com.thirdwick.itemdisplay.config;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.annotations.Button;
import cc.polyfrost.oneconfig.config.annotations.Color;
import cc.polyfrost.oneconfig.config.annotations.CustomOption;
import cc.polyfrost.oneconfig.config.annotations.Dropdown;
import cc.polyfrost.oneconfig.config.annotations.HUD;
import cc.polyfrost.oneconfig.config.annotations.Number;
import cc.polyfrost.oneconfig.config.annotations.Slider;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.config.annotations.Text;
import cc.polyfrost.oneconfig.config.core.ConfigUtils;
import cc.polyfrost.oneconfig.config.core.OneColor;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;
import cc.polyfrost.oneconfig.config.elements.BasicOption;
import cc.polyfrost.oneconfig.config.elements.OptionPage;
import cc.polyfrost.oneconfig.config.elements.OptionSubcategory;
import com.thirdwick.itemdisplay.ItemDisplayMod;
import com.thirdwick.itemdisplay.data.DisplayStore;
import com.thirdwick.itemdisplay.hud.ItemDisplayHud;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ItemDisplayConfig extends Config {
    @HUD(name = "Item Displays", category = "HUD")
    public transient ItemDisplayHud itemDisplayHud;

    @CustomOption(id = "item-display-list")
    public transient String displayListOption = "";

    @Text(name = "Item registry ID", placeholder = "minecraft:golden_apple", category = "Item Selection", subcategory = "Add display")
    public transient String newItemId = "";

    @Number(name = "Metadata / damage", min = 0, max = 32767, step = 1, category = "Item Selection", subcategory = "Add display")
    public transient int newItemMetadata;

    @Button(name = "Add display", text = "Add item", category = "Item Selection", subcategory = "Add display")
    public transient Runnable addDisplayButton = new Runnable() {
        @Override
        public void run() {
            addDisplay();
        }
    };

    @Button(name = "Capture held item", text = "Capture", category = "Item Selection", subcategory = "Add display")
    public transient Runnable captureHeldItemButton = new Runnable() {
        @Override
        public void run() {
            captureHeldItem();
        }
    };

    @Number(name = "Selected display number", min = 1, max = 2147483647, step = 1, description = "Display numbers are shown in the tracked list above.", category = "Selected Display", subcategory = "Item")
    public transient int selectedDisplayNumber = 1;

    @Button(name = "Load selected display", text = "Load", category = "Selected Display", subcategory = "Item")
    public transient Runnable loadDisplayButton = new Runnable() {
        @Override
        public void run() {
            loadSelectedDisplay();
        }
    };

    @Text(name = "Item registry ID", placeholder = "minecraft:golden_apple", category = "Selected Display", subcategory = "Item")
    public transient String editItemId = "";

    @Number(name = "Metadata / damage", min = 0, max = 32767, step = 1, category = "Selected Display", subcategory = "Item")
    public transient int editMetadata;

    @Switch(name = "Enabled", category = "Selected Display", subcategory = "Appearance")
    public transient boolean editEnabled = true;

    @Dropdown(name = "Style", options = { "Icon + count", "Count only",
            "Name + count" }, category = "Selected Display", subcategory = "Appearance")
    public transient int editStyle;

    @Slider(name = "Item scale", min = 50, max = 200, step = 1, category = "Selected Display", subcategory = "Appearance")
    public transient float editSize = 120.0F;

    @Switch(name = "Item background", category = "Selected Display", subcategory = "Appearance")
    public transient boolean editBackgroundEnabled = true;

    @Slider(name = "Background opacity", min = 0, max = 100, step = 1, category = "Selected Display", subcategory = "Appearance")
    public transient float editBackgroundOpacity = 50.0F;

    @Color(name = "Count color", allowAlpha = true, category = "Selected Display", subcategory = "Appearance")
    public transient OneColor editCountColor = new OneColor(255, 255, 255, 255);

    @Switch(name = "Low-stock warning", category = "Selected Display", subcategory = "Warnings")
    public transient boolean editWarnLowStock = true;

    @Number(name = "Warn below", min = 0, max = 999, step = 1, category = "Selected Display", subcategory = "Warnings")
    public transient int editWarnBelow = 5;

    @Switch(name = "Show when count is zero", category = "Selected Display", subcategory = "Warnings")
    public transient boolean editShowAtZero;

    @Button(name = "Save selected display", text = "Save changes", category = "Selected Display", subcategory = "Actions")
    public transient Runnable saveDisplayButton = new Runnable() {
        @Override
        public void run() {
            saveSelectedDisplay();
        }
    };

    @Button(name = "Remove selected display", text = "Remove", category = "Selected Display", subcategory = "Actions")
    public transient Runnable removeDisplayButton = new Runnable() {
        @Override
        public void run() {
            removeSelectedDisplay();
        }
    };

    @Switch(name = "Enable displays", category = "HUD Settings")
    public transient boolean displaysEnabled = true;

    @Switch(name = "Count worn armor", category = "HUD Settings")
    public transient boolean countArmor;

    @Switch(name = "Count shulker contents", category = "HUD Settings")
    public transient boolean countShulkers;

    @Switch(name = "Hide while menus are open", category = "HUD Settings")
    public transient boolean hideWhileMenuOpen;

    @Dropdown(name = "Count format", options = { "Total items", "Stack count",
            "Items + stacks" }, category = "HUD Settings")
    public transient int countFormat;

    private final transient DisplayStore store;
    private transient String managerStatus = "";
    private transient int displayListOffset;
    private transient int loadedDisplayIndex = -1;
    private final transient Map<String, ItemDisplayHud> displayHudElements = new LinkedHashMap<String, ItemDisplayHud>();
    private final transient Map<String, Object> hudRegistryKeys = new LinkedHashMap<String, Object>();

    public ItemDisplayConfig(DisplayStore store) {
        super(new Mod("Item Display", ModType.UTIL_QOL), "itemdisplay.json");
        this.store = store;
        readGlobalSettings();
        if (store.getDisplayCount() > 0) {
            loadDisplay(0);
        } else {
            clearEditor();
        }
        initialize();
        addListener("selectedDisplayNumber", new Runnable() {
            @Override
            public void run() {
                loadSelectedDisplay();
            }
        });
        addListener("displaysEnabled", new Runnable() {
            @Override
            public void run() {
                saveGlobalSettings();
            }
        });
        addListener("countArmor", new Runnable() {
            @Override
            public void run() {
                saveGlobalSettings();
            }
        });
        addListener("countShulkers", new Runnable() {
            @Override
            public void run() {
                saveGlobalSettings();
            }
        });
        addListener("hideWhileMenuOpen", new Runnable() {
            @Override
            public void run() {
                saveGlobalSettings();
            }
        });
        addListener("countFormat", new Runnable() {
            @Override
            public void run() {
                saveGlobalSettings();
            }
        });
        addDisplaySettingListener("editEnabled");
        addDisplaySettingListener("editStyle");
        addDisplaySettingListener("editSize");
        addDisplaySettingListener("editBackgroundEnabled");
        addDisplaySettingListener("editBackgroundOpacity");
        addDisplaySettingListener("editCountColor");
        addDisplaySettingListener("editWarnLowStock");
        addDisplaySettingListener("editWarnBelow");
        addDisplaySettingListener("editShowAtZero");
        refreshDisplayHudElements();
    }

    @Override
    protected BasicOption getCustomOption(Field field, cc.polyfrost.oneconfig.config.annotations.CustomOption option,
            OptionPage page, Mod mod, boolean migrating) {
        if (!"item-display-list".equals(option.id())) {
            return null;
        }
        OptionSubcategory subcategory = ConfigUtils.getSubCategory(page, "Item Selection", "Displays");
        DisplayListOption listOption = new DisplayListOption(field, this, store);
        subcategory.options.add(listOption);
        return listOption;
    }

    private void readGlobalSettings() {
        DisplayStore.GlobalSettings settings = store.getSettings();
        displaysEnabled = settings.enabled;
        countArmor = settings.countArmor;
        countShulkers = settings.countShulkers;
        hideWhileMenuOpen = settings.hideWhileMenuOpen;
        countFormat = settings.countFormat;
    }

    private void saveGlobalSettings() {
        DisplayStore.GlobalSettings settings = store.getSettings();
        settings.enabled = displaysEnabled;
        settings.countArmor = countArmor;
        settings.countShulkers = countShulkers;
        settings.hideWhileMenuOpen = hideWhileMenuOpen;
        settings.countFormat = countFormat;
        try {
            store.setSettings(settings);
            managerStatus = "";
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not save global settings.", exception);
        }
    }

    private void addDisplaySettingListener(String fieldName) {
        addListener(fieldName, new Runnable() {
            @Override
            public void run() {
                saveSelectedDisplaySettings();
            }
        });
    }

    private void addDisplay() {
        DisplayStore.Display display = new DisplayStore.Display();
        display.itemId = newItemId;
        display.metadata = newItemMetadata;
        try {
            int index = store.addDisplay(display);
            boolean hudsReady = refreshDisplayHudElements();
            selectedDisplayNumber = index + 1;
            displayListOffset = Math.max(0, store.getDisplayCount() - DisplayListOption.VISIBLE_ROWS);
            loadDisplay(index);
            managerStatus = hudsReady ? "Added " + display.itemId + "."
                    : "Could not register all item HUDs; check the log for details.";
            save();
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not add display.", exception);
        }
    }

    private void captureHeldItem() {
        ItemStack held = Minecraft.getMinecraft().thePlayer == null ? null
                : Minecraft.getMinecraft().thePlayer.getHeldItem();
        if (held == null || held.getItem().getRegistryName() == null) {
            managerStatus = "Hold a registered item before capturing it.";
            return;
        }
        DisplayStore.Display display = new DisplayStore.Display();
        display.itemId = held.getItem().getRegistryName().toString();
        display.metadata = held.getItemDamage();
        try {
            int index = store.addDisplay(display);
            boolean hudsReady = refreshDisplayHudElements();
            newItemId = display.itemId;
            newItemMetadata = display.metadata;
            selectedDisplayNumber = index + 1;
            displayListOffset = Math.max(0, store.getDisplayCount() - DisplayListOption.VISIBLE_ROWS);
            loadDisplay(index);
            managerStatus = hudsReady ? "Captured " + held.getDisplayName() + "."
                    : "Could not register all item HUDs; check the log for details.";
            save();
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not capture held item.", exception);
        }
    }

    private void loadSelectedDisplay() {
        int index = selectedDisplayNumber - 1;
        if (index < 0 || index >= store.getDisplayCount()) {
            managerStatus = "Choose a display number from the tracked list.";
            return;
        }
        loadDisplay(index);
    }

    void selectDisplay(int index) {
        selectedDisplayNumber = index + 1;
        loadDisplay(index);
    }

    private void loadDisplay(int index) {
        DisplayStore.Display display = store.getDisplay(index);
        loadedDisplayIndex = index;
        selectedDisplayNumber = index + 1;
        displayListOffset = index / DisplayListOption.VISIBLE_ROWS * DisplayListOption.VISIBLE_ROWS;
        editItemId = display.itemId;
        editMetadata = display.metadata;
        editEnabled = display.enabled;
        editStyle = "COUNT_ONLY".equals(display.style) ? 1 : "NAME_COUNT".equals(display.style) ? 2 : 0;
        editSize = display.sizePercent;
        editBackgroundEnabled = display.backgroundEnabled;
        editBackgroundOpacity = display.backgroundOpacity;
        editCountColor = colorFromArgb(display.countColor);
        editWarnLowStock = display.warnLowStock;
        editWarnBelow = display.warnBelow;
        editShowAtZero = display.showAtZero;
        managerStatus = "Editing display " + (index + 1) + ".";
    }

    private void saveSelectedDisplay() {
        int index = loadedDisplayIndex;
        if (index < 0 || index >= store.getDisplayCount()) {
            managerStatus = "Choose a display from the tracked list first.";
            return;
        }
        DisplayStore.Display display = store.getDisplay(index);
        display.itemId = editItemId;
        display.metadata = editMetadata;
        applyDisplaySettings(display);
        try {
            store.updateDisplay(index, display);
            managerStatus = "Saved display " + (index + 1) + ".";
            save();
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not save display.", exception);
        }
    }

    private void saveSelectedDisplaySettings() {
        int index = loadedDisplayIndex;
        if (index < 0 || index >= store.getDisplayCount()) {
            return;
        }
        DisplayStore.Display display = store.getDisplay(index);
        applyDisplaySettings(display);
        try {
            store.updateDisplay(index, display);
            managerStatus = "Updated settings for display " + (index + 1) + ".";
            save();
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not update display settings.", exception);
        }
    }

    private void applyDisplaySettings(DisplayStore.Display display) {
        display.enabled = editEnabled;
        display.style = editStyle == 1 ? "COUNT_ONLY" : editStyle == 2 ? "NAME_COUNT" : "ICON_COUNT";
        display.sizePercent = Math.round(editSize);
        display.backgroundEnabled = editBackgroundEnabled;
        display.backgroundOpacity = Math.round(editBackgroundOpacity);
        display.countColor = editCountColor == null ? 0xFFFFFFFF : editCountColor.getRGB();
        display.warnLowStock = editWarnLowStock;
        display.warnBelow = editWarnBelow;
        display.showAtZero = editShowAtZero;
    }

    private void removeSelectedDisplay() {
        int index = loadedDisplayIndex;
        if (index < 0 || index >= store.getDisplayCount()) {
            managerStatus = "Choose a display from the tracked list first.";
            return;
        }
        try {
            store.removeDisplay(index);
            boolean hudsReady = refreshDisplayHudElements();
            if (store.getDisplayCount() == 0) {
                selectedDisplayNumber = 1;
                clearEditor();
            } else {
                loadDisplay(Math.min(index, store.getDisplayCount() - 1));
            }
            displayListOffset = Math.min(displayListOffset,
                    Math.max(0, store.getDisplayCount() - DisplayListOption.VISIBLE_ROWS));
            managerStatus = hudsReady ? "Removed display."
                    : "Could not unregister all item HUDs; check the log for details.";
            save();
        } catch (IOException | IllegalArgumentException exception) {
            reportError("Could not remove display.", exception);
        }
    }

    private void clearEditor() {
        loadedDisplayIndex = -1;
        editItemId = "";
        editMetadata = 0;
        editEnabled = true;
        editStyle = 0;
        editSize = 120.0F;
        editBackgroundEnabled = true;
        editBackgroundOpacity = 50.0F;
        editCountColor = new OneColor(255, 255, 255, 255);
        editWarnLowStock = true;
        editWarnBelow = 5;
        editShowAtZero = false;
    }

    private void reportError(String message, Exception exception) {
        managerStatus = message + " " + exception.getMessage();
        ItemDisplayMod.LOGGER.error(message, exception);
    }

    static OneColor colorFromArgb(int argb) {
        return new OneColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255);
    }

    String getManagerStatus() {
        return managerStatus;
    }

    void setManagerStatus(String status) {
        managerStatus = status;
    }

    int getDisplayListOffset() {
        return displayListOffset;
    }

    void setDisplayListOffset(int offset) {
        displayListOffset = offset;
    }

    public boolean refreshDisplayHudElements() {
        List<DisplayStore.Display> displays = store.getDisplays();
        Set<String> displayIds = new HashSet<String>();
        boolean success = true;
        for (DisplayStore.Display display : displays) {
            displayIds.add(display.id);
        }

        for (String id : new HashSet<String>(displayHudElements.keySet())) {
            if (!displayIds.contains(id)) {
                boolean removed = unregisterHudElement(id);
                success &= removed;
                if (!removed) {
                    displayHudElements.get(id).deactivate();
                } else {
                    displayHudElements.remove(id);
                }
            }
        }

        for (DisplayStore.Display display : displays) {
            if (displayHudElements.containsKey(display.id)) {
                continue;
            }
            ItemDisplayHud hud = new ItemDisplayHud(store, display);
            if (registerHudElement(display.id, hud)) {
                displayHudElements.put(display.id, hud);
            } else {
                success = false;
            }
        }
        return success;
    }

    private boolean registerHudElement(final String id, ItemDisplayHud hud) {
        try {
            final Field hudField = ItemDisplayConfig.class.getField("itemDisplayHud");
            Map.Entry<Field, Object> key = new Map.Entry<Field, Object>() {
                @Override
                public Field getKey() {
                    return hudField;
                }

                @Override
                public Object getValue() {
                    return ItemDisplayConfig.this;
                }

                @Override
                public Object setValue(Object value) {
                    return null;
                }
            };
            hud.position.setHud(hud);
            hud.setConfig(this);
            getHudRegistry().put(key, hud);
            hudRegistryKeys.put(id, key);
            return true;
        } catch (ReflectiveOperationException | IllegalStateException | SecurityException exception) {
            reportError("Could not register an individual item HUD.", exception);
            return false;
        }
    }

    private boolean unregisterHudElement(String id) {
        Object key = hudRegistryKeys.get(id);
        if (key == null) {
            return true;
        }
        try {
            getHudRegistry().remove(key);
            hudRegistryKeys.remove(id);
            return true;
        } catch (ReflectiveOperationException | IllegalStateException | SecurityException exception) {
            reportError("Could not unregister an individual item HUD.", exception);
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<Object, Object> getHudRegistry() throws ReflectiveOperationException {
        Class<?> hudCore = Class.forName("cc.polyfrost.oneconfig.internal.hud.HudCore");
        Object registry = hudCore.getField("huds").get(null);
        if (!(registry instanceof Map<?, ?>)) {
            throw new IllegalStateException("OneConfig HUD registry is not a map.");
        }
        return (Map<Object, Object>) registry;
    }
}
