package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Stationary dungeon bosses use their own movement, never vanilla wander/melee AI. */
public abstract class GolemBoss extends DadCreature {
    private static final DataParameter<Boolean> SLEEPING=EntityDataManager.createKey(GolemBoss.class,DataSerializers.BOOLEAN);
    private final BossInfoServer boss=new BossInfoServer(getDisplayName(),BossInfo.Color.PURPLE,BossInfo.Overlay.PROGRESS);
    protected BlockPos origin;
    protected int cooldown;
    protected boolean snap=true;

    protected GolemBoss(World world){super(world);setSize(3,3);setNoGravity(true);enablePersistence();experienceValue=50;boss.setDarkenSky(true);boss.setVisible(false);}
    @Override protected void initEntityAI(){}
    @Override protected void entityInit(){super.entityInit();dataManager.register(SLEEPING,true);}
    @Override protected void applyEntityAttributes(){
        super.applyEntityAttributes();attributes(800,40,0);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(12);
        getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(100);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }
    public boolean asleep(){return dataManager.get(SLEEPING);}
    public void home(BlockPos pos){origin=pos.toImmutable();}
    public void wake(EntityLivingBase target){
        if(world.isRemote||cooldown>0||!validTarget(target))return;
        if(origin==null)origin=getPosition();dataManager.set(SLEEPING,false);boss.setVisible(true);setAttackTarget(target);
    }
    protected boolean validTarget(EntityLivingBase e){return e!=null&&e.isEntityAlive()&&e.world==world&&!isOnSameTeam(e)&&getDistanceSq(e)<=10000&&(!(e instanceof EntityPlayer)||!((EntityPlayer)e).isSpectator()&&!((EntityPlayer)e).capabilities.isCreativeMode);}
    public void reset(){
        if(origin!=null)setPositionAndUpdate(origin.getX()+.5,origin.getY(),origin.getZ()+.5);
        cooldown=20;dataManager.set(SLEEPING,true);boss.setVisible(false);setAttackTarget(null);setHealth(getMaxHealth());motionX=motionY=motionZ=0;snap=true;
    }
    @Override protected void updateAITasks(){
        super.updateAITasks();boss.setPercent(getHealth()/getMaxHealth());
        if(cooldown>0||asleep()||!isEntityAlive())return;
        if(!validTarget(getAttackTarget())){
            setAttackTarget(null);
            for(EntityPlayer p:world.getEntitiesWithinAABB(EntityPlayer.class,getEntityBoundingBox().grow(30)))if(validTarget(p)){setAttackTarget(p);break;}
            if(getAttackTarget()==null){reset();return;}
        }
        if(origin!=null&&getDistanceSq(origin)>4096){reset();return;}
        tickBoss();
    }
    protected abstract void tickBoss();
    protected abstract String slideSound();
    @Override public void onLivingUpdate(){
        setNoGravity(true);motionX=motionY=motionZ=0;
        if(!world.isRemote&&cooldown>0)cooldown--;
        super.onLivingUpdate();
        if(!world.isRemote&&snap)setPosition(MathHelper.floor(posX)+.5,MathHelper.floor(posY),MathHelper.floor(posZ)+.5);
    }
    protected void hurtPlayersInside(double strength){
        for(EntityPlayer p:world.getEntitiesWithinAABB(EntityPlayer.class,getEntityBoundingBox().shrink(.4)))if(validTarget(p)){
            if(rand.nextBoolean())p.motionY+=height;
            if(attackEntityAsMob(p)){p.knockBack(this,(float)strength,posX-p.posX,posZ-p.posZ);p.velocityChanged=true;}
        }
    }
    protected void playSlide(){SoundEvent sound=Content.SOUNDS.get(slideSound());if(sound!=null)playSound(sound,1,1);}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){
        if(world.isRemote||cooldown>0)return false;
        if(asleep()){
            if(source.getTrueSource() instanceof EntityLivingBase)wake((EntityLivingBase)source.getTrueSource());
            return false;
        }
        if(source.getTrueSource() instanceof EntityLivingBase&&((EntityLivingBase)source.getTrueSource()).getHeldItemMainhand().getItem() instanceof ItemPickaxe)amount*=2.5F;
        return super.attackEntityFrom(source,amount);
    }
    @Override public void travel(float strafe,float vertical,float forward){}
    @Override public boolean isPotionApplicable(PotionEffect effect){return false;}
    @Override public boolean canBePushed(){return false;}
    @Override public void applyEntityCollision(Entity entity){}
    @Override public boolean isPushedByWater(){return false;}
    @Override public void knockBack(Entity e,float strength,double x,double z){}
    @Override public boolean isNonBoss(){return false;}
    @Override public Entity changeDimension(int dimension){return this;}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return this;}
    @Override public void addTrackingPlayer(EntityPlayerMP p){super.addTrackingPlayer(p);boss.addPlayer(p);}
    @Override public void removeTrackingPlayer(EntityPlayerMP p){super.removeTrackingPlayer(p);boss.removePlayer(p);}
    @Override public void setCustomNameTag(String name){super.setCustomNameTag(name);if(boss!=null)boss.setName(getDisplayName());}
    @Override public void writeEntityToNBT(NBTTagCompound n){
        super.writeEntityToNBT(n);n.setBoolean("is_golem_sleeping",asleep());n.setInteger("cooldown",cooldown);n.setBoolean("snap_to_blocks",snap);
        if(origin!=null)n.setLong("home_position",origin.toLong());
    }
    @Override public void readEntityFromNBT(NBTTagCompound n){
        super.readEntityFromNBT(n);dataManager.set(SLEEPING,!n.hasKey("is_golem_sleeping")||n.getBoolean("is_golem_sleeping"));boss.setVisible(!asleep());
        cooldown=Math.max(0,n.getInteger("cooldown"));snap=!n.hasKey("snap_to_blocks")||n.getBoolean("snap_to_blocks");origin=n.hasKey("home_position")?BlockPos.fromLong(n.getLong("home_position")):null;
    }
}
