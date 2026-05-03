package com.extracraftx.minecraft.beaconflight.client;

import com.extracraftx.minecraft.beaconflight.config.Config;
import me.shedaniel.clothconfig2.gui.entries.StringListListEntry;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.world.item.Item;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.DropdownBoxEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.lwjgl.glfw.GLFW;

public final class BeaconFlightClothConfigScreen {
    private static final String NO_ITEM = "<none>";
    private static final String NO_ADVANCEMENT = "<none>";
    private static final String ADVANCEMENT_PLACEHOLDER = "minecraft:end/elytra";
    private static final Integer[] BEACON_LEVEL_OPTIONS = {1, 2, 3, 4};
    private static final List<String> ITEM_OPTIONS = createItemOptions();
    private static final String[] LOG_LEVELS = {"OFF", "FATAL", "ERROR", "WARN", "INFO", "DEBUG", "TRACE", "ALL"};

    private BeaconFlightClothConfigScreen() {
    }

    public static Screen create(Screen parent) {
        Config config = Config.INSTANCE;
        Config defaults = new Config();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("BeaconFlight"))
                .setSavingRunnable(Config::saveConfigs);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        ConfigCategory general = builder.getOrCreateCategory(Component.literal("General"));
        general.addEntry(entryBuilder.startSelector(Component.literal("Minimum Beacon Level"), BEACON_LEVEL_OPTIONS, clampBeaconLevel(config.minBeaconLevel))
                .setDefaultValue(defaults.minBeaconLevel)
                .setNameProvider(level -> Component.literal(Integer.toString(level)))
                .setTooltip(Component.literal("Lowest beacon pyramid level that can grant flight."))
                .setSaveConsumer(value -> config.minBeaconLevel = value)
                .build());
        general.addEntry(entryBuilder.startFloatField(Component.literal("XP Drain Rate"), config.xpDrainRate)
                .setDefaultValue(defaults.xpDrainRate)
                .setMin(0.0F)
                .setTooltip(Component.literal("XP drained every second of active flight. Use 0 to disable XP drain."))
                .setSaveConsumer(value -> config.xpDrainRate = value)
                .build());
        general.addEntry(entryBuilder.startIntField(Component.literal("Flight Linger Time"), config.flightLingerTime)
                .setDefaultValue(defaults.flightLingerTime)
                .setMin(0)
                .setTooltip(
                        Component.literal("Ticks of flight after leaving the beacon range."),
                        Component.literal("Use 0 to reuse the normal beacon effect duration.")
                )
                .setSaveConsumer(value -> config.flightLingerTime = value)
                .build());
        general.addEntry(entryBuilder.startIntField(Component.literal("Slow Falling Time"), config.slowFallingTime)
                .setDefaultValue(defaults.slowFallingTime)
                .setMin(0)
                .setTooltip(Component.literal("Seconds of slow falling applied after beacon flight expires."))
                .setSaveConsumer(value -> config.slowFallingTime = value)
                .build());
        general.addEntry(entryBuilder.startSelector(Component.literal("Log Level"), LOG_LEVELS, normalizeLogLevel(config.logLevel))
                .setDefaultValue(normalizeLogLevel(defaults.logLevel))
                .setNameProvider(Component::literal)
                .setTooltip(Component.literal("This only affects BeaconFlight logging."))
                .setSaveConsumer(value -> config.logLevel = normalizeLogLevel(value))
                .build());

        ConfigCategory items = builder.getOrCreateCategory(Component.literal("Equipment Requirements"));
        items.addEntry(buildItemField(entryBuilder, "Main Hand Item", config.mainHandItem, defaults.mainHandItem,
                value -> config.mainHandItem = value,
                "Require an item in the player's main hand. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Off Hand Item", config.offHandItem, defaults.offHandItem,
                value -> config.offHandItem = value,
                "Require an item in the player's off hand. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Any Hand Item", config.anyHandItem, defaults.anyHandItem,
                value -> config.anyHandItem = value,
                "Require an item in either hand. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Head Item", config.headItem, defaults.headItem,
                value -> config.headItem = value,
                "Require an item in the helmet slot. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Chest Item", config.chestItem, defaults.chestItem,
                value -> config.chestItem = value,
                "Require an item in the chest slot. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Legs Item", config.legsItem, defaults.legsItem,
                value -> config.legsItem = value,
                "Require an item in the leggings slot. Leave empty to disable."));
        items.addEntry(buildItemField(entryBuilder, "Feet Item", config.feetItem, defaults.feetItem,
                value -> config.feetItem = value,
                "Require an item in the boots slot. Leave empty to disable."));

