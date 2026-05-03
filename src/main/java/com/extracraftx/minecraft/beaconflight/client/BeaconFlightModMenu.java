package com.extracraftx.minecraft.beaconflight.client;

import com.extracraftx.minecraft.beaconflight.BeaconFlight;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class BeaconFlightModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return this::createConfigScreen;
    }

    private Screen createConfigScreen(Screen parent) {
        if (FabricLoader.getInstance().isModLoaded("cloth-config")) {
            try {
                return BeaconFlightClothConfigScreen.create(parent);
            } catch (Throwable exception) {
                BeaconFlight.LOGGER.error("[BeaconFlight] Failed to create Cloth Config screen", exception);
                return new BeaconFlightConfigScreen(parent, Component.literal(
                        "Cloth Config is installed, but BeaconFlight could not build the editor: "
                                + exception.getClass().getSimpleName()
                                + (exception.getMessage() == null ? "" : " - " + exception.getMessage())));
            }
        }

        return new BeaconFlightConfigScreen(parent, Component.literal(
                "Install Cloth Config to edit BeaconFlight in Mod Menu. This fallback screen shows the current values and JSON shortcuts."));
    }
}
