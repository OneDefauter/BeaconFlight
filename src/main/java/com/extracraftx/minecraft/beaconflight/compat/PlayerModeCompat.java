package com.extracraftx.minecraft.beaconflight.compat;

import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;

public final class PlayerModeCompat {
    private static final Method GET_GAME_MODE_METHOD = findGameModeMethod();

    private PlayerModeCompat() {
    }

    public static boolean isCreative(ServerPlayer player) {
        try {
            return player.isCreative();
        } catch (NoSuchMethodError error) {
            Abilities abilities = player.getAbilities();
            if (abilities.instabuild) {
                return true;
            }
            GameType gameMode = getGameMode(player);
            return gameMode == GameType.CREATIVE;
        }
    }

    public static boolean isSpectator(ServerPlayer player) {
        try {
            return player.isSpectator();
        } catch (NoSuchMethodError error) {
            GameType gameMode = getGameMode(player);
            return gameMode == GameType.SPECTATOR;
        }
    }

    public static boolean isCreativeOrSpectator(ServerPlayer player) {
        return isCreative(player) || isSpectator(player);
    }

    private static GameType getGameMode(ServerPlayer player) {
        if (GET_GAME_MODE_METHOD == null) {
            return null;
        }

        try {
            return (GameType) GET_GAME_MODE_METHOD.invoke(player);
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

    private static Method findGameModeMethod() {
        for (Method method : ServerPlayer.class.getMethods()) {
            if (method.getParameterCount() == 0
                    && method.getReturnType() == GameType.class
                    && !method.isSynthetic()) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }
}
