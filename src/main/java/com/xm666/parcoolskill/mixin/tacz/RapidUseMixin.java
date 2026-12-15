package com.xm666.parcoolskill.mixin.tacz;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.animation.statemachine.GunAnimationStateContext;
import com.tacz.guns.client.gameplay.LocalPlayerShoot;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.BurstData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.xm666.parcoolskill.compat.TaCZHandler;
import com.xm666.parcoolskill.skill.handler.BackflipHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Function;

public class RapidUseMixin {
    @Mixin(value = GunData.class, remap = false)
    private static class GunDataMixin {
        @ModifyReturnValue(method = "getShootInterval", at = @At("RETURN"))
        private long modifyShootInterval(long original, LivingEntity shooter, FireMode fireMode) {
            if (shooter instanceof Player player && BackflipHandler.hasSkillTime(player) && fireMode != FireMode.AUTO)
                return original / 2L;

            return original;
        }
    }

    private static class BurstMixin {
        @Mixin(value = BurstData.class, remap = false)
        private static class BurstDataMixin {
            @ModifyReturnValue(method = "getMinInterval", at = @At("RETURN"))
            private double modifyMinInterval(double original) {
                if (TaCZHandler.modifyMinInterval)
                    return original * 0.5;

                return original;
            }
        }

        @OnlyIn(Dist.CLIENT)
        @Mixin(value = LocalPlayerShoot.class, remap = false)
        private static class LocalPlayerShootMixin {
            @Shadow
            @Final
            private LocalPlayer player;

            @ModifyExpressionValue(method = "getCoolDown", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BurstData;getMinInterval()D"))
            private double modifyMinInterval(double original) {
                if (BackflipHandler.hasSkillTime(player))
                    return original * 0.5;

                return original;
            }
        }

        @Mixin(value = LivingEntityShoot.class, remap = false)
        private static class LivingEntityShootMixin {
            @Shadow
            @Final
            private LivingEntity shooter;

            @ModifyArg(method = "getShootCoolDown(J)J", at = @At(value = "INVOKE", target = "Ljava/util/Optional;map(Ljava/util/function/Function;)Ljava/util/Optional;", ordinal = 0))
            private <T, U> Function<? super T, ? extends U> modifyMinInterval(@NotNull Function<? super T, ? extends U> mapper) {
                return (index) -> {
                    TaCZHandler.modifyMinInterval = shooter instanceof Player player && BackflipHandler.hasSkillTime(player);
                    var result = mapper.apply(index);
                    TaCZHandler.modifyMinInterval = false;
                    return result;
                };
            }
        }

        @OnlyIn(Dist.CLIENT)
        @Mixin(value = GunAnimationStateContext.class, remap = false)
        private static class GunAnimationStateContextMixin {
            @ModifyExpressionValue(method = "lambda$getShootInterval$2", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BurstData;getMinInterval()D"))
            private double modifyMinInterval(double original, @Local(name = "livingEntity") LivingEntity livingEntity) {
                if (livingEntity instanceof Player player && BackflipHandler.hasSkillTime(player))
                    return original * 0.5;

                return original;
            }
        }

        @Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
        private static class ModernKineticGunScriptAPIMixin {
            @Shadow
            private LivingEntity shooter;

            @ModifyExpressionValue(method = "getShootInterval", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BurstData;getMinInterval()D"))
            private double modifyMinInterval(double original) {
                if (shooter instanceof Player player && BackflipHandler.hasSkillTime(player))
                    return original * 0.5;

                return original;
            }
        }
    }

    private static class ReloadMixin {
        @OnlyIn(Dist.CLIENT)
        @Mixin(value = ObjectAnimationRunner.class, remap = false)
        private static class ObjectAnimationRunnerMixin {
            @ModifyReturnValue(method = "elapsedSinceLastUpdate", at = @At(value = "RETURN", ordinal = 1))
            private long modifyAlphaProgress(long alphaProgress) {
                var mc = Minecraft.getInstance();
                var player = mc.player;
                if (player != null && BackflipHandler.hasSkillTime(player))
                    return alphaProgress * 2L;

                return alphaProgress;
            }
        }

        @Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
        private static class ModernKineticGunScriptAPIMixin {
            @Shadow
            private LivingEntity shooter;

            @ModifyReturnValue(method = "getReloadTime", at = @At("RETURN"))
            private long modifyReloadTime(long original) {
                if (shooter instanceof Player player && BackflipHandler.hasSkillTime(player))
                    return original * 2L;

                return original;
            }
        }
    }
}
