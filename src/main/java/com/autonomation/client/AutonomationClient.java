package com.autonomation.client;

import com.autonomation.Autonomation;
import com.autonomation.screen.MechanicalArmScreenHandler;
import com.autonomation.screen.ArmoryScreenHandler;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class AutonomationClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(Autonomation.MECHANICAL_ARM_SCREEN_HANDLER, MechanicalArmScreen::new);
        HandledScreens.register(Autonomation.ARMORY_SCREEN_HANDLER, ArmoryScreen::new);
    }
}
