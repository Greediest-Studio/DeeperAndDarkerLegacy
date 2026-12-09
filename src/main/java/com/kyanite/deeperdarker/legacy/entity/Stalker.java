package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.util.List;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.world.*;

/** Uses the same real vibration receiver as Shattered; ringing is server authoritative. */
public final class Stalker extends Shattered {
    private static final DataParameter<Integer> RING=EntityDataManager.createKey(Stalker.class,DataSerializers.VARINT);
    private final BossInfoServer boss=new BossInfoServer(getDisplayName(),BossInfo.Color.BLUE,BossInfo.Overlay.PROGRESS);
    private int cooldown=440;
    public Stalker(World world){super(world);setSize(1,4.4F);boss.setDarkenSky(true);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(RING,0);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(200,22,.3);getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(4);getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(20);}
    @Override public int vibrationRadius(){return 20;}
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();if(world.isRemote)return;boss.setPercent(getHealth()/getMaxHealth());
        List<EntityPlayer> players=world.getEntitiesWithinAABB(EntityPlayer.class,getEntityBoundingBox().grow(10,8,10),p->p!=null&&p.isEntityAlive()&&!p.isSpectator()&&!p.capabilities.isCreativeMode);
        if(!players.isEmpty()||cooldown<0){
            cooldown--;if(cooldown==0)dataManager.set(RING,200);
            if(cooldown<0&&cooldown>=-200){
                dataManager.set(RING,200+cooldown);
                for(EntityPlayer p:players)p.attackEntityFrom(new EntityDamageSource("deeperdarker.ring",this).setDamageBypassesArmor().setMagicDamage(),2);
                if(!players.isEmpty()&&cooldown%40==0)for(int i=0,n=1+rand.nextInt(3);i<n;i++){
                    SculkLeech leech=new SculkLeech(world);leech.setLocationAndAngles(posX+rand.nextInt(11)-5,posY,posZ+rand.nextInt(11)-5,rand.nextFloat()*360,0);
                    if(world.isBlockLoaded(leech.getPosition())&&world.getCollisionBoxes(leech,leech.getEntityBoundingBox()).isEmpty())world.spawnEntity(leech);
                }
            }else if(cooldown< -200){cooldown=440;dataManager.set(RING,0);}
        }
    }
    public int ringTicks(){return dataManager.get(RING);}
    @Override public void addTrackingPlayer(EntityPlayerMP p){super.addTrackingPlayer(p);boss.addPlayer(p);}
    @Override public void removeTrackingPlayer(EntityPlayerMP p){super.removeTrackingPlayer(p);boss.removePlayer(p);}
    @Override public void setCustomNameTag(String name){super.setCustomNameTag(name);if(boss!=null)boss.setName(getDisplayName());}
    @Override protected SoundEvent getAmbientSound(){return Content.SOUNDS.get("entity.stalker.ambient");}
    @Override protected SoundEvent getDeathSound(){return Content.SOUNDS.get("entity.stalker.death");}
    @Override protected SoundEvent getHurtSound(DamageSource source){return Content.SOUNDS.get("entity.stalker.hurt");}
    @Override protected float getSoundVolume(){return 1;}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("RingCooldown",cooldown);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);if(n.hasKey("RingCooldown"))cooldown=n.getInteger("RingCooldown");dataManager.set(RING,cooldown<0?Math.max(0,200+cooldown):0);}
}
