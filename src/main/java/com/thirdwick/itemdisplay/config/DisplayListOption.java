package com.thirdwick.itemdisplay.config;

import cc.polyfrost.oneconfig.config.elements.BasicOption;
import cc.polyfrost.oneconfig.renderer.NanoVGHelper;
import cc.polyfrost.oneconfig.renderer.font.Fonts;
import cc.polyfrost.oneconfig.utils.InputHandler;
import com.thirdwick.itemdisplay.data.DisplayStore;
import com.thirdwick.itemdisplay.util.ItemStackUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

final class DisplayListOption extends BasicOption {
    static final int VISIBLE_ROWS = 5;

    private static final int ROW_HEIGHT = 34;
    private static final float OPTION_WIDTH = 944.0F;
    private static final float OPTION_HEIGHT = 300.0F;

    private final ItemDisplayConfig config;
    private final DisplayStore store;

    DisplayListOption(Field field, ItemDisplayConfig config, DisplayStore store) {
        super(field, config, "Tracked displays",
                "Click a row to edit it. Use the controls below to add, change, or remove displays.", "Item Selection",
                "Displays", 2);
        this.config = config;
        this.store = store;
    }

    @Override
    public int getHeight() {
        return (int) OPTION_HEIGHT;
    }

    @Override
    public void draw(long vg, int x, int y, InputHandler inputHandler) {
        NanoVGHelper renderer = NanoVGHelper.INSTANCE;
        List<DisplayStore.Display> displays = store.getDisplays();
        int maxOffset = Math.max(0, displays.size() - VISIBLE_ROWS);
        int offset = Math.max(0, Math.min(config.getDisplayListOffset(), maxOffset));
        config.setDisplayListOffset(offset);

        renderer.drawRoundedRect(vg, x, y, OPTION_WIDTH, OPTION_HEIGHT, 0xFF181E29, 8.0F);
        renderer.drawText(vg, "Tracked displays (" + displays.size() + ")", x + 16, y + 22, 0xFFF2F5FA, 16.0F,
                Fonts.MEDIUM);
        renderer.drawText(vg, "Select a display to edit its item and appearance.", x + 16, y + 40, 0xFF9BA8BA, 12.0F,
                Fonts.REGULAR);

        DisplayStore.GlobalSettings settings = store.getSettings();
        int selected = config.selectedDisplayNumber - 1;
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = offset + row;
            if (index >= displays.size()) {
                break;
            }
            DisplayStore.Display display = displays.get(index);
            int rowY = y + 48 + row * ROW_HEIGHT;
            boolean isSelected = index == selected;
            boolean hovered = inputHandler.isAreaHovered(x + 12, rowY, OPTION_WIDTH - 24, 31);
            int background = isSelected ? 0xFF35465D : hovered ? 0xFF283344 : 0xFF202835;
            renderer.drawRoundedRect(vg, x + 12, rowY, OPTION_WIDTH - 24, 31, background, 5.0F);

            ItemStack stack = ItemStackUtil.create(display.itemId, display.metadata, 1);
            String name = stack == null ? display.itemId : stack.getDisplayName();
            String detail = display.itemId + (display.metadata == 0 ? "" : "  |  Meta " + display.metadata) + "  |  "
                    + styleName(display.style) + "  |  " + display.sizePercent + "%" + "  |  Background "
                    + (display.backgroundEnabled ? display.backgroundOpacity + "%" : "off") + "  |  Position "
                    + (display.hudPositionSet ? Math.round(display.hudX) + ", " + Math.round(display.hudY) : "unset");
            int itemCount = ItemStackUtil.countInventory(minecraft.thePlayer, stack, settings.countArmor,
                    settings.countShulkers);

            renderer.drawText(vg, truncate(name, 44), x + 24, rowY + 14, 0xFFF2F5FA, 13.0F, Fonts.MEDIUM);
            renderer.drawText(vg, truncate(detail, 112), x + 24, rowY + 27, 0xFF9BA8BA, 10.0F, Fonts.REGULAR);
            renderer.drawText(vg, "Count: " + itemCount, x + OPTION_WIDTH - 190, rowY + 19,
                    display.warnLowStock && itemCount < display.warnBelow ? 0xFFFF7777 : 0xFFD3D9E3, 12.0F,
                    Fonts.REGULAR);

            int toggleX = x + (int) OPTION_WIDTH - 76;
            int toggleColor = display.enabled ? 0xFF34785C : 0xFF4A5261;
            if (inputHandler.isAreaHovered(toggleX, rowY + 6, 54, 19)) {
                toggleColor = lighten(toggleColor);
            }
            renderer.drawRoundedRect(vg, toggleX, rowY + 6, 54, 19, toggleColor, 4.0F);
            renderer.drawCenteredText(vg, display.enabled ? "ON" : "OFF", toggleX + 27, rowY + 19, 0xFFFFFFFF, 11.0F,
                    Fonts.MEDIUM);

            if (inputHandler.isAreaClicked(toggleX, rowY + 6, 54, 19)) {
                toggleDisplay(index, !display.enabled);
            } else if (inputHandler.isAreaClicked(x + 12, rowY, OPTION_WIDTH - 100, 31)) {
                config.selectDisplay(index);
            }
        }

