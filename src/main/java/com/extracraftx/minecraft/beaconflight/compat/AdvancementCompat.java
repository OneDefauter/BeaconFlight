package com.extracraftx.minecraft.beaconflight.compat;

import java.lang.reflect.Method;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;

public final class AdvancementCompat {
    private static final Method GET_SERVER_METHOD = findMethod(ServerPlayer.class, MinecraftServer.class);
    private static final Method GET_ADVANCEMENT_TRACKER_METHOD = findMethod(ServerPlayer.class, PlayerAdvancements.class);
    private static final Method GET_ADVANCEMENT_LOADER_METHOD = findMethod(MinecraftServer.class, ServerAdvancementManager.class);
    private static final Method GET_ADVANCEMENT_METHOD = findMethod(ServerAdvancementManager.class, AdvancementHolder.class, Identifier.class);

    private AdvancementCompat() {
    }

    public static ServerAdvancementManager getAdvancementLoader(ServerPlayer player) {
        MinecraftServer server = getServer(player);
        return server == null ? null : invoke(server, GET_ADVANCEMENT_LOADER_METHOD, ServerAdvancementManager.class);
    }

    public static PlayerAdvancements getAdvancementTracker(ServerPlayer player) {
        try {
            return player.getAdvancements();
        } catch (NoSuchMethodError error) {
            return invoke(player, GET_ADVANCEMENT_TRACKER_METHOD, PlayerAdvancements.class);
        }
    }

    public static AdvancementHolder getAdvancement(ServerAdvancementManager loader, Identifier id) {
        if (loader == null) {
            return null;
        }

        try {
            return loader.get(id);
        } catch (NoSuchMethodError error) {
            return invoke(loader, GET_ADVANCEMENT_METHOD, AdvancementHolder.class, id);
        }
    }

    private static MinecraftServer getServer(ServerPlayer player) {
        try {
            return player.level().getServer();
        } catch (NoSuchMethodError error) {
            return invoke(player, GET_SERVER_METHOD, MinecraftServer.class);
        }
    }

    private static Method findMethod(Class<?> owner, Class<?> returnType, Class<?>... parameterTypes) {
        for (Method method : owner.getMethods()) {
            if (method.getReturnType() == returnType
                    && java.util.Arrays.equals(method.getParameterTypes(), parameterTypes)
                    && !method.isSynthetic()) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }

    private static <T> T invoke(Object target, Method method, Class<T> returnType, Object... arguments) {
        if (target == null || method == null) {
            return null;
        }

        try {
            return returnType.cast(method.invoke(target, arguments));
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }
}
