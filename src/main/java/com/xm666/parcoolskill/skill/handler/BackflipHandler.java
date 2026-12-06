package com.xm666.parcoolskill.skill.handler;

import com.alrex.parcool.api.SoundEvents;
import com.alrex.parcool.api.unstable.action.ParCoolActionEvent;
import com.alrex.parcool.common.action.impl.Dodge;
import com.alrex.parcool.common.action.impl.Flipping;
import com.alrex.parcool.common.capability.Parkourability;
import com.alrex.parcool.config.ParCoolConfig;
import com.xm666.parcoolskill.Config;
import com.xm666.parcoolskill.ParCoolSkill;
import com.xm666.parcoolskill.compat.SpartanWeaponryHandler;
import com.xm666.parcoolskill.handler.SkillHandler;
import com.xm666.parcoolskill.handler.StaminaHandler;
import com.xm666.parcoolskill.network.SkillParticlePayload;
import com.xm666.parcoolskill.particle.SkillParticleHandler;
import com.xm666.parcoolskill.skill.FlippingSkill;
import com.xm666.timescalelib.handler.TimeScaleHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector2d;

import java.nio.ByteBuffer;
import java.util.Optional;

@Mod.EventBusSubscriber(modid = ParCoolSkill.MODID)
public class BackflipHandler {
    private static final TagKey<Item> AVOIDS_RAPID_USE = TagKey.create(
            Registries.ITEM,
            new ResourceLocation(ParCoolSkill.MODID, "avoids_rapid_use")
    );
    private static boolean releaseUsingItem = false;

    @SubscribeEvent
    public static void onFlippingFinish(ParCoolActionEvent.Finish.Pre event) {
        if (!(event.getAction() instanceof FlippingSkill flippingSkill)) return;

        flippingSkill.parcoolskill$setSkillTime(0);
    }

    @SubscribeEvent
    public static void onFlippingTick(ParCoolActionEvent.Tick.Pre event) {
        if (!(event.getAction() instanceof FlippingSkill flippingSkill)) return;

        var skillTime = flippingSkill.parcoolskill$getSkillTime();
        if (skillTime > 0) {
            flippingSkill.parcoolskill$setSkillTime(skillTime - 1);
        }

        var cooldown = flippingSkill.parcoolskill$getCooldown();
        if (cooldown > 0) {
            flippingSkill.parcoolskill$setCooldown(cooldown - 1);
        }
    }

    @SubscribeEvent
    public static void onUseItemTick(LivingEntityUseItemEvent.Tick event) {
        if (releaseUsingItem || !(event.getEntity() instanceof Player player)) return;

        var parkourability = SkillHandler.getParkourability(player);
        var flippingSkill = (FlippingSkill) parkourability.get(Flipping.class);
        if (flippingSkill.parcoolskill$getSkillTime() == 0) return;

        var stack = event.getItem();
        if (stack.is(AVOIDS_RAPID_USE)) return;

        var duration = event.getDuration() - 1;
        event.setDuration(duration);

        if (player.level().isClientSide()) return;

        player.useItemRemaining = duration;
        if (!isCharged(stack, player)) return;

        releaseUsingItem = true;
        player.releaseUsingItem();
        releaseUsingItem = false;
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR))
            return;

        var parkourability = SkillHandler.getParkourability(player);
        var flippingSkill = (FlippingSkill) parkourability.get(Flipping.class);
        if (flippingSkill.parcoolskill$getSkillTime() == 0) return;

        event.setCanceled(true);
    }

    public static boolean canStart(FlippingSkill flippingSkill, Parkourability parkourability, Flipping.Direction fDirection) {
        return Config.BACKFLIP_ENABLED.get() && flippingSkill.parcoolskill$getCooldown() == 0 && !parkourability.get(Dodge.class).isDoing() && fDirection == Flipping.Direction.Back;
    }

    public static void tryStart(FlippingSkill flippingSkill, Player player, ByteBuffer startInfo) {
        try {
            if (startInfo.getInt(8) == 0) return;
        } catch (Exception e) {
            return;
        }

        var isLocalPlayer = player.isLocalPlayer();
        if (isLocalPlayer) {
            var movement = player.getDeltaMovement();
            var movementVector = new Vector2d(movement.x, movement.z);
            var movementDirection = movementVector.normalize().mul(0.75);
            player.setDeltaMovement(movementDirection.x, movement.y * 1.125, movementDirection.y);
        }

        var isClientSide = player.level().isClientSide();
        if (isLocalPlayer || !isClientSide) {
            var backflipSkillDuration = Config.BACKFLIP_SKILL_DURATION.get();
            var backflipCooldownDuration = Config.BACKFLIP_COOLDOWN_DURATION.get();
            flippingSkill.parcoolskill$setSkillTime(backflipSkillDuration);
            flippingSkill.parcoolskill$setCooldown(backflipCooldownDuration);
        }

        if (isClientSide) {
            if (!ParCoolConfig.Client.Booleans.EnableActionSounds.get()) return;

            player.playSound(SoundEvents.CHARGE_JUMP.get(), 1.0F, 1.0F);
        } else {
            var backflipStaminaConsumption = Config.BACKFLIP_STAMINA_CONSUMPTION.get();
            StaminaHandler.consume(player, backflipStaminaConsumption);

            var backflipBulletTimeScale = Config.BACKFLIP_BULLET_TIME_SCALE.get().floatValue();
            var backflipBulletTimeDuration = Config.BACKFLIP_BULLET_TIME_DURATION.get();
            TimeScaleHandler.applyScale(player, backflipBulletTimeScale, backflipBulletTimeDuration, 40);

            SkillParticleHandler.emit(SkillParticlePayload.Type.SILENT_EFFECT, player);
        }
    }

    public static boolean hasSkillTime(Player player) {
        var parkourability = Parkourability.get(player);
        var flippingSkill = (FlippingSkill) parkourability.get(Flipping.class);
        return flippingSkill.parcoolskill$getSkillTime() > 0;
    }

    private static boolean isCharged(ItemStack stack, LivingEntity shooter) {
        var power = getPower(stack, shooter);
        return power.isPresent() && power.get() >= 1.0F;
    }

    private static Optional<Float> getPower(ItemStack stack, LivingEntity shooter) {
        if (ModList.get().isLoaded("spartanweaponry")) {
            var result = SpartanWeaponryHandler.getPower(stack, shooter);
            if (result.isPresent()) return result;
        }

        var charge = stack.getUseDuration() - shooter.getUseItemRemainingTicks();
        var item = stack.getItem();
        if (item instanceof BowItem) {
            return Optional.of(BowItem.getPowerForTime(charge));
        } else if (item instanceof CrossbowItem) {
            return Optional.of(CrossbowItem.getPowerForTime(charge, stack));
        } else if (item instanceof TridentItem) {
            return Optional.of(charge / 10.0F);
        }
        return Optional.empty();
    }
}