        ConfigCategory advancements = builder.getOrCreateCategory(Component.literal("Advancement Requirements"));
        AdvancementChoices advancementChoices = createAdvancementChoices(config);
        DropdownBoxEntry<String> advancementSearchEntry = entryBuilder.startStringDropdownMenu(Component.literal("Search And Add Advancement"), NO_ADVANCEMENT,
                        value -> displayAdvancementOption(value, advancementChoices.labels()))
                .setSelections(advancementChoices.options())
                .setSuggestionMode(true)
                .setDefaultValue(NO_ADVANCEMENT)
                .setTooltip(
                        Component.literal("Search by advancement title or id."),
                        Component.literal("Type or choose an advancement, then press Enter to add it."),
                        Component.literal("Open this screen while inside a world or server to see the full current list.")
                )
                .build();
        advancements.addEntry(new AdvancementRequirementListEntry(
                Component.literal("Required Advancements"),
                new ArrayList<>(Arrays.asList(safeArray(config.advancementsRequired))),
                Arrays.asList(safeArray(defaults.advancementsRequired)),
                advancementChoices.aliases(),
                advancementSearchEntry,
                entryBuilder.getResetButtonKey()
        ));
        advancements.addEntry(advancementSearchEntry);

        return builder.build();
    }

    private static me.shedaniel.clothconfig2.api.AbstractConfigListEntry buildItemField(
            ConfigEntryBuilder entryBuilder,
            String name,
            String currentValue,
            String defaultValue,
            java.util.function.Consumer<String> saveConsumer,
            String tooltip
    ) {
        return entryBuilder.startStringDropdownMenu(Component.literal(name), nullableString(currentValue),
                        BeaconFlightClothConfigScreen::displaySelectableItem)
                .setSelections(ITEM_OPTIONS)
                .setSuggestionMode(true)
                .setDefaultValue(nullableString(defaultValue))
                .setTooltip(
                        Component.literal(tooltip),
                        Component.literal("Search or select an item id such as minecraft:elytra.")
                )
                .setErrorSupplier(BeaconFlightClothConfigScreen::validateItem)
                .setSaveConsumer(value -> saveConsumer.accept(normalizeNullable(value)))
                .build();
    }

    private static Optional<Component> validateItem(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.equals(NO_ITEM)) {
            return Optional.empty();
        }

        Identifier identifier = Identifier.tryParse(normalized);
        if (identifier == null) {
            return Optional.of(Component.literal("Invalid identifier format."));
        }

        Item item = Config.findItem(identifier);
        if (item == null) {
            return Optional.of(Component.literal("Unknown item id."));
        }

        return Optional.empty();
    }

    private static Optional<Component> validateIdentifier(String value, Map<String, String> aliases) {
        String normalized = normalizeAdvancementValue(value, aliases);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }

        return Identifier.tryParse(normalized) == null
                ? Optional.of(Component.literal("Invalid identifier format."))
                : Optional.empty();
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        return normalized.isEmpty() || normalized.equals(NO_ITEM) ? null : normalized;
    }

    private static String nullableString(String value) {
        return value == null || value.isBlank() ? NO_ITEM : value;
    }

    private static String normalizeLogLevel(String value) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? "INFO" : normalized;
    }

    private static int clampBeaconLevel(int value) {
        return Math.max(1, Math.min(4, value));
    }

    private static String normalizeAdvancementValue(String value, Map<String, String> aliases) {
        if (value == null) {
            return "";
        }

        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.equals(NO_ADVANCEMENT)) {
            return "";
        }

        String aliased = aliases.get(normalized);
        if (aliased != null) {
            return aliased;
        }

        int bracketStart = normalized.lastIndexOf('[');
        if (bracketStart >= 0 && normalized.endsWith("]")) {
            String bracketValue = normalized.substring(bracketStart + 1, normalized.length() - 1).trim();
            if (Identifier.tryParse(bracketValue) != null) {
                return bracketValue;
            }
        }

        return normalized;
    }

    private static String[] safeArray(String[] values) {
        return values == null ? new String[0] : values;
    }

    private static AdvancementChoices createAdvancementChoices(Config config) {
        Map<String, Component> labels = new LinkedHashMap<>();
        Map<String, String> aliases = new LinkedHashMap<>();
        labels.put(NO_ADVANCEMENT, Component.literal(NO_ADVANCEMENT));
        aliases.put(NO_ADVANCEMENT, NO_ADVANCEMENT);

        collectServerAdvancements(labels, aliases);

        ClientPacketListener networkHandler = Minecraft.getInstance().getConnection();
        if (networkHandler != null) {
            for (AdvancementNode advancement : networkHandler.getAdvancements().getTree().nodes()) {
                String id = advancement.holder().id().toString();
                String displayName = advancement.advancement().display()
                        .map(display -> display.getTitle().getString())
                        .orElse(id);
                addAdvancementChoice(labels, aliases, id, displayName);
            }
        }

        for (String advancement : safeArray(config.advancementsRequired)) {
            if (advancement != null && !advancement.isBlank()) {
                addAdvancementChoice(labels, aliases, advancement, advancement);
            }
        }

        List<String> options = new ArrayList<>(labels.keySet());
        options.remove(NO_ADVANCEMENT);
        options.sort(Comparator.comparing(value -> labels.get(value).getString(), String.CASE_INSENSITIVE_ORDER));
        options.add(0, NO_ADVANCEMENT);
        return new AdvancementChoices(options, labels, aliases);
    }

    private static void collectServerAdvancements(Map<String, Component> labels, Map<String, String> aliases) {
        Minecraft client = Minecraft.getInstance();
        if (client.getSingleplayerServer() == null) {
            return;
        }

        ServerAdvancementManager advancementLoader = client.getSingleplayerServer().getAdvancements();
        for (AdvancementHolder advancement : advancementLoader.getAllAdvancements()) {
            String id = advancement.id().toString();
            String displayName = advancement.value().display()
                    .map(display -> display.getTitle().getString())
                    .orElse(id);
            addAdvancementChoice(labels, aliases, id, displayName);
        }
    }

    private static void addAdvancementChoice(Map<String, Component> labels, Map<String, String> aliases, String id, String displayName) {
        String normalizedDisplayName = displayName == null || displayName.isBlank() ? id : displayName;
        Component label = normalizedDisplayName.equals(id)
                ? Component.literal(id)
                : Component.literal(normalizedDisplayName + " [" + id + "]");
        labels.putIfAbsent(id, label);
        aliases.putIfAbsent(id, id);
        aliases.putIfAbsent(label.getString(), id);
    }

    private static Component displayAdvancementOption(String value, Map<String, Component> labels) {
        if (value == null || value.isBlank()) {
            return Component.literal(NO_ADVANCEMENT);
        }

        return labels.getOrDefault(value, Component.literal(value));
    }

    private static List<String> createItemOptions() {
        List<String> values = new ArrayList<>();
        values.add(NO_ITEM);
        BuiltInRegistries.ITEM.keySet().stream()
                .map(Identifier::toString)
                .sorted(Comparator.naturalOrder())
                .forEach(values::add);
        return values;
    }

    private static Component displaySelectableItem(String value) {
        return Component.literal(value == null || value.isBlank() ? NO_ITEM : value);
    }

    private record AdvancementChoices(List<String> options, Map<String, Component> labels, Map<String, String> aliases) {
    }

    private static final class AdvancementRequirementListEntry extends StringListListEntry {
        private final Map<String, String> aliases;
        private final DropdownBoxEntry<String> searchEntry;
        private boolean enterWasDown;

        private AdvancementRequirementListEntry(
                Component fieldName,
                List<String> value,
                List<String> defaultValue,
                Map<String, String> aliases,
                DropdownBoxEntry<String> searchEntry,
                Component resetButtonKey
        ) {
            super(
                    fieldName,
                    value,
                    true,
                    () -> Optional.of(new Component[]{
                            Component.literal("Every advancement in this list must be completed before flight is granted."),
                            Component.literal("Example: minecraft:end/elytra")
                    }),
                    values -> Config.INSTANCE.advancementsRequired = values.stream()
                            .map(entry -> normalizeAdvancementValue(entry, aliases))
                            .filter(entry -> !entry.isEmpty())
                            .distinct()
                            .toArray(String[]::new),
                    () -> new ArrayList<>(defaultValue),
                    resetButtonKey
            );
            this.aliases = aliases;
            this.searchEntry = searchEntry;
            this.setAddTooltip(Component.literal("Add a new advancement requirement."));
            this.setRemoveTooltip(Component.literal("Remove this advancement requirement."));
            this.setCreateNewInstance(AdvancementListCell::new);
            this.setCellErrorSupplier(entry -> validateIdentifier(entry, aliases));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float delta) {
            appendPendingSelectionOnEnter();
            super.extractRenderState(context, index, y, x, entryWidth, entryHeight, mouseX, mouseY, hovered, delta);
        }

        private void appendPendingSelectionOnEnter() {
            boolean enterDown = isEnterDown();
            if (!enterDown) {
                enterWasDown = false;
                return;
            }

            if (enterWasDown) {
                return;
            }

            enterWasDown = true;
            if (!searchEntry.getSelectionElement().getTopRenderer().isFocused()) {
                return;
            }

            String normalized = normalizeAdvancementValue(searchEntry.getValue(), aliases);
            if (normalized.isEmpty()) {
                return;
            }

            if (getValue().contains(normalized)) {
                searchEntry.getSelectionElement().getTopRenderer().setValue(NO_ADVANCEMENT);
                return;
            }

            StringListCell cell = getFromValue(normalized);
            cells.add(cell);
            widgets.add(cell);
            narratables.add(cell);
            cell.onAdd();
            searchEntry.getSelectionElement().getTopRenderer().setValue(NO_ADVANCEMENT);
        }

        private boolean isEnterDown() {
            Minecraft client = Minecraft.getInstance();
            long windowHandle = client.getWindow().handle();
            return GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_KP_ENTER) == GLFW.GLFW_PRESS;
        }
    }

    private static final class AdvancementListCell extends StringListListEntry.StringListCell {
        private AdvancementListCell(StringListListEntry parent) {
            super("", parent);
            this.widget.setHint(Component.literal(ADVANCEMENT_PLACEHOLDER));
            this.widget.setSuggestion(ADVANCEMENT_PLACEHOLDER);
        }
    }
}
