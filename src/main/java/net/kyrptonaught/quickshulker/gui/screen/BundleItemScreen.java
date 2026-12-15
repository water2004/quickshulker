package net.kyrptonaught.quickshulker.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;

import static net.kyrptonaught.quickshulker.gui.screen.BundleItemMenu.COLUMNS;
import static net.kyrptonaught.quickshulker.gui.screen.BundleItemMenu.VISIBLE_ROWS;

@Environment(EnvType.CLIENT)
public class BundleItemScreen extends AbstractContainerScreen<BundleItemMenu> {
    private static final Identifier SCROLLER_TEXTURE = Identifier.withDefaultNamespace("container/creative_inventory/scroller");
    private static final Identifier CONTAINER_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier SCROLLBAR_BACKGROUND_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");
    private static final int SCROLLBAR_WIDTH = 12;
    private static final int SCROLLBAR_HEIGHT = 15;
    private float scrollPosition;
    private boolean scrolling;

    public BundleItemScreen(BundleItemMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 202);
        this.scrollPosition = 0.0f;
        this.scrolling = false;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void updateSlotWidgets() {
        // Scrolling changes only the visible widgets, never the server's 64 slot indices.
        int firstRow = menu.getRow(scrollPosition);
        var widgets = new ArrayList<SlotWidget>();
        var tooltip = SlotWidget.defaultTooltip(minecraft);
        for (Slot slot : menu.slots) {
            int top = topPos;
            if (slot.getSection() == Slot.Section.CONTAINER) {
                int row = slot.getContainerSlot() / COLUMNS;
                if (row < firstRow || row >= firstRow + VISIBLE_ROWS) continue;
                top -= firstRow * 18;
            }
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, top, tooltip));
        }
        setSlotWidgets(widgets);
    }

    private void scrollTo(float position) {
        int previousRow = menu.getRow(scrollPosition);
        scrollPosition = position;
        if (menu.getRow(position) != previousRow) updateSlotWidgets();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        context.blit(GuiPipeline.TEXTURED, CONTAINER_TEXTURE, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, VISIBLE_ROWS * 18 + 17, 256, 256);
        context.blit(GuiPipeline.TEXTURED, CONTAINER_TEXTURE, this.leftPos, this.topPos + VISIBLE_ROWS * 18 + 17, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
        this.drawScrollbarBackground(context);
        int i = this.leftPos + 156;
        int j = this.topPos + 18;
        int k = j + 88;
        context.blitSprite(GuiPipeline.TEXTURED, SCROLLER_TEXTURE, i, j + (int) ((k - j - SCROLLBAR_HEIGHT) * this.scrollPosition), SCROLLBAR_WIDTH, SCROLLBAR_HEIGHT);
    }

    public void drawScrollbarBackground(GuiGraphicsExtractor context){
        int i = this.leftPos + 8 + COLUMNS * 18 - 1;
        int j = this.topPos + 18 - 1;
        context.blit(GuiPipeline.TEXTURED, SCROLLBAR_BACKGROUND_TEXTURE, i, j, 170, 17, 18, 72, 256, 256);
        context.blit(GuiPipeline.TEXTURED, SCROLLBAR_BACKGROUND_TEXTURE, i, j + 72, 170, 111, 18, 18, 256, 256);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if(click.button() == InputConstants.MOUSE_BUTTON_LEFT){
            if(this.isClickInScrollbar(click.x(), click.y())){
                return this.scrolling = true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    protected boolean isClickInScrollbar(double mouseX, double mouseY) {
        int k = this.leftPos + 156;
        int l = this.topPos + 18;
        int m = k + 12;
        int n = l + 88;
        return mouseX >= k && mouseY >= l && mouseX < m && mouseY < n;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if(click.button() == InputConstants.MOUSE_BUTTON_LEFT){
            this.scrolling = false;
        }

        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollTo(menu.getScrollPosition(scrollPosition, verticalAmount));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if(this.scrolling){
            int i = this.topPos + 18;
            int j = i + 88;
            scrollTo(Math.clamp(((float) click.y() - i - 7.5F) / (j - i - 15.0F), 0.0F, 1.0F));
            return true;
        }else {
            return super.mouseDragged(click, offsetX, offsetY);
        }
    }
}
