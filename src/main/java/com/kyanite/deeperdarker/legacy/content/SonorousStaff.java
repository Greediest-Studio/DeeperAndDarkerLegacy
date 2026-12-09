package com.kyanite.deeperdarker.legacy.content;

import java.util.*;
import com.kyanite.deeperdarker.legacy.LegacyConfig;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class SonorousStaff extends Item {
    @Override public ActionResult<ItemStack> onItemRightClick(World w,EntityPlayer p,EnumHand h){p.setActiveHand(h);return new ActionResult<>(EnumActionResult.SUCCESS,p.getHeldItem(h));}
    @Override public int getMaxItemUseDuration(ItemStack stack){return 72000;}
    @Override public EnumAction getItemUseAction(ItemStack stack){return EnumAction.BOW;}
    @Override public boolean getIsRepairable(ItemStack stack,ItemStack material){return material.getItem()==Content.item("soul_crystal");}
    @Override public void onPlayerStoppedUsing(ItemStack stack,World world,EntityLivingBase user,int left){
        if(world.isRemote||!(user instanceof EntityPlayer))return;EntityPlayer player=(EntityPlayer)user;
        int charge=Math.max(0,getMaxItemUseDuration(stack)-left),damage=(int)Math.round(LegacyConfig.staffDamage/(1+16/Math.exp(.06*charge))),range=Math.min(LegacyConfig.staffRange,(int)Math.round(3*Math.log(charge+1)));
        Vec3d eyes=player.getPositionEyes(1),facing=player.getLookVec();Set<Entity> hit=new HashSet<>();
        for(int i=0;i<range;i++){
            Vec3d point=eyes.add(facing.scale(i));BlockPos pos=new BlockPos(point);if(world.getBlockState(pos).isOpaqueCube())break;
            if(i%2==0&&world instanceof WorldServer)((WorldServer)world).spawnParticle(EnumParticleTypes.SPELL_MOB,false,point.x,point.y,point.z,3,.08,.08,.08,.01);
            for(EntityLivingBase target:world.getEntitiesWithinAABB(EntityLivingBase.class,new AxisAlignedBB(pos).grow(.4))){
                if(target==player||!hit.add(target))continue;
                int scaled=(int)(damage*(1-Math.pow(i/(double)range,2)/3));
                target.attackEntityFrom(new EntityDamageSource("sonic_boom",player).setDamageBypassesArmor().setMagicDamage(),scaled);
                double resistance=(1-target.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue())*LegacyConfig.staffKnockback;target.addVelocity(facing.x*resistance,facing.y*resistance,facing.z*resistance);
            }
        }
        SoundEvent sound=Content.SOUNDS.get("item.sonorous_staff.sonic_boom");if(sound!=null)world.playSound(null,player.posX,player.posY,player.posZ,sound,SoundCategory.PLAYERS,1,1);
        if(!player.capabilities.isCreativeMode)stack.damageItem(1,player);player.getCooldownTracker().setCooldown(this,LegacyConfig.staffCooldown);
    }
    @Override public boolean hasEffect(ItemStack s){return super.hasEffect(s)||s.hasTagCompound()&&s.getTagCompound().getBoolean("charged");}
    @Override public void onUpdate(ItemStack s,World w,Entity e,int slot,boolean selected){if(e instanceof EntityPlayer){EntityPlayer p=(EntityPlayer)e;boolean charged=p.getActiveItemStack()==s&&p.getItemInUseMaxCount()>=128;if(charged||s.hasTagCompound()){if(!s.hasTagCompound())s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());s.getTagCompound().setBoolean("charged",charged);}}}
}
