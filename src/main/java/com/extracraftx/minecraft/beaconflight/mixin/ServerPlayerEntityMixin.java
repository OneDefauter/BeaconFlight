package com.extracraftx.minecraft.beaconflight.mixin;

import com.extracraftx.minecraft.beaconflight.compat.PlayerModeCompat;
import com.extracraftx.minecraft.beaconflight.events.EventHandler;
import com.extracraftx.minecraft.beaconflight.interfaces.FlyEffectable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin implements FlyEffectable {
    private static final int XP_DRAIN_INTERVAL_TICKS = EventHandler.DEFAULT_TICKS_PER_SECOND;

    private int flyTicksLeft = 0;
    private int xpDrainTicks = 0;
    private float xpCounter;

    @Override
    public void allowFlight(int ticks, boolean setFlying) {
        flyTicksLeft = Math.max(flyTicksLeft, ticks);
        if (hasFlightFuel()) {
            enableFlight(setFlying);
        }
    }

    @Override
    public void disallowFlight() {
        ServerPlayer player = self();
        Abilities abilities = player.getAbilities();
        boolean shouldGiveSlowFalling = abilities.flying || !player.onGround();

        flyTicksLeft = 0;
        xpDrainTicks = 0;
        xpCounter = 0;

        if (PlayerModeCompat.isCreativeOrSpectator(player)) {
            return;
        }

        abilities.mayfly = false;
        abilities.flying = false;
        player.onUpdateAbilities();
        if (shouldGiveSlowFalling && com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.slowFallingTime > 0) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.SLOW_FALLING,
                    com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.slowFallingTime * EventHandler.DEFAULT_TICKS_PER_SECOND
            ));
        }
    }

    @Override
    public void tickFlight() {
        ServerPlayer player = self();
        if (flyTicksLeft <= 0) {
            if (!PlayerModeCompat.isCreativeOrSpectator(player) && player.getAbilities().mayfly) {
                disallowFlight();
            }
            return;
        }

        if (PlayerModeCompat.isCreativeOrSpectator(player)) {
            flyTicksLeft = 0;
            xpDrainTicks = 0;
            xpCounter = 0;
            return;
        }

        if (!EventHandler.meetsPersistentRequirements(player)) {
            disallowFlight();
            return;
        }

        if (!hasFlightFuel()) {
            disallowFlight();
            return;
        }

        Abilities abilities = player.getAbilities();
        enableFlight(false);

        float xpDrainRate = com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.xpDrainRate;
        if (xpDrainRate > 0) {
            if (abilities.flying) {
                xpDrainTicks++;
                if (xpDrainTicks >= XP_DRAIN_INTERVAL_TICKS) {
                    xpDrainTicks = 0;
                    xpCounter += xpDrainRate;
                    int xpToDrain = (int) Math.floor(xpCounter);
                    if (xpToDrain > 0) {
                        player.giveExperiencePoints(-xpToDrain);
                        xpCounter -= xpToDrain;
                    }
                    if (!hasFlightFuel()) {
                        disallowFlight();
                        return;
                    }
                }
            } else {
                xpDrainTicks = 0;
            }
        }

        flyTicksLeft--;
        if (flyTicksLeft <= 0) {
            disallowFlight();
        }
    }

    @Override
    public void setFlightTicks(int ticks) {
        flyTicksLeft = ticks;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo info) {
        EventHandler.onPlayerTick(this);
    }

    @Inject(method = "setGameMode", at = @At("RETURN"))
    private void onChangeGameMode(GameType gameMode, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValue()) {
            EventHandler.onSetGameMode(gameMode, this);
        }
    }

    private boolean hasFlightFuel() {
        ServerPlayer player = self();
        return com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.xpDrainRate <= 0
                || player.totalExperience > 0
                || player.experienceLevel > 0
                || player.experienceProgress > 0.0F;
    }

    private void enableFlight(boolean setFlying) {
        ServerPlayer player = self();
        Abilities abilities = player.getAbilities();
        boolean changed = !abilities.mayfly;
        abilities.mayfly = true;
        if (setFlying) {
            changed |= !abilities.flying;
            abilities.flying = true;
        }
        if (changed) {
            player.onUpdateAbilities();
        }
    }

    private ServerPlayer self() {
        return (ServerPlayer) (Object) this;
    }
}
