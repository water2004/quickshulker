package net.kyrptonaught.quickshulker.util;

import com.google.common.collect.Sets;
import com.mojang.blaze3d.platform.InputConstants;
import net.kyrptonaught.quickshulker.QuickShulkerMod;
import net.kyrptonaught.quickshulker.api.Util;
import net.kyrptonaught.quickshulker.mixin.HandledScreenInvoker;
import net.kyrptonaught.shulkerutils.ShulkerUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.Set;

public class MouseDraggedHandler {
    private static DragMode dragMode;
    private static final Set<Slot> DRAGGED_SLOTS = Sets.<Slot>newHashSet();

    public static boolean canInsertIntoContainer(Player player, ItemStack hostStack, ItemStack insertStack){
        Container inv = Util.getQuickItemInventory(player, hostStack);
        if(inv == null) return false;
        for(int i = inv.getContainerSize() - 1; i >= 0; i--){
            ItemStack pickStack = inv.getItem(i);
            if(pickStack.isEmpty() || (ItemStack.isSameItemSameComponents(pickStack, insertStack) && pickStack.getCount() < pickStack.getMaxStackSize())) return true;
        }
        return false;
    }

    public static boolean isContainerEmpty(Player player, ItemStack hostStack){
        Container inv = Util.getQuickItemInventory(player, hostStack);
        if(inv != null){
            return inv.isEmpty();
        }
        return true;
    }

    public static boolean beforeMouseClick(AbstractContainerScreen<?> screen, MouseButtonEvent click){
        if(!QuickShulkerMod.getConfig().supportsMouseDragged) return false;
        SlotWidget hovered = ((HandledScreenInvoker) screen).QS$getHoveredSlot();
        Slot slot = hovered == null ? null : hovered.slot();
        if(slot != null && click.button() == InputConstants.MOUSE_BUTTON_RIGHT){
            Minecraft client = Minecraft.getInstance();
            ItemStack itemStack  = screen.getMenu().getCarried();
            Container inv = Util.getQuickItemInventory(client.player, itemStack);
            if(inv == null) return false;
            if(slot.hasItem()){
                dragMode = DragMode.BUNDLE;
            }else{
                dragMode = DragMode.UNBUNDLE;
            }
            DRAGGED_SLOTS.clear();
            return true;
        }
        return false;
    }

    public static boolean beforeMouseDragged(AbstractContainerScreen<?> screen, MouseButtonEvent click){
        if(!QuickShulkerMod.getConfig().supportsMouseDragged) return false;
        boolean result = false;
        if(dragMode != null){
            Minecraft client = Minecraft.getInstance();
            AbstractContainerMenu handler = screen.getMenu();
            ItemStack itemStack = handler.getCarried();
            if(click.button() != InputConstants.MOUSE_BUTTON_RIGHT){
                dragMode = null;
                DRAGGED_SLOTS.clear();
                return false;
            }
            SlotWidget hovered = ((HandledScreenInvoker) screen).QS$getHoveredSlot();
            Slot slot = hovered == null ? null : hovered.slot();
            if(slot != null && (handler.canDragTo(slot) || slot.mayPickup(client.player))){
                if(dragMode == DragMode.BUNDLE){
                    if(slot.hasItem() && canInsertIntoContainer(client.player, itemStack, slot.getItem()) && !ShulkerUtils.isShulkerItem(slot.getItem()) && !DRAGGED_SLOTS.contains(slot)){
                        DRAGGED_SLOTS.add(slot);
                        ((HandledScreenInvoker) screen).QS$onMouseClick(hovered, slot.index,
                                AbstractContainerMenu.CONTAINER_CLICK_SECONDARY, ContainerInput.PICKUP);
                        result = true;
                    }
                }else{
                    if(!slot.hasItem() && !isContainerEmpty(client.player, itemStack) && !DRAGGED_SLOTS.contains(slot)){
                        DRAGGED_SLOTS.add(slot);
                        ((HandledScreenInvoker) screen).QS$onMouseClick(hovered, slot.index,
                                AbstractContainerMenu.CONTAINER_CLICK_SECONDARY, ContainerInput.PICKUP);
                        result = true;
                    }
                }
            }
        }
        return result;
    }

    public static boolean beforeMouseReleased(AbstractContainerScreen<?> screen, MouseButtonEvent click){
        if(!QuickShulkerMod.getConfig().supportsMouseDragged) return false;
        if(dragMode != null){
            dragMode = null;
            if(click.button() == InputConstants.MOUSE_BUTTON_RIGHT && !DRAGGED_SLOTS.isEmpty()){
                DRAGGED_SLOTS.clear();
                return true;
            }
        }
        return false;
    }

    public static void drawDraggedSlots(AbstractContainerScreen<?> screen, GuiGraphicsExtractor context) {
        if (DRAGGED_SLOTS.isEmpty()) return;
        // Scrolled slots keep their menu coordinates. Highlight only their visible widgets.
        for (var child : screen.children()) {
            if (!(child instanceof SlotGroup group)) continue;
            for (SlotWidget widget : group.children()) {
                if (!DRAGGED_SLOTS.contains(widget.slot())) continue;
                int x = widget.getX() + 1;
                int y = widget.getY() + 1;
                context.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
            }
        }
    }

    private enum DragMode{
        BUNDLE,
        UNBUNDLE
    }
}
