package com.extracraftx.minecraft.beaconflight.events;

import com.extracraftx.minecraft.beaconflight.BeaconFlight;
import com.extracraftx.minecraft.beaconflight.compat.AdvancementCompat;
import com.extracraftx.minecraft.beaconflight.compat.PlayerModeCompat;
import com.extracraftx.minecraft.beaconflight.config.Config;
import com.extracraftx.minecraft.beaconflight.interfaces.FlyEffectable;

import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.ServerAdvancementLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;
import org.apache.logging.log4j.Level;

public class EventHandler {
    public static final int DEFAULT_TICKS_PER_SECOND = 20;

    public static void onBeaconUpdate(PlayerEntity player, int duration, int level){
        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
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

    public static void onSetGameMode(GameMode gameMode, FlyEffectable player){
        if(gameMode == GameMode.CREATIVE)
            player.setFlightTicks(0);
    }

    public static boolean canGainFlightFromBeacon(ServerPlayerEntity player, int level) {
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

    public static boolean meetsPersistentRequirements(ServerPlayerEntity player) {
        return meetsEquipmentRequirements(player) && meetsAdvancementRequirements(player);
    }

    public static int getFlightDurationTicks(int beaconDuration) {
        int lingerTime = Config.INSTANCE.flightLingerTime;
        return lingerTime > 0 ? lingerTime : beaconDuration;
    }

    public static int getBeaconDurationTicks(int beaconLevel) {
        return (9 + beaconLevel * 2) * DEFAULT_TICKS_PER_SECOND;
    }

    private static boolean meetsEquipmentRequirements(ServerPlayerEntity player) {
        Config config = Config.INSTANCE;
        if(!checkItem(config.mainHand, player.getMainHandStack())) {
            logDenied(player, "main hand requires " + describeItem(config.mainHand));
            return false;
        }
        if(!checkItem(config.offHand, player.getOffHandStack())) {
            logDenied(player, "off hand requires " + describeItem(config.offHand));
            return false;
        }
        if(config.anyHand != null && !checkItem(config.anyHand, player.getMainHandStack()) && !checkItem(config.anyHand, player.getOffHandStack())) {
            logDenied(player, "either hand requires " + describeItem(config.anyHand));
            return false;
        }
        if(!checkItem(config.head, player.getEquippedStack(EquipmentSlot.HEAD))) {
            logDenied(player, "head slot requires " + describeItem(config.head));
            return false;
        }
        if(!checkItem(config.chest, player.getEquippedStack(EquipmentSlot.CHEST))) {
            logDenied(player, "chest slot requires " + describeItem(config.chest));
            return false;
        }
        if(!checkItem(config.legs, player.getEquippedStack(EquipmentSlot.LEGS))) {
            logDenied(player, "legs slot requires " + describeItem(config.legs));
            return false;
        }
        if (!checkItem(config.feet, player.getEquippedStack(EquipmentSlot.FEET))) {
            logDenied(player, "feet slot requires " + describeItem(config.feet));
            return false;
        }
        return true;
    }

    private static boolean meetsAdvancementRequirements(ServerPlayerEntity player) {
        Config config = Config.INSTANCE;
        if (config.advancements == null || config.advancements.length == 0) {
            return true;
        }

        ServerAdvancementLoader advLoader = AdvancementCompat.getAdvancementLoader(player);
        PlayerAdvancementTracker playerAdv = AdvancementCompat.getAdvancementTracker(player);
        if (advLoader == null || playerAdv == null) {
            logDenied(player, "could not resolve advancement loader or tracker");
            return false;
        }
        for(Identifier advancement : config.advancements){
            AdvancementEntry advancementEntry = AdvancementCompat.getAdvancement(advLoader, advancement);
            if(advancementEntry == null || !playerAdv.getProgress(advancementEntry).isDone()) {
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

    private static void logDenied(ServerPlayerEntity player, String reason) {
        BeaconFlight.log(getDiagnosticLogLevel(), "Denied beacon flight for " + describePlayer(player) + ": " + reason + ".");
    }

    private static String describeItem(Item item) {
        if (item == null) {
            return "<none>";
        }

        Identifier itemId = Registries.ITEM.getId(item);
        return itemId == null ? "<unknown>" : itemId.toString();
    }

    private static String describePlayer(ServerPlayerEntity player) {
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
