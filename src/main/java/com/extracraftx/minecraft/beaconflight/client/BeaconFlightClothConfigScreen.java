package com.extracraftx.minecraft.beaconflight.client;

import com.extracraftx.minecraft.beaconflight.config.Config;
import me.shedaniel.clothconfig2.gui.entries.StringListListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlacedAdvancement;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.ServerAdvancementLoader;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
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
                .setTitle(Text.literal("BeaconFlight"))
                .setSavingRunnable(Config::saveConfigs);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        general.addEntry(entryBuilder.startSelector(Text.literal("Minimum Beacon Level"), BEACON_LEVEL_OPTIONS, clampBeaconLevel(config.minBeaconLevel))
                .setDefaultValue(defaults.minBeaconLevel)
                .setNameProvider(level -> Text.literal(Integer.toString(level)))
                .setTooltip(Text.literal("Lowest beacon pyramid level that can grant flight."))
                .setSaveConsumer(value -> config.minBeaconLevel = value)
                .build());
        general.addEntry(entryBuilder.startFloatField(Text.literal("XP Drain Rate"), config.xpDrainRate)
                .setDefaultValue(defaults.xpDrainRate)
                .setMin(0.0F)
                .setTooltip(Text.literal("XP drained every second of active flight. Use 0 to disable XP drain."))
                .setSaveConsumer(value -> config.xpDrainRate = value)
                .build());
        general.addEntry(entryBuilder.startIntField(Text.literal("Flight Linger Time"), config.flightLingerTime)
                .setDefaultValue(defaults.flightLingerTime)
                .setMin(0)
                .setTooltip(
                        Text.literal("Ticks of flight after leaving the beacon range."),
                        Text.literal("Use 0 to reuse the normal beacon effect duration.")
                )
                .setSaveConsumer(value -> config.flightLingerTime = value)
                .build());
        general.addEntry(entryBuilder.startIntField(Text.literal("Slow Falling Time"), config.slowFallingTime)
                .setDefaultValue(defaults.slowFallingTime)
                .setMin(0)
                .setTooltip(Text.literal("Ticks of slow falling applied after beacon flight expires."))
                .setSaveConsumer(value -> config.slowFallingTime = value)
                .build());
        general.addEntry(entryBuilder.startSelector(Text.literal("Log Level"), LOG_LEVELS, normalizeLogLevel(config.logLevel))
                .setDefaultValue(normalizeLogLevel(defaults.logLevel))
                .setNameProvider(Text::literal)
                .setTooltip(Text.literal("This only affects BeaconFlight logging."))
                .setSaveConsumer(value -> config.logLevel = normalizeLogLevel(value))
                .build());

        ConfigCategory items = builder.getOrCreateCategory(Text.literal("Equipment Requirements"));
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

        ConfigCategory advancements = builder.getOrCreateCategory(Text.literal("Advancement Requirements"));
        AdvancementChoices advancementChoices = createAdvancementChoices(config);
        DropdownBoxEntry<String> advancementSearchEntry = entryBuilder.startStringDropdownMenu(Text.literal("Search And Add Advancement"), NO_ADVANCEMENT,
                        value -> displayAdvancementOption(value, advancementChoices.labels()))
                .setSelections(advancementChoices.options())
                .setSuggestionMode(true)
                .setDefaultValue(NO_ADVANCEMENT)
                .setTooltip(
                        Text.literal("Search by advancement title or id."),
                        Text.literal("Type or choose an advancement, then press Enter to add it."),
                        Text.literal("Open this screen while inside a world or server to see the full current list.")
                )
                .build();
        advancements.addEntry(new AdvancementRequirementListEntry(
                Text.literal("Required Advancements"),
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
        return entryBuilder.startStringDropdownMenu(Text.literal(name), nullableString(currentValue),
                        BeaconFlightClothConfigScreen::displaySelectableItem)
                .setSelections(ITEM_OPTIONS)
                .setSuggestionMode(true)
                .setDefaultValue(nullableString(defaultValue))
                .setTooltip(
                        Text.literal(tooltip),
                        Text.literal("Search or select an item id such as minecraft:elytra.")
                )
                .setErrorSupplier(BeaconFlightClothConfigScreen::validateItem)
                .setSaveConsumer(value -> saveConsumer.accept(normalizeNullable(value)))
                .build();
    }

    private static Optional<Text> validateItem(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.equals(NO_ITEM)) {
            return Optional.empty();
        }

        Identifier identifier = Identifier.tryParse(normalized);
        if (identifier == null) {
            return Optional.of(Text.literal("Invalid identifier format."));
        }

        Item item = Config.findItem(identifier);
        if (item == null) {
            return Optional.of(Text.literal("Unknown item id."));
        }

        return Optional.empty();
    }

    private static Optional<Text> validateIdentifier(String value, Map<String, String> aliases) {
        String normalized = normalizeAdvancementValue(value, aliases);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }

        return Identifier.tryParse(normalized) == null
                ? Optional.of(Text.literal("Invalid identifier format."))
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
        Map<String, Text> labels = new LinkedHashMap<>();
        Map<String, String> aliases = new LinkedHashMap<>();
        labels.put(NO_ADVANCEMENT, Text.literal(NO_ADVANCEMENT));
        aliases.put(NO_ADVANCEMENT, NO_ADVANCEMENT);

        collectServerAdvancements(labels, aliases);

        ClientPlayNetworkHandler networkHandler = MinecraftClient.getInstance().getNetworkHandler();
        if (networkHandler != null) {
            for (PlacedAdvancement advancement : networkHandler.getAdvancementHandler().getManager().getAdvancements()) {
                String id = advancement.getAdvancementEntry().id().toString();
                String displayName = advancement.getAdvancement().display()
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

    private static void collectServerAdvancements(Map<String, Text> labels, Map<String, String> aliases) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getServer() == null) {
            return;
        }

        ServerAdvancementLoader advancementLoader = client.getServer().getAdvancementLoader();
        for (AdvancementEntry advancement : advancementLoader.getAdvancements()) {
            String id = advancement.id().toString();
            String displayName = advancement.value().display()
                    .map(display -> display.getTitle().getString())
                    .orElse(id);
            addAdvancementChoice(labels, aliases, id, displayName);
        }
    }

    private static void addAdvancementChoice(Map<String, Text> labels, Map<String, String> aliases, String id, String displayName) {
        String normalizedDisplayName = displayName == null || displayName.isBlank() ? id : displayName;
        Text label = normalizedDisplayName.equals(id)
                ? Text.literal(id)
                : Text.literal(normalizedDisplayName + " [" + id + "]");
        labels.putIfAbsent(id, label);
        aliases.putIfAbsent(id, id);
        aliases.putIfAbsent(label.getString(), id);
    }

    private static Text displayAdvancementOption(String value, Map<String, Text> labels) {
        if (value == null || value.isBlank()) {
            return Text.literal(NO_ADVANCEMENT);
        }

        return labels.getOrDefault(value, Text.literal(value));
    }

    private static List<String> createItemOptions() {
        List<String> values = new ArrayList<>();
        values.add(NO_ITEM);
        Registries.ITEM.getIds().stream()
                .map(Identifier::toString)
                .sorted(Comparator.naturalOrder())
                .forEach(values::add);
        return values;
    }

    private static Text displaySelectableItem(String value) {
        return Text.literal(value == null || value.isBlank() ? NO_ITEM : value);
    }

    private record AdvancementChoices(List<String> options, Map<String, Text> labels, Map<String, String> aliases) {
    }

    private static final class AdvancementRequirementListEntry extends StringListListEntry {
        private final Map<String, String> aliases;
        private final DropdownBoxEntry<String> searchEntry;
        private boolean enterWasDown;

        private AdvancementRequirementListEntry(
                Text fieldName,
                List<String> value,
                List<String> defaultValue,
                Map<String, String> aliases,
                DropdownBoxEntry<String> searchEntry,
                Text resetButtonKey
        ) {
            super(
                    fieldName,
                    value,
                    true,
                    () -> Optional.of(new Text[]{
                            Text.literal("Every advancement in this list must be completed before flight is granted."),
                            Text.literal("Example: minecraft:end/elytra")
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
            this.setAddTooltip(Text.literal("Add a new advancement requirement."));
            this.setRemoveTooltip(Text.literal("Remove this advancement requirement."));
            this.setCreateNewInstance(AdvancementListCell::new);
            this.setCellErrorSupplier(entry -> validateIdentifier(entry, aliases));
        }

        @Override
        public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float delta) {
            appendPendingSelectionOnEnter();
            super.render(context, index, y, x, entryWidth, entryHeight, mouseX, mouseY, hovered, delta);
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
            MinecraftClient client = MinecraftClient.getInstance();
            long windowHandle = client.getWindow().getHandle();
            return GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_KP_ENTER) == GLFW.GLFW_PRESS;
        }
    }

    private static final class AdvancementListCell extends StringListListEntry.StringListCell {
        private AdvancementListCell(StringListListEntry parent) {
            super("", parent);
            this.widget.setPlaceholder(Text.literal(ADVANCEMENT_PLACEHOLDER));
            this.widget.setSuggestion(ADVANCEMENT_PLACEHOLDER);
        }
    }
}
