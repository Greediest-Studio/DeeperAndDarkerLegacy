package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.*;
import net.minecraft.util.DamageSource;
import net.minecraft.world.*;

public final class SculkMillipede extends Floater {
    private static final AttributeModifier ATTACK=new AttributeModifier(UUID.fromString("3b3c6298-6096-463d-8fbb-304dfe9f075a"),"Millipede head attack",1.15,2),ARMOR=new AttributeModifier(UUID.fromString("d37aa9cd-3d8d-4be3-9dd8-8ed5df4e1f3f"),"Millipede head armor",1.25,2);
    private final BossInfoServer boss=new BossInfoServer(getDisplayName(),BossInfo.Color.BLUE,BossInfo.Overlay.PROGRESS);
    public SculkMillipede(World world){super(world);setSize(1.5F,1.5F);boss.setDarkenSky(true);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(56);getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(24);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(128);}
    @Override protected int maxAge(){return -1;}
    @Override protected int chargeDelay(){return 1;}
    @Override protected double chargeMinimumDistance(){return (rand.nextInt(10)==0?4:8)-world.getDifficulty().getId();}
    @Override public void onLivingUpdate(){
        super.onLivingUpdate();if(world.isRemote)return;
        if(!isBody()){if(!getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).hasModifier(ATTACK))getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).applyModifier(ATTACK);if(!getEntityAttribute(SharedMonsterAttributes.ARMOR).hasModifier(ARMOR))getEntityAttribute(SharedMonsterAttributes.ARMOR).applyModifier(ARMOR);}
        else{getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).removeModifier(ATTACK);getEntityAttribute(SharedMonsterAttributes.ARMOR).removeModifier(ARMOR);}
        boolean leader=head()==this;boss.setVisible(leader);float health=0;
        if(leader){for(Floater f:connected())if(f.isEntityAlive())health+=f.getHealth();boss.setPercent(Math.min(1,health/Math.max(1,totalMaxHealth)));}
        for(EntityPlayer p:world.getEntitiesWithinAABB(EntityPlayer.class,getEntityBoundingBox().shrink(.2),p->p!=null&&!p.isSpectator()&&!p.capabilities.isCreativeMode))attackEntityAsMob(p);
        if(isBody()&&world.getDifficulty()==EnumDifficulty.HARD&&rand.nextInt(200*Math.max(1,head().members.size()+1))==0){EntityPlayer target=world.getNearestAttackablePlayer(this,128,128);if(target!=null)shoot(target);}
    }
    public void shoot(EntityLivingBase target){CrystalProjectile crystal=new CrystalProjectile(world,this,target.posX-posX,target.posY+target.getEyeHeight()*.5-posY-getEyeHeight(),target.posZ-posZ);crystal.damage=20;world.spawnEntity(crystal);}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){return !source.isExplosion()&&!source.damageType.equals("deeperdarker.crystal")&&super.attackEntityFrom(source,amount);}
    @Override protected void dropLoot(boolean hit,int looting,DamageSource damage){super.dropLoot(hit,looting,damage);boolean last=true;for(Floater f:connected())if(f!=this&&f.isEntityAlive())last=false;if(last)dropItem(Content.item("purity_soul"),1);}
    @Override public void addTrackingPlayer(EntityPlayerMP p){super.addTrackingPlayer(p);boss.addPlayer(p);}
    @Override public void removeTrackingPlayer(EntityPlayerMP p){super.removeTrackingPlayer(p);boss.removePlayer(p);}
    @Override public void setCustomNameTag(String name){super.setCustomNameTag(name);if(boss!=null)boss.setName(getDisplayName());}
    @Override public void setDead(){if(boss!=null){boss.setVisible(false);for(EntityPlayerMP p:new ArrayList<>(boss.getPlayers()))boss.removePlayer(p);}super.setDead();}
}
