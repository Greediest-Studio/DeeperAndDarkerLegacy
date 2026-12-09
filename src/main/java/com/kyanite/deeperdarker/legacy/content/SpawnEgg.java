package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.regex.*;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SpawnEgg extends ItemMonsterPlacer {
    public final ResourceLocation entityId;
    public final int primary,secondary;
    SpawnEgg(JsonObject definition){
        entityId=Content.id(definition.get("id").getAsString().replace("_spawn_egg",""));
        Matcher colors=Pattern.compile("0x([0-9a-fA-F]+)").matcher(definition.get("source").getAsString());
        if(!colors.find())throw new IllegalStateException("Missing egg color "+entityId);primary=Integer.parseInt(colors.group(1),16);
        if(!colors.find())throw new IllegalStateException("Missing egg color "+entityId);secondary=Integer.parseInt(colors.group(1),16);
    }
    private ItemStack tag(ItemStack stack){
        NBTTagCompound root=stack.hasTagCompound()?stack.getTagCompound():new NBTTagCompound();
        NBTTagCompound entity=root.getCompoundTag("EntityTag");entity.setString("id",entityId.toString());root.setTag("EntityTag",entity);stack.setTagCompound(root);return stack;
    }
    @Override public ItemStack getDefaultInstance(){return tag(new ItemStack(this));}
    @Override public void getSubItems(CreativeTabs tab,NonNullList<ItemStack> items){if(isInCreativeTab(tab))items.add(getDefaultInstance());}
    @Override public String getItemStackDisplayName(ItemStack stack){return net.minecraft.util.text.translation.I18n.translateToLocal(getTranslationKey(stack)+".name").trim();}
    @Override public EnumActionResult onItemUse(EntityPlayer player,World world,BlockPos pos,EnumHand hand,EnumFacing facing,float x,float y,float z){tag(player.getHeldItem(hand));return super.onItemUse(player,world,pos,hand,facing,x,y,z);}
    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){tag(player.getHeldItem(hand));return super.onItemRightClick(world,player,hand);}
}