        int navY = y + 226;
        drawButton(renderer, vg, inputHandler, (int) (x + OPTION_WIDTH - 176), navY, 70, 23, "Previous", offset > 0);
        drawButton(renderer, vg, inputHandler, (int) (x + OPTION_WIDTH - 94), navY, 70, 23, "Next",
                offset + VISIBLE_ROWS < displays.size());
        if (inputHandler.isAreaClicked(x + OPTION_WIDTH - 176, navY, 70, 23) && offset > 0) {
            config.setDisplayListOffset(Math.max(0, offset - VISIBLE_ROWS));
        }
        if (inputHandler.isAreaClicked(x + OPTION_WIDTH - 94, navY, 70, 23)
                && offset + VISIBLE_ROWS < displays.size()) {
            config.setDisplayListOffset(Math.min(maxOffset, offset + VISIBLE_ROWS));
        }
        String pageText = displays.isEmpty() ? "No displays added yet."
                : "Showing " + (offset + 1) + "-" + Math.min(displays.size(), offset + VISIBLE_ROWS) + " of "
                        + displays.size();
        renderer.drawText(vg, pageText, x + 16, navY + 15, 0xFF8997AA, 11.0F, Fonts.REGULAR);
        String status = config.getManagerStatus();
        if (status != null && !status.isEmpty()) {
            renderer.drawText(vg, truncate(status, 100), x + 16, y + 285,
                    status.startsWith("Could not") ? 0xFFFF7777 : 0xFF9BA8BA, 11.0F, Fonts.REGULAR);
        }
    }

    private void toggleDisplay(int index, boolean enabled) {
        try {
            store.setEnabled(index, enabled);
            config.selectDisplay(index);
            config.setManagerStatus("Updated display " + (index + 1) + ".");
        } catch (IOException | IllegalArgumentException exception) {
            config.setManagerStatus("Could not update display: " + exception.getMessage());
        }
    }

    private void drawButton(NanoVGHelper renderer, long vg, InputHandler inputHandler, int x, int y, int width,
            int height, String label, boolean enabled) {
        int color = enabled ? 0xFF35465D : 0xFF2A303A;
        if (enabled && inputHandler.isAreaHovered(x, y, width, height)) {
            color = lighten(color);
        }
        renderer.drawRoundedRect(vg, x, y, width, height, color, 4.0F);
        renderer.drawCenteredText(vg, label, x + width / 2.0F, y + height / 2.0F + 4.0F,
                enabled ? 0xFFFFFFFF : 0xFF78869A, 11.0F, Fonts.MEDIUM);
    }

    private static String styleName(String style) {
        if ("COUNT_ONLY".equals(style)) {
            return "Count only";
        }
        if ("NAME_COUNT".equals(style)) {
            return "Name + count";
        }
        return "Icon + count";
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value == null ? "" : value;
        }
        return value.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private static int lighten(int color) {
        return (color & 0xFF000000) | Math.min(255, ((color >> 16) & 255) + 18) << 16
                | Math.min(255, ((color >> 8) & 255) + 18) << 8 | Math.min(255, (color & 255) + 18);
    }
}
