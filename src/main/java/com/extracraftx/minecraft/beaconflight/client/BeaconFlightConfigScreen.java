package com.extracraftx.minecraft.beaconflight.client;

import com.extracraftx.minecraft.beaconflight.config.Config;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.MultilineTextWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

public final class BeaconFlightConfigScreen extends Screen {
    private static final Path CONFIG_PATH = Path.of("config", "beaconflight_config.json");

    private final Screen parent;
    private final Text notice;

    public BeaconFlightConfigScreen(Screen parent) {
        this(parent, Text.literal("BeaconFlight configuration"));
    }

    public BeaconFlightConfigScreen(Screen parent, Text notice) {
        super(Text.literal("BeaconFlight"));
        this.parent = parent;
        this.notice = notice;
    }

    @Override
    protected void init() {
        int contentX = 24;
        int contentWidth = Math.max(220, this.width - 48);

        MultilineTextWidget noticeWidget = new MultilineTextWidget(contentX, 28, this.notice, this.textRenderer)
                .setMaxWidth(contentWidth);
        this.addDrawableChild(noticeWidget);

        MultilineTextWidget summaryWidget = new MultilineTextWidget(contentX, 28 + noticeWidget.getHeight() + 14,
                Text.literal(buildSummary()), this.textRenderer)
                .setMaxWidth(contentWidth);
        this.addDrawableChild(summaryWidget);

        int centerX = this.width / 2;
        int buttonWidth = 150;
        int smallGap = 5;
        int rowY = this.height - 56;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Open File"), button ->
                        Util.getOperatingSystem().open(CONFIG_PATH))
                .dimensions(centerX - buttonWidth - smallGap, rowY, buttonWidth, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Open Folder"), button ->
                        Util.getOperatingSystem().open(CONFIG_PATH.getParent()))
                .dimensions(centerX + smallGap, rowY, buttonWidth, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reload Config"), button -> {
                    Config.loadConfig();
                    this.clearAndInit();
                })
                .dimensions(centerX - buttonWidth - smallGap, rowY + 24, buttonWidth, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Project Page"),
                        ConfirmLinkScreen.opening(this, "https://github.com/ExtraCrafTX/BeaconFlight"))
                .dimensions(centerX + smallGap, rowY + 24, buttonWidth, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> this.close())
                .dimensions(centerX - 50, this.height - 28, 100, 20)
                .build());
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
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
