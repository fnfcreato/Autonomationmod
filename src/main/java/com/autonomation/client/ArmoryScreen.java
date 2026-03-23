package com.autonomation.client;

import com.autonomation.screen.ArmoryScreenHandler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.RenderPipelines;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ArmoryScreen extends HandledScreen<ArmoryScreenHandler> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/dispenser.png");

    public ArmoryScreen(ArmoryScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundHeight = 166;
        this.playerInventoryTitleY = this.backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
            x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);

        int connected = handler.getConnectedArms();
        context.drawText(textRenderer, "Arms: " + connected, x + 100, y + 40, 0xFFFFFF, false);

        if (handler.getSlot(0).hasStack()) {
            context.drawText(textRenderer, "Ready", x + 100, y + 55, 0x00FF00, false);
        } else {
            context.drawText(textRenderer, "Empty", x + 100, y + 55, 0xFF0000, false);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
