package com.xm666.parcoolskill.compat;

import com.xm666.parcoolskill.skill.handler.DodgeSkillHandler;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import noppes.npcs.api.event.NpcEvent;
import noppes.npcs.api.wrapper.WrapperNpcAPI;

public class CustomNpcsHandler {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingIncomingDamage(NpcEvent.MeleeAttackEvent event) {
        DodgeSkillHandler.prepareAttack(event.target.getMCEntity(), null);
    }

    public static void register() {
        WrapperNpcAPI.EVENT_BUS.register(CustomNpcsHandler.class);
    }
}
