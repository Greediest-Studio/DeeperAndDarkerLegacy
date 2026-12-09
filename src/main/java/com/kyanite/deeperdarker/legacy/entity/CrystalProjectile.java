package com.kyanite.deeperdarker.legacy.entity;

import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public final class CrystalProjectile extends EntityFireball {
    public float damage=10;
    public CrystalProjectile(World world){super(world);setSize(.5F,.5F);}
    public CrystalProjectile(World world,EntityLivingBase owner,double x,double y,double z){super(world,owner,x,y,z);setSize(.5F,.5F);setPosition(owner.posX,owner.posY+owner.getEyeHeight(),owner.posZ);}
    @Override protected boolean isFireballFiery(){return false;}
    @Override protected EnumParticleTypes getParticleType(){return EnumParticleTypes.END_ROD;}
    private void hurt(Entity entity,float value){if(entity==shootingEntity||entity instanceof Overseer||entity instanceof OverseerAttachment||entity instanceof SculkMillipede||entity instanceof EntityItem)return;entity.attackEntityFrom(new EntityDamageSourceIndirect("deeperdarker.crystal",this,shootingEntity).setProjectile(),value);}
    @Override protected void onImpact(RayTraceResult hit){
        if(world.isRemote)return;if(hit.entityHit==shootingEntity||hit.entityHit instanceof SculkMillipede)return;
        if(hit.entityHit!=null)hurt(hit.entityHit,damage);
        for(Entity entity:world.getEntitiesWithinAABBExcludingEntity(this,getEntityBoundingBox().grow(1.5)))hurt(entity,5);
        world.setEntityState(this,(byte)3);setDead();
    }
    @Override public void handleStatusUpdate(byte status){if(status==3)world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL,posX,posY,posZ,0,0,0);else super.handleStatusUpdate(status);}
    @Override public void onUpdate(){super.onUpdate();if(!world.isRemote&&(ticksExisted>600||posY>500||shootingEntity!=null&&getDistanceSq(shootingEntity)>25600))setDead();}
    @Override public boolean canBeCollidedWith(){return false;}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){return false;}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setFloat("damage",damage);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);if(n.hasKey("damage"))damage=n.getFloat("damage");}
}
