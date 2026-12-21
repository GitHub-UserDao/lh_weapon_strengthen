package dev.lhkongyu.lhweaponstrengthen.event;

import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import dev.lhkongyu.lhweaponstrengthen.attributes.DamageResistance;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class AttributeEvent {

    @SubscribeEvent
    public static void modifyAttributes(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            for (DamageResistance resistance : DamageResistance.values()) {
                event.add(type, resistance.attribute);
            }

            //属性伤害
            event.add(type, LHWeaponStrengthenAttributes.MAGIC_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.FLAME_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.BLACK_FLAME_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.LIGHTNING_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.DARK_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.HOLY_ATTRIBUTE_DAMAGE);
            event.add(type, LHWeaponStrengthenAttributes.SOUL_ATTRIBUTE_DAMAGE);

            //异常累计值
            event.add(type, LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP);
            event.add(type, LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP);
            event.add(type, LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP);
            event.add(type, LHWeaponStrengthenAttributes.ABNORMAL_BURN_BUILDUP);
            event.add(type, LHWeaponStrengthenAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP);
        }
    }
}
