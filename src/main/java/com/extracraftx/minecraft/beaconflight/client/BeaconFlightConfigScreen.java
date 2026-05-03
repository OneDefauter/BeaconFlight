package com.extracraftx.minecraft.beaconflight.client;

import com.extracraftx.minecraft.beaconflight.config.Config;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public final class BeaconFlightConfigScreen extends Screen {
    private static final Path CONFIG_PATH = Path.of("config", "beaconflight_config.json");

    private final Screen parent;
    private final Component notice;

    public BeaconFlightConfigScreen(Screen parent) {
        this(parent, Component.literal("BeaconFlight configuration"));
    }

    public BeaconFlightConfigScreen(Screen parent, Component notice) {
        super(Component.literal("BeaconFlight"));
        this.parent = parent;
        this.notice = notice;
    }

    @Override
    protected void init() {
        int contentX = 24;
        int contentWidth = Math.max(220, this.width - 48);

        MultiLineTextWidget noticeWidget = new MultiLineTextWidget(contentX, 28, this.notice, this.font)
                .setMaxWidth(contentWidth);
        this.addRenderableWidget(noticeWidget);

        MultiLineTextWidget summaryWidget = new MultiLineTextWidget(contentX, 28 + noticeWidget.getHeight() + 14,
                Component.literal(buildSummary()), this.font)
                .setMaxWidth(contentWidth);
        this.addRenderableWidget(summaryWidget);

        int centerX = this.width / 2;
        int buttonWidth = 150;
        int smallGap = 5;
        int rowY = this.height - 56;

        this.addRenderableWidget(Button.builder(Component.literal("Open File"), button ->
                        Util.getPlatform().openPath(CONFIG_PATH))
                .bounds(centerX - buttonWidth - smallGap, rowY, buttonWidth, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Open Folder"), button ->
                        Util.getPlatform().openPath(CONFIG_PATH.getParent()))
                .bounds(centerX + smallGap, rowY, buttonWidth, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Reload Config"), button -> {
                    Config.loadConfig();
                    this.rebuildWidgets();
                })
                .bounds(centerX - buttonWidth - smallGap, rowY + 24, buttonWidth, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Project Page"),
                        ConfirmLinkScreen.confirmLink(this, "https://github.com/ExtraCrafTX/BeaconFlight"))
                .bounds(centerX + smallGap, rowY + 24, buttonWidth, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
                .bounds(centerX - 50, this.height - 28, 100, 20)
                .build());
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private String buildSummary() {
        Config config = Config.INSTANCE;
        return String.join("\n",
                "Config path: " + CONFIG_PATH,
                "",
                "General",
                "  minBeaconLevel: " + config.minBeaconLevel,
                "  xpDrainRate: " + config.xpDrainRate,
                "  flightLingerTime: " + config.flightLingerTime,
                "  slowFallingTime: " + config.slowFallingTime,
                "  logLevel: " + config.logLevel,
                "",
                "Items",
                "  mainHandItem: " + nullable(config.mainHandItem),
                "  offHandItem: " + nullable(config.offHandItem),
                "  anyHandItem: " + nullable(config.anyHandItem),
                "  headItem: " + nullable(config.headItem),
                "  chestItem: " + nullable(config.chestItem),
                "  legsItem: " + nullable(config.legsItem),
                "  feetItem: " + nullable(config.feetItem),
                "",
                "Advancements",
                "  " + formatAdvancements(config.advancementsRequired),
                "",
                "This fallback screen does not edit values directly.");
    }

    private String formatAdvancements(String[] advancements) {
        if (advancements == null || advancements.length == 0) {
            return "<none>";
        }

        return Arrays.stream(advancements)
                .map(this::nullable)
                .collect(Collectors.joining(", "));
    }

    private String nullable(String value) {
        return value == null || value.isBlank() ? "<none>" : value;
    }
}
