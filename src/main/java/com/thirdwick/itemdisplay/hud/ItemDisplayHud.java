package com.thirdwick.itemdisplay.hud;

import cc.polyfrost.oneconfig.config.core.OneColor;
import cc.polyfrost.oneconfig.hud.BasicHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.thirdwick.itemdisplay.ItemDisplayMod;
import com.thirdwick.itemdisplay.data.DisplayStore;
import com.thirdwick.itemdisplay.util.ItemStackUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

import java.io.IOException;

public class ItemDisplayHud extends BasicHud {
    private static final int ICON_SIZE = 16;
    private static final int HORIZONTAL_PADDING = 4;
    private static final int VERTICAL_PADDING = 2;

    private final DisplayStore store;
    private final String displayId;
    private boolean positionPending;
    private float pendingX;
    private float pendingY;

    public ItemDisplayHud(DisplayStore store, DisplayStore.Display display) {
        super(true, 16.0F, 16.0F, 1.0F, false, false, 0.0F, 0.0F, 0.0F, new OneColor(0, 0, 0, 0), false, 0.0F,
                new OneColor(0, 0, 0, 0));
        this.store = store;
        this.displayId = display.id;
        position.setHud(this);
        if (display.hudPositionSet) {
            position.setPosition(display.hudX, display.hudY);
        } else {
            float[] initialPosition = initialPosition(store, display.id);
            position.setPosition(initialPosition[0], initialPosition[1]);
        }
    }

    public void deactivate() {
        enabled = false;
    }

    @Override
    protected boolean shouldDrawBackground() {
        return false;
    }

    @Override
    protected void preRender(boolean example) {
        super.preRender(example);
        background = false;
        rounded = false;
        paddingX = 0.0F;
        paddingY = 0.0F;
        border = false;
    }

    @Override
    protected void draw(UMatrixStack matrixStack, float x, float y, float hudScale, boolean example) {
        DisplayStore.Display display = store.getDisplay(displayId);
        syncPosition(display, x, y);
        DisplayStore.GlobalSettings settings = store.getSettings();
        boolean preview = example || isHudEditorOpen();
        if ((!settings.enabled || !display.enabled) && !preview) {
            return;
        }
        if (!preview && shouldHideForScreen(settings)) {
            return;
        }

        Cell cell = createCell(display, settings, preview, hudScale);
        if (cell == null) {
            return;
        }

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, 0.0F);
            GlStateManager.scale(cell.scale, cell.scale, 1.0F);
            if (display.backgroundEnabled && display.backgroundOpacity > 0) {
                int alpha = display.backgroundOpacity * 255 / 100;
                Gui.drawRect(0, 0, cell.width, cell.height, alpha << 24);
            }
            if (cell.stack != null && cell.iconSize > 0) {
                drawItem(cell.stack, HORIZONTAL_PADDING, (cell.height - cell.iconSize) / 2);
            }
            int labelX = cell.iconSize == 0 ? HORIZONTAL_PADDING : HORIZONTAL_PADDING + cell.iconSize + 5;
            int labelY = (cell.height - Minecraft.getMinecraft().fontRendererObj.FONT_HEIGHT) / 2;
            Minecraft.getMinecraft().fontRendererObj.drawString(cell.label, labelX, labelY, cell.labelColor);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @Override
    protected float getWidth(float hudScale, boolean example) {
        DisplayStore.Display display = store == null ? null : store.getDisplay(displayId);
        if (display == null) {
            return 48.0F;
        }
        Cell cell = createCell(display, store.getSettings(), example || isHudEditorOpen(), hudScale);
        return cell == null ? 0.0F : cell.width * cell.scale;
    }

    @Override
    protected float getHeight(float hudScale, boolean example) {
        DisplayStore.Display display = store == null ? null : store.getDisplay(displayId);
        if (display == null) {
            return 24.0F;
        }
        Cell cell = createCell(display, store.getSettings(), example || isHudEditorOpen(), hudScale);
        return cell == null ? 0.0F : cell.height * cell.scale;
    }

