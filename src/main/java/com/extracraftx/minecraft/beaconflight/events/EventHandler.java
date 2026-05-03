package com.extracraftx.minecraft.beaconflight.events;

import com.extracraftx.minecraft.beaconflight.BeaconFlight;
import com.extracraftx.minecraft.beaconflight.compat.AdvancementCompat;
import com.extracraftx.minecraft.beaconflight.compat.PlayerModeCompat;
import com.extracraftx.minecraft.beaconflight.config.Config;
import com.extracraftx.minecraft.beaconflight.interfaces.FlyEffectable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.apache.logging.log4j.Level;

public class EventHandler {
    public static final int DEFAULT_TICKS_PER_SECOND = 20;

    public static void onBeaconUpdate(Player player, int duration, int level){
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        if (!canGainFlightFromBeacon(serverPlayer, level)) {
            return;
        }

        FlyEffectable flyPlayer = (FlyEffectable) player;
        flyPlayer.allowFlight(getFlightDurationTicks(duration), false);
        BeaconFlight.log(getDiagnosticLogLevel(), "Granted beacon flight to " + describePlayer(serverPlayer)
                + " with beacon level " + level + " for " + getFlightDurationTicks(duration) + " ticks.");
    }
    
    public static void onPlayerTick(FlyEffectable player){
        player.tickFlight();
    }

    public static void onSetGameMode(GameType gameMode, FlyEffectable player){
        if(gameMode == GameType.CREATIVE)
            player.setFlightTicks(0);
    }

    public static boolean canGainFlightFromBeacon(ServerPlayer player, int level) {
        Config config = Config.INSTANCE;
        if(level < config.minBeaconLevel) {
            logDenied(player, "beacon level " + level + " is below required level " + config.minBeaconLevel);
            return false;
        }
        if(PlayerModeCompat.isCreativeOrSpectator(player)) {
            logDenied(player, "player is in creative or spectator mode");
            return false;
        }
        return meetsPersistentRequirements(player);
    }

    public static boolean meetsPersistentRequirements(ServerPlayer player) {
        return meetsEquipmentRequirements(player) && meetsAdvancementRequirements(player);
    }

    public static int getFlightDurationTicks(int beaconDuration) {
        int lingerTime = Config.INSTANCE.flightLingerTime;
        return lingerTime > 0 ? lingerTime : beaconDuration;
    }

    public static int getBeaconDurationTicks(int beaconLevel) {
        return (9 + beaconLevel * 2) * DEFAULT_TICKS_PER_SECOND;
    }

    private static boolean meetsEquipmentRequirements(ServerPlayer player) {
        Config config = Config.INSTANCE;
        if(!checkItem(config.mainHand, player.getMainHandItem())) {
            logDenied(player, "main hand requires " + describeItem(config.mainHand));
            return false;
        }
        if(!checkItem(config.offHand, player.getOffhandItem())) {
            logDenied(player, "off hand requires " + describeItem(config.offHand));
            return false;
        }
        if(config.anyHand != null && !checkItem(config.anyHand, player.getMainHandItem()) && !checkItem(config.anyHand, player.getOffhandItem())) {
            logDenied(player, "either hand requires " + describeItem(config.anyHand));
            return false;
        }
        if(!checkItem(config.head, player.getItemBySlot(EquipmentSlot.HEAD))) {
            logDenied(player, "head slot requires " + describeItem(config.head));
            return false;
        }
        if(!checkItem(config.chest, player.getItemBySlot(EquipmentSlot.CHEST))) {
            logDenied(player, "chest slot requires " + describeItem(config.chest));
            return false;
        }
        if(!checkItem(config.legs, player.getItemBySlot(EquipmentSlot.LEGS))) {
            logDenied(player, "legs slot requires " + describeItem(config.legs));
            return false;
        }
        if (!checkItem(config.feet, player.getItemBySlot(EquipmentSlot.FEET))) {
            logDenied(player, "feet slot requires " + describeItem(config.feet));
            return false;
        }
        return true;
    }

    private static boolean meetsAdvancementRequirements(ServerPlayer player) {
        Config config = Config.INSTANCE;
        if (config.advancements == null || config.advancements.length == 0) {
            return true;
        }

        ServerAdvancementManager advLoader = AdvancementCompat.getAdvancementLoader(player);
        PlayerAdvancements playerAdv = AdvancementCompat.getAdvancementTracker(player);
        if (advLoader == null || playerAdv == null) {
            logDenied(player, "could not resolve advancement loader or tracker");
            return false;
        }
        for(Identifier advancement : config.advancements){
            AdvancementHolder advancementEntry = AdvancementCompat.getAdvancement(advLoader, advancement);
            if(advancementEntry == null || !playerAdv.getOrStartProgress(advancementEntry).isDone()) {
                logDenied(player, "missing advancement " + advancement);
                return false;
            }
        }
        return true;
    }

    public static boolean checkItem(Item required, Item current){
        return required == null || required == current;
    }

    public static boolean checkItem(Item required, ItemStack current){
        return checkItem(required, current.getItem());
    }

    private static void logDenied(ServerPlayer player, String reason) {
        BeaconFlight.log(getDiagnosticLogLevel(), "Denied beacon flight for " + describePlayer(player) + ": " + reason + ".");
    }

    private static String describeItem(Item item) {
        if (item == null) {
            return "<none>";
        }

        Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
        return itemId == null ? "<unknown>" : itemId.toString();
    }

    private static String describePlayer(ServerPlayer player) {
        try {
            return player.getName().getString();
        } catch (NoSuchMethodError error) {
            return "entity#" + player.getId();
        }
    }

    private static Level getDiagnosticLogLevel() {
        Level configuredLevel = Config.INSTANCE.log;
        if (configuredLevel == Level.ALL || configuredLevel == Level.TRACE || configuredLevel == Level.DEBUG) {
            return Level.INFO;
        }
        return Level.DEBUG;
    }
}
