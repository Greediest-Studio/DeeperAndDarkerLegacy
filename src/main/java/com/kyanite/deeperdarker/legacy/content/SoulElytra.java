package com.kyanite.deeperdarker.legacy.content;

import com.google.common.collect.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;

public final class SoulElytra extends ItemElytra {
    public static Item vanillaFlightItem(Item item){return item instanceof SoulElytra?Items.ELYTRA:item;}
    @Override public boolean getIsRepairable(ItemStack stack,ItemStack ingredient){return ingredient.getItem()==Content.item("soul_crystal");}
    @Override public EntityEquipmentSlot getEquipmentSlot(ItemStack stack){return EntityEquipmentSlot.CHEST;}
    @Override public boolean isValidArmor(ItemStack stack,EntityEquipmentSlot slot,Entity entity){return slot==EntityEquipmentSlot.CHEST;}
    @Override public Multimap<String,AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot){
        Multimap<String,AttributeModifier> modifiers=HashMultimap.create(super.getItemAttributeModifiers(slot));
        if(slot==EntityEquipmentSlot.CHEST)modifiers.put(SharedMonsterAttributes.ARMOR.getName(),new AttributeModifier(java.util.UUID.fromString("d5b2d634-4413-4ba6-8c23-783948b14608"),"Soul Elytra armor",3,0));return modifiers;
    }
}
