package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public final class IcicleShard extends EntityArrow {
    private int grounded;
    public IcicleShard(World world){super(world);setSize(.3F,.3F);pickupStatus=PickupStatus.DISALLOWED;}
    @Override protected ItemStack getArrowStack(){return ItemStack.EMPTY;}
    private boolean hurt(Entity e,float damage){return e.attackEntityFrom(new EntityDamageSourceIndirect("deeperdarker.icicle",this,shootingEntity==null?this:shootingEntity).setProjectile(),damage)&&!(e instanceof EntityEnderman);}
    private void landSound(){SoundEvent s=Content.SOUNDS.get("entity.icicle_shard.land");if(s!=null)playSound(s,1,1);}
    @Override protected void onHit(RayTraceResult hit){
        if(hit.entityHit!=null){if(hit.entityHit instanceof EntityFallingBlock)return;if(hurt(hit.entityHit,8)){landSound();setDead();}}
        else{super.onHit(hit);landSound();}
    }
    @Override public void onUpdate(){
        super.onUpdate();if(world.isRemote||!inGround)return;
        boolean touched=false;for(EntityLivingBase e:world.getEntitiesWithinAABB(EntityLivingBase.class,getEntityBoundingBox().grow(.0625)))if(!e.isSneaking()&&hurt(e,6))touched=true;
        if(touched){landSound();setDead();}else if(++grounded>400)setDead();
    }
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("grounded_ticks",grounded);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);grounded=n.getInteger("grounded_ticks");pickupStatus=PickupStatus.DISALLOWED;}
}
