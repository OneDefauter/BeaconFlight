package com.extracraftx.minecraft.beaconflight.compat;

import java.lang.reflect.Method;

import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

public final class PlayerModeCompat {
    private static final Method GET_GAME_MODE_METHOD = findGameModeMethod();

    private PlayerModeCompat() {
    }

    public static boolean isCreative(ServerPlayerEntity player) {
        try {
            return player.isCreative();
        } catch (NoSuchMethodError error) {
            PlayerAbilities abilities = player.getAbilities();
            if (abilities.creativeMode) {
                return true;
            }
            GameMode gameMode = getGameMode(player);
            return gameMode == GameMode.CREATIVE;
        }
    }

    public static boolean isSpectator(ServerPlayerEntity player) {
        try {
            return player.isSpectator();
        } catch (NoSuchMethodError error) {
            GameMode gameMode = getGameMode(player);
            return gameMode == GameMode.SPECTATOR;
        }
    }

    public static boolean isCreativeOrSpectator(ServerPlayerEntity player) {
        return isCreative(player) || isSpectator(player);
    }

    private static GameMode getGameMode(ServerPlayerEntity player) {
        if (GET_GAME_MODE_METHOD == null) {
            return null;
        }

        try {
            return (GameMode) GET_GAME_MODE_METHOD.invoke(player);
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

    private static Method findGameModeMethod() {
        for (Method method : ServerPlayerEntity.class.getMethods()) {
            if (method.getParameterCount() == 0
                    && method.getReturnType() == GameMode.class
                    && !method.isSynthetic()) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }
}
