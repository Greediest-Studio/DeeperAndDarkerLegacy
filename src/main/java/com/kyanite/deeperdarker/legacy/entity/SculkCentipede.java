package com.kyanite.deeperdarker.legacy.entity;

import java.util.UUID;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public final class SculkCentipede extends DadCreature {
    private UUID angryAt;
    private int angerTicks;
    public SculkCentipede(World world){super(world);setSize(1,.2F);}
    @Override protected void initEntityAI(){
        tasks.addTask(0,new EntityAISwimming(this));
        tasks.addTask(1,new EntityAIAttackMelee(this,1.3,true));
        tasks.addTask(2,new EntityAIWanderAvoidWater(this,.9));
        tasks.addTask(3,new EntityAIWander(this,.7));
        tasks.addTask(4,new EntityAIWatchClosest(this,EntityPlayer.class,5));
        tasks.addTask(5,new EntityAILookIdle(this));
        targetTasks.addTask(1,new EntityAIHurtByTarget(this,true));
        targetTasks.addTask(2,new EntityAINearestAttackableTarget<EntityPlayer>(this,EntityPlayer.class,10,true,false,
                player->player!=null&&angerTicks>0&&player.getUniqueID().equals(angryAt)));
    }
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(20,3,.2);}
    @Override public void setAttackTarget(EntityLivingBase target){
        super.setAttackTarget(target);
        if(target!=null&&!target.getUniqueID().equals(angryAt)){angryAt=target.getUniqueID();angerTicks=300+rand.nextInt(301);}
    }
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();
        if(!world.isRemote&&angerTicks>0&&--angerTicks==0){angryAt=null;setAttackTarget(null);setRevengeTarget(null);}
    }
    @Override public void writeEntityToNBT(NBTTagCompound nbt){super.writeEntityToNBT(nbt);nbt.setInteger("AngerTime",angerTicks);if(angryAt!=null)nbt.setUniqueId("AngryAt",angryAt);}
    @Override public void readEntityFromNBT(NBTTagCompound nbt){super.readEntityFromNBT(nbt);angerTicks=nbt.getInteger("AngerTime");angryAt=nbt.hasUniqueId("AngryAt")?nbt.getUniqueId("AngryAt"):null;}
}
