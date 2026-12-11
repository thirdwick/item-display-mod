package com.thirdwick.itemdisplay.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.thirdwick.itemdisplay.util.ItemStackUtil;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DisplayStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final File file;
    private final List<Display> displays = new ArrayList<Display>();
    private GlobalSettings settings = new GlobalSettings();

    public DisplayStore(File file) {
        this.file = file;
    }

    public void load() throws IOException {
        displays.clear();
        settings = new GlobalSettings();
        if (!file.isFile()) {
            return;
        }

        boolean migrated = false;
        Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8);
        try {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            if (root.has("displays")) {
                StoreData data = GSON.fromJson(root, StoreData.class);
                if (data == null || data.displays == null) {
                    throw new IOException("Display settings are empty or invalid.");
                }
                if (data.settings != null) {
                    settings = data.settings;
                    settings.normalize();
                }
                Set<String> displayIds = new HashSet<String>();
                for (Display display : data.displays) {
                    if (display != null) {
                        if (display.id == null || display.id.trim().isEmpty() || displayIds.contains(display.id)) {
                            display.id = UUID.randomUUID().toString();
                            migrated = true;
                        }
                        display.normalize();
                        displayIds.add(display.id);
                        displays.add(display);
                    }
                }
            } else if (root.has("groups")) {
                migrateGroups(root);
                migrated = true;
            }
        } catch (RuntimeException exception) {
            throw new IOException("Could not parse display settings.", exception);
        } finally {
            reader.close();
        }
        if (migrated) {
            save();
        }
    }

    public List<Display> getDisplays() {
        List<Display> copy = new ArrayList<Display>(displays.size());
        for (Display display : displays) {
            copy.add(new Display(display));
        }
        return Collections.unmodifiableList(copy);
    }

    public Display getDisplay(int index) {
        return new Display(displays.get(index));
    }

    public Display getDisplay(String id) {
        for (Display display : displays) {
            if (display.id.equals(id)) {
                return new Display(display);
            }
        }
        throw new IllegalArgumentException("Display no longer exists: " + id);
    }

    public int getDisplayCount() {
        return displays.size();
    }

    public GlobalSettings getSettings() {
        return new GlobalSettings(settings);
    }

    public void setSettings(GlobalSettings updated) throws IOException {
        if (updated == null) {
            throw new IllegalArgumentException("Global settings are required.");
        }
        settings = new GlobalSettings(updated);
        settings.normalize();
        save();
    }

    public int addDisplay(Display display) throws IOException {
        Display validated = validate(display);
        displays.add(validated);
        save();
        return displays.size() - 1;
    }

    public void updateDisplay(int index, Display display) throws IOException {
        displays.set(index, validate(display));
        save();
    }

    public void setEnabled(int index, boolean enabled) throws IOException {
        displays.get(index).enabled = enabled;
        save();
    }

    public void removeDisplay(int index) throws IOException {
        displays.remove(index);
        save();
    }

    public void updateHudPosition(String id, float x, float y) throws IOException {
        if (Float.isNaN(x) || Float.isInfinite(x) || Float.isNaN(y) || Float.isInfinite(y)) {
            throw new IllegalArgumentException("HUD position must be finite.");
        }
        for (Display display : displays) {
            if (display.id.equals(id)) {
                display.hudX = clamp(x, -10000.0F, 10000.0F);
                display.hudY = clamp(y, -10000.0F, 10000.0F);
                display.hudPositionSet = true;
                save();
                return;
            }
        }
        throw new IllegalArgumentException("Display no longer exists: " + id);
    }

    private void migrateGroups(JsonObject root) {
        LegacyData legacy = GSON.fromJson(root, LegacyData.class);
        if (legacy == null || legacy.groups == null) {
            return;
        }
        for (LegacyGroup group : legacy.groups) {
            if (group == null || group.items == null) {
                continue;
            }
            for (LegacyItem item : group.items) {
                if (item == null || item.itemId == null || item.itemId.trim().isEmpty()) {
                    continue;
                }
                Display display = new Display();
                display.id = UUID.randomUUID().toString();
                display.itemId = item.itemId;
                display.metadata = Math.max(0, item.metadata);
                displays.add(display);
            }
        }
    }

    private Display validate(Display source) {
        if (source == null || source.itemId == null || source.itemId.trim().isEmpty()) {
            throw new IllegalArgumentException("Choose an item before saving the display.");
        }
        if (ItemStackUtil.create(source.itemId, source.metadata, 1) == null) {
            throw new IllegalArgumentException("Unknown item registry ID: " + source.itemId);
        }
        Display result = new Display(source);
        result.itemId = result.itemId.trim();
        result.normalize();
        return result;
    }

    private void save() throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("Could not create display settings directory: " + parent);
        }
        File temporaryFile = new File(parent, file.getName() + ".tmp");
        try {
            Writer writer = Files.newBufferedWriter(temporaryFile.toPath(), StandardCharsets.UTF_8);
            try {
                GSON.toJson(new StoreData(displays, settings), writer);
            } finally {
                writer.close();
            }
            try {
                Files.move(temporaryFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile.toPath());
        }
    }

    public static final class Display {
        public String id;
        public String itemId = "";
        public int metadata;
        public boolean enabled = true;
        public String style = "ICON_COUNT";
        public int sizePercent = 120;
        public boolean backgroundEnabled = true;
        public float hudX;
        public float hudY;
        public boolean hudPositionSet;
        public int backgroundOpacity = 50;
        public int countColor = 0xFFFFFFFF;
        public boolean warnLowStock = true;
        public int warnBelow = 5;
        public boolean showAtZero;

        public Display() {
        }

        private Display(Display source) {
            id = source.id;
            itemId = source.itemId;
            metadata = source.metadata;
            enabled = source.enabled;
            style = source.style;
            sizePercent = source.sizePercent;
            backgroundEnabled = source.backgroundEnabled;
            hudX = source.hudX;
            hudY = source.hudY;
            hudPositionSet = source.hudPositionSet;
            backgroundOpacity = source.backgroundOpacity;
            countColor = source.countColor;
            warnLowStock = source.warnLowStock;
            warnBelow = source.warnBelow;
            showAtZero = source.showAtZero;
        }

        private void normalize() {
            if (id == null || id.trim().isEmpty()) {
                id = UUID.randomUUID().toString();
            }
            if (itemId == null) {
                itemId = "";
            }
            metadata = clamp(metadata, 0, 32767);
            if (!"COUNT_ONLY".equals(style) && !"NAME_COUNT".equals(style)) {
                style = "ICON_COUNT";
            }
            sizePercent = clamp(sizePercent, 50, 200);
            backgroundOpacity = clamp(backgroundOpacity, 0, 100);
            hudX = clamp(hudX, -10000.0F, 10000.0F);
            hudY = clamp(hudY, -10000.0F, 10000.0F);
            warnBelow = clamp(warnBelow, 0, 999);
        }
    }

    public static final class GlobalSettings {
        public boolean enabled = true;
        public boolean countArmor = false;
        public boolean countShulkers;
        public boolean hideWhileMenuOpen;
        public int countFormat;

        public GlobalSettings() {
        }

        private GlobalSettings(GlobalSettings source) {
            enabled = source.enabled;
            countArmor = source.countArmor;
            countShulkers = source.countShulkers;
            hideWhileMenuOpen = source.hideWhileMenuOpen;
            countFormat = source.countFormat;
        }

        private void normalize() {
            countFormat = clamp(countFormat, 0, 2);
        }
    }

    private static final class StoreData {
        private List<Display> displays;
        private GlobalSettings settings;

        private StoreData(List<Display> displays, GlobalSettings settings) {
            this.displays = displays;
            this.settings = settings;
        }
    }

    private static final class LegacyData {
        private List<LegacyGroup> groups;
    }

    private static final class LegacyGroup {
        private List<LegacyItem> items;
    }

    private static final class LegacyItem {
        private String itemId;
        private int metadata;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
