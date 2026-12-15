package net.kyrptonaught.quickshulker.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.kyrptonaught.quickshulker.QuickShulkerMod;
import net.kyrptonaught.quickshulker.client.ClientUtil;
import net.kyrptonaught.quickshulker.client.QuickShulkerModClient;
import net.kyrptonaught.quickshulker.util.MouseDraggedHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
@Environment(EnvType.CLIENT)
public abstract class ScreenMixin {
    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow private boolean skipNextRelease;

    @Inject(method = "init", at = @At("TAIL"))
    private void fixMouse(CallbackInfo ci) {
        if (QuickShulkerMod.lastMouseX != 0 && QuickShulkerMod.lastMouseY != 0) {
            InputConstants.releaseMouse(Minecraft.getInstance().getWindow(), QuickShulkerMod.lastMouseX, QuickShulkerMod.lastMouseY);
            QuickShulkerMod.lastMouseY = 0;
            QuickShulkerMod.lastMouseX = 0;
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void QS$keyPressed(KeyEvent input, CallbackInfoReturnable<Boolean> cir) {
        if (QuickShulkerMod.getConfig().keybingInInv) {
            if (QuickShulkerModClient.getKeybinding().matches(input.input(), InputConstants.Type.KEYBOARD)) {
                if (handleTrigger(getHoveredSlot()))
                    cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void QS$mousePressed(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        boolean rightClick = QuickShulkerMod.getConfig().rightClickInv
                && click.button() == InputConstants.MOUSE_BUTTON_RIGHT && menu.getCarried().isEmpty();
        boolean boundButton = QuickShulkerMod.getConfig().keybingInInv
                && QuickShulkerModClient.getKeybinding().matches(click.button(), InputConstants.Type.MOUSE);
        if (!rightClick && !boundButton) return;

        SlotWidget hovered = getHoveredSlot();
        if (hovered != null && (boundButton || hovered.slot().getItem().getCount() == 1) && handleTrigger(hovered)) {
            this.skipNextRelease = true;
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void QS$drawDraggedSlots(GuiGraphicsExtractor context, CallbackInfo ci) {
        MouseDraggedHandler.drawDraggedSlots((AbstractContainerScreen<?>) (Object) this, context);
    }

    @Unique
    private boolean handleTrigger(SlotWidget hovered) {
        if (hovered == null) return false;
        Slot slot = hovered.slot();
        if (!(slot.container instanceof Inventory)
                || !ClientUtil.CheckAndSend(slot.getItem(), ClientUtil.getSlotId(menu, slot))) return false;

        Minecraft client = Minecraft.getInstance();
        var window = client.getWindow();
        // releaseMouse takes window coordinates, not scaled GUI coordinates.
        QuickShulkerMod.lastMouseX = client.mouseHandler.getScaledXPos(window) * window.getScreenWidth() / window.getGuiScaledWidth();
        QuickShulkerMod.lastMouseY = client.mouseHandler.getScaledYPos(window) * window.getScreenHeight() / window.getGuiScaledHeight();
        return true;
    }
}
