package com.extracraftx.minecraft.beaconflight.compat;

import java.lang.reflect.Method;

import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class AdvancementCompat {
    private static final Method GET_SERVER_METHOD = findMethod(ServerPlayerEntity.class, MinecraftServer.class);
    private static final Method GET_ADVANCEMENT_TRACKER_METHOD = findMethod(ServerPlayerEntity.class, PlayerAdvancementTracker.class);
    private static final Method GET_ADVANCEMENT_LOADER_METHOD = findMethod(MinecraftServer.class, ServerAdvancementLoader.class);
    private static final Method GET_ADVANCEMENT_METHOD = findMethod(ServerAdvancementLoader.class, AdvancementEntry.class, Identifier.class);

    private AdvancementCompat() {
    }

    public static ServerAdvancementLoader getAdvancementLoader(ServerPlayerEntity player) {
        MinecraftServer server = getServer(player);
        return server == null ? null : invoke(server, GET_ADVANCEMENT_LOADER_METHOD, ServerAdvancementLoader.class);
    }

    public static PlayerAdvancementTracker getAdvancementTracker(ServerPlayerEntity player) {
        try {
            return player.getAdvancementTracker();
        } catch (NoSuchMethodError error) {
            return invoke(player, GET_ADVANCEMENT_TRACKER_METHOD, PlayerAdvancementTracker.class);
        }
    }

    public static AdvancementEntry getAdvancement(ServerAdvancementLoader loader, Identifier id) {
        if (loader == null) {
            return null;
        }

        try {
            return loader.get(id);
        } catch (NoSuchMethodError error) {
            return invoke(loader, GET_ADVANCEMENT_METHOD, AdvancementEntry.class, id);
        }
    }

    private static MinecraftServer getServer(ServerPlayerEntity player) {
        try {
            return player.getServer();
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
