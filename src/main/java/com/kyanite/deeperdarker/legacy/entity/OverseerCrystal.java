package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.world.*;

public final class OverseerCrystal extends OverseerAttachment {
    private static final DataParameter<Integer> HEALTH=EntityDataManager.createKey(OverseerCrystal.class,DataSerializers.VARINT);
    public OverseerCrystal(World world){super(world);setSize(.5F,.5F);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(HEALTH,3);}
    public int health(){return dataManager.get(HEALTH);}
    @Override public boolean canBeCollidedWith(){return !isDead;}
    @Override public void onUpdate(){super.onUpdate();if(!world.isRemote&&ticksExisted>20&&owner()!=null&&!owner().ownsCrystal(getUniqueID()))setDead();}
    @Override public boolean attackEntityFrom(DamageSource source,float damage){
        if(world.isRemote||isDead||!(source.getTrueSource() instanceof EntityPlayer)||source.isProjectile()||source.getImmediateSource()!=source.getTrueSource())return false;
        dataManager.set(HEALTH,health()-1);SoundEvent s=Content.SOUNDS.get(health()>0?"entity.overseer_crystal.hit":"entity.overseer_crystal.break");if(s!=null)playSound(s,1,1);
        if(health()<=0){((WorldServer)world).spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL,posX,posY,posZ,5,.1,.1,.1,.05);setDead();}return true;
    }
    @Override public void setDead(){Overseer o=owner();if(!world.isRemote&&o!=null)o.crystalBroken(getUniqueID());super.setDead();}
    @Override protected void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("health",health());}
    @Override protected void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);dataManager.set(HEALTH,n.hasKey("health")?n.getInteger("health"):3);}
}
