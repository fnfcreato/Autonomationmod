package com.autonomation.client;

import com.autonomation.screen.MechanicalArmScreenHandler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.RenderPipelines;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class MechanicalArmScreen extends HandledScreen<MechanicalArmScreenHandler> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/generic_54.png");

    public MechanicalArmScreen(MechanicalArmScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundHeight = 166;
        this.playerInventoryTitleY = this.backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE,
            x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);

        // Draw fuel bar
        int fuelRemaining = handler.getFuelRemaining();
        int maxFuel = handler.getMaxFuel();
        if (maxFuel > 0) {
            int barHeight = (int) (14.0f * fuelRemaining / maxFuel);
            context.fill(x + 8, y + 36 + 14 - barHeight, x + 20, y + 36 + 14, 0xFFFF6600);
        }

        // Draw swing progress bar
        int swingProgress = handler.getSwingProgress();
        if (swingProgress > 0) {
            int barWidth = (int) (16.0f * swingProgress / 4);
            context.fill(x + 26, y + 22, x + 26 + barWidth, y + 26, 0xFF00CC00);
        }

        // Status indicators
        if (handler.isSleeping()) {
            context.drawText(textRenderer, "Zzz", x + 130, y + 20, 0xAAAA00, false);
        }

        // Mode indicators
        String mode = handler.isWhitelistMode() ? "W" : "B";
        context.drawText(textRenderer, mode, x + 130, y + 35, 0xFFFFFF, false);

        String junkMode = handler.isVoidJunk() ? "V" : "D";
        context.drawText(textRenderer, junkMode, x + 145, y + 35, 0xFFFFFF, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