    private static Cell createCell(DisplayStore.Display display, DisplayStore.GlobalSettings settings, boolean example,
            float hudScale) {
        if ((!display.enabled || !settings.enabled) && !example) {
            return null;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        ItemStack stack = ItemStackUtil.create(display.itemId, display.metadata, 1);
        if (stack == null) {
            return null;
        }
        int itemCount = ItemStackUtil.countInventory(minecraft.thePlayer, stack, settings.countArmor,
                settings.countShulkers);
        if (itemCount == 0 && !display.showAtZero && !example) {
            return null;
        }
        int stackCount = ItemStackUtil.countStacks(minecraft.thePlayer, stack, settings.countArmor,
                settings.countShulkers);
        String countText = formatCount(itemCount, stackCount, settings.countFormat);
        String label = "COUNT_ONLY".equals(display.style) ? countText
                : "NAME_COUNT".equals(display.style) ? stack.getDisplayName() + "  " + countText : countText;
        int iconSize = "COUNT_ONLY".equals(display.style) ? 0 : ICON_SIZE;
        float scale = hudScale * display.sizePercent / 100.0F;
        int iconWidth = iconSize == 0 ? 0 : iconSize + 5;
        int availableWidth = Math.max(16, Math.round((new ScaledResolution(minecraft).getScaledWidth() - 32) / scale)
                - iconWidth - HORIZONTAL_PADDING * 2);
        if (minecraft.fontRendererObj.getStringWidth(label) > availableWidth) {
            label = minecraft.fontRendererObj.trimStringToWidth(label, availableWidth);
        }
        int width = HORIZONTAL_PADDING * 2 + iconWidth + minecraft.fontRendererObj.getStringWidth(label);
        int height = Math.max(iconSize, minecraft.fontRendererObj.FONT_HEIGHT) + VERTICAL_PADDING * 2;
        int labelColor = display.warnLowStock && itemCount < display.warnBelow ? 0xFFFF7777 : display.countColor;
        return new Cell(stack, label, width, height, iconSize, scale, labelColor);
    }

    private void syncPosition(DisplayStore.Display display, float x, float y) {
        if (!display.hudPositionSet || Math.abs(display.hudX - x) > 0.5F || Math.abs(display.hudY - y) > 0.5F) {
            positionPending = true;
            pendingX = x;
            pendingY = y;
        }
        if (!positionPending || (isHudEditorOpen() && Mouse.isButtonDown(0))) {
            return;
        }
        try {
            store.updateHudPosition(displayId, pendingX, pendingY);
            positionPending = false;
        } catch (IOException | IllegalArgumentException exception) {
            ItemDisplayMod.LOGGER.error("Could not save an item HUD position.", exception);
        }
    }

    private boolean shouldHideForScreen(DisplayStore.GlobalSettings settings) {
        return settings.hideWhileMenuOpen && Minecraft.getMinecraft().currentScreen != null
                && !(Minecraft.getMinecraft().currentScreen instanceof cc.polyfrost.oneconfig.gui.OneConfigGui)
                && !isHudEditorOpen();
    }

    private static boolean isHudEditorOpen() {
        return Minecraft.getMinecraft().currentScreen != null && "cc.polyfrost.oneconfig.internal.gui.HudGui"
                .equals(Minecraft.getMinecraft().currentScreen.getClass().getName());
    }

    private static float[] initialPosition(DisplayStore store, String targetId) {
        int screenWidth = new ScaledResolution(Minecraft.getMinecraft()).getScaledWidth();
        DisplayStore.GlobalSettings settings = store.getSettings();
        int x = 16;
        int y = 16;
        int rowHeight = 24;
        for (DisplayStore.Display display : store.getDisplays()) {
            Cell cell = createCell(display, settings, true, 1.0F);
            int width = cell == null ? 48 : (int) Math.ceil(cell.width * cell.scale);
            int height = cell == null ? 24 : (int) Math.ceil(cell.height * cell.scale);
            if (x > 16 && x + width > screenWidth - 16) {
                x = 16;
                y += rowHeight + 12;
                rowHeight = 24;
            }
            if (display.id.equals(targetId)) {
                return new float[] { x, y };
            }
            x += width + 16;
            rowHeight = Math.max(rowHeight, height);
        }
        return new float[] { 16.0F, 16.0F };
    }

    private static String formatCount(int itemCount, int stackCount, int format) {
        if (format == 1) {
            return stackCount + " stacks";
        }
        if (format == 2) {
            return itemCount + " items, " + stackCount + " stacks";
        }
        return Integer.toString(itemCount);
    }

    private void drawItem(ItemStack stack, int x, int y) {
        Minecraft minecraft = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, 0.0F);
            GlStateManager.enableRescaleNormal();
            RenderHelper.enableGUIStandardItemLighting();
            minecraft.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
            minecraft.getRenderItem().renderItemOverlays(minecraft.fontRendererObj, stack, 0, 0);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
        }
    }

    private static final class Cell {
        private final ItemStack stack;
        private final String label;
        private final int width;
        private final int height;
        private final int iconSize;
        private final float scale;
        private final int labelColor;

        private Cell(ItemStack stack, String label, int width, int height, int iconSize, float scale, int labelColor) {
            this.stack = stack;
            this.label = label;
            this.width = width;
            this.height = height;
            this.iconSize = iconSize;
            this.scale = scale;
            this.labelColor = labelColor;
        }
    }
}
