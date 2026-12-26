package com.xm666.parcoolskill.skill.handler;

import com.alrex.parcool.api.unstable.action.ParCoolActionEvent;
import com.alrex.parcool.common.action.impl.CatLeap;
import com.alrex.parcool.common.action.impl.ChargeJump;
import com.alrex.parcool.common.action.impl.Dodge;
import com.alrex.parcool.common.action.impl.Flipping;
import com.alrex.parcool.config.ParCoolConfig;
import com.xm666.parcoolskill.Config;
import com.xm666.parcoolskill.ParCoolSkill;
import com.xm666.parcoolskill.event.PlayerAttackEvent;
import com.xm666.parcoolskill.handler.SkillHandler;
import com.xm666.parcoolskill.network.SkillParticlePayload;
import com.xm666.parcoolskill.particle.SkillParticleHandler;
import com.xm666.parcoolskill.skill.DodgeSkill;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector2d;

@Mod.EventBusSubscriber(modid = ParCoolSkill.MODID)
public class DodgeSkillHandler {
    @SubscribeEvent
    public static void onDodgeStart(ParCoolActionEvent.Start.Pre event) {
        if (!(event.getAction() instanceof DodgeSkill dodgeSkill)) return;

        dodgeSkill.parcoolskill$setAttackReady(true);
    }

    @SubscribeEvent
    public static void onDodgeFinish(ParCoolActionEvent.Finish.Pre event) {
        if (!(event.getAction() instanceof DodgeSkill dodgeSkill)) return;

        dodgeSkill.parcoolskill$setAttackReady(false);
    }

    @SubscribeEvent
    public static void onDodgeTick(ParCoolActionEvent.Tick.Pre event) {
        if (!(event.getAction() instanceof DodgeSkill dodgeSkill)) return;

        var attackReadyTime = dodgeSkill.parcoolskill$getAttackReadyTime();
        if (attackReadyTime == 0) return;

        dodgeSkill.parcoolskill$setAttackReadyTime(attackReadyTime - 1);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingIncomingDamage(LivingAttackEvent event) {
        prepareAttack(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void onPlayerAttack(PlayerAttackEvent.Pre event) {
        var player = event.getEntity();
        var parkourability = SkillHandler.getParkourability(player);
        var dodgeSkill = (DodgeSkill) parkourability.get(Dodge.class);
        dodgeSkill.parcoolskill$setAttackReady(false);

        if (parkourability.get(CatLeap.class).isDoing()
                || parkourability.get(ChargeJump.class).isDoing()
                || parkourability.get(Flipping.class).isDoing()
                || CleaveHandler.isAttacking(player)
                || !isAttackReady(player)
                || !event.isFullStrength()) return;

        var sneakyStrikeDamageMultiplier = Config.SNEAKY_STRIKE_DAMAGE_MULTIPLIER.get().floatValue();
        var sneakyStrikeBackstabDamageMultiplier = Config.SNEAKY_STRIKE_BACKSTAB_DAMAGE_MULTIPLIER.get().floatValue();
        var target = event.getTarget();
        var behind = isBehindTarget(player, target);
        var damageMultiplier = behind ? sneakyStrikeBackstabDamageMultiplier : sneakyStrikeDamageMultiplier;
        event.setCriticalHit(true);
        event.setDamageMultiplier(event.getDamageMultiplier() * damageMultiplier);
        event.setDisableSweep(false);

        event.setDisableCrit(true);
        SkillParticleHandler.emit(SkillParticlePayload.Type.SILENT_HIT, target);
    }

    public static void prepareAttack(Entity entity, DamageSource source) {
        if (!Config.SNEAKY_STRIKE_ENABLED.get() || !(entity instanceof Player player) || source != null && source.is(DamageTypeTags.BYPASSES_ARMOR))
            return;

        var parkourability = SkillHandler.getParkourability(player);
        if (!parkourability.getServerLimitation().get(ParCoolConfig.Server.Booleans.DodgeProvideInvulnerableFrame))
            return;

        var dodge = parkourability.get(Dodge.class);
        if (!dodge.isDoing() || dodge.getDoingTick() > 10) return;

        var sneakyStrikeReadyDuration = Config.SNEAKY_STRIKE_READY_DURATION.get();
        var dodgeSkill = (DodgeSkill) dodge;
        dodgeSkill.parcoolskill$setAttackReadyTime(sneakyStrikeReadyDuration);
    }

    private static boolean isAttackReady(Player player) {
        var parkourability = SkillHandler.getParkourability(player);
        var dodgeSkill = (DodgeSkill) parkourability.get(Dodge.class);
        if (dodgeSkill.parcoolskill$getAttackReadyTime() == 0) return false;

        dodgeSkill.parcoolskill$setAttackReadyTime(0);

        var stamina = SkillHandler.getStamina(player);
        if (stamina.getMaxValue() == 1) return true;

        var sneakyStrikeStaminaConsumption = Config.SNEAKY_STRIKE_STAMINA_CONSUMPTION.get();
        return stamina.getValue() >= sneakyStrikeStaminaConsumption;
    }

    private static boolean isBehindTarget(Player player, Entity target) {
        if (!(target instanceof LivingEntity living)) return false;

        var offset = getOffset(player.position(), living.position());
        var direction = getDirection(living.yBodyRot);
        return offset.dot(direction) < 0.0;
    }

    private static Vector2d getOffset(Vec3 from, Vec3 to) {
        return new Vector2d(from.x - to.x, from.z - to.z);
    }

    private static Vector2d getDirection(float yaw) {
        var radian = yaw * Mth.DEG_TO_RAD;
        var x = -Mth.sin(radian);
        var z = Mth.cos(radian);
        return new Vector2d(x, z);
    }
}
