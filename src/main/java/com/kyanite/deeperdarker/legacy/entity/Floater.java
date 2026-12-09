package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.*;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Linked segments use UUIDs and bounded iterative walks, including after chunk reload. */
public class Floater extends EntityVex {
    private static final DataParameter<Boolean> SPECIAL=EntityDataManager.createKey(Floater.class,DataSerializers.BOOLEAN),BODY=EntityDataManager.createKey(Floater.class,DataSerializers.BOOLEAN);
    private UUID nextId,headId;
    protected final Set<UUID> members=new LinkedHashSet<>();
    protected float totalMaxHealth;
    private int age;
    public Floater(World world){super(world);setSize(.625F,.625F);enablePersistence();members.add(getUniqueID());totalMaxHealth=getMaxHealth();headId=getUniqueID();
        moveHelper=new EntityMoveHelper(this){
            @Override public void onUpdateMoveHelper(){
                if(isBody()||action!=Action.MOVE_TO)return;Vec3d delta=new Vec3d(posX-Floater.this.posX,posY-Floater.this.posY,posZ-Floater.this.posZ);double length=delta.length();
                if(length<getEntityBoundingBox().getAverageEdgeLength()){action=Action.WAIT;motionX*=.5;motionY*=.5;motionZ*=.5;}
                else{double a=speed*.05/length;motionX+=delta.x*a;motionY+=delta.y*a;motionZ+=delta.z*a;}
                getLookHelper().setLookPosition(posX,posY,posZ,180,180);renderYawOffset=rotationYaw;
            }
        };
    }
    @Override protected void entityInit(){super.entityInit();dataManager.register(SPECIAL,false);dataManager.register(BODY,false);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(28);getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(12);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(64);}
    @Override protected void initEntityAI(){
        targetTasks.addTask(1,new EntityAIHurtByTarget(this,false));targetTasks.addTask(3,new EntityAINearestAttackableTarget<>(this,EntityPlayer.class,true));
        tasks.addTask(2,new EntityAIBase(){
            {setMutexBits(7);}
            @Override public boolean shouldExecute(){return isBody();}
            @Override public void updateTask(){motionX=motionY=motionZ=0;}
        });
        tasks.addTask(4,new EntityAIBase(){
            {setMutexBits(1);}
            @Override public boolean shouldExecute(){return getAttackTarget()!=null&&getAttackTarget().isEntityAlive()&&!moveHelper.isUpdating()&&rand.nextInt(chargeDelay())==0&&getDistanceSq(getAttackTarget())>chargeMinimumDistance()*chargeMinimumDistance();}
            @Override public void startExecuting(){EntityLivingBase target=getAttackTarget();moveHelper.setMoveTo(target.posX,target.posY+target.getEyeHeight(),target.posZ,1);setCharging(true);}
            @Override public boolean shouldContinueExecuting(){return isCharging()&&moveHelper.isUpdating()&&getAttackTarget()!=null&&getAttackTarget().isEntityAlive();}
            @Override public void updateTask(){EntityLivingBase target=getAttackTarget();if(getEntityBoundingBox().intersects(target.getEntityBoundingBox())){attackEntityAsMob(target);setCharging(false);}}
            @Override public void resetTask(){setCharging(false);}
        });
        tasks.addTask(8,new EntityAIBase(){
            @Override public boolean shouldExecute(){return !isBody()&&!moveHelper.isUpdating()&&rand.nextInt(7)==0;}
            @Override public void startExecuting(){moveHelper.setMoveTo(posX+rand.nextInt(15)-7,posY+rand.nextInt(11)-5,posZ+rand.nextInt(15)-7,.25);}
            @Override public boolean shouldContinueExecuting(){return false;}
        });
    }
    protected int chargeDelay(){return 7;}
    protected double chargeMinimumDistance(){return 2;}
    protected int maxAge(){return 3600;}
    @Override protected void setEquipmentBasedOnDifficulty(DifficultyInstance difficulty){}
    @Override public void onUpdate(){
        super.onUpdate();if(world.isRemote)return;
        if(isBody()){
            Floater next=resolve(nextId);
            if(next!=null){if(!next.isEntityAlive())leaveWorm();else{
                Vec3d delta=next.getPositionVector().subtract(getPositionVector());double d=delta.length();
                if(d>next.width){Vec3d step=delta.scale((d-next.width)/d);setPosition(posX+step.x,posY+step.y,posZ+step.z);}
                getLookHelper().setLookPositionWithEntity(next,180,180);motionX=motionY=motionZ=0;
            }}
        }
        if(maxAge()>0&&++age>=maxAge()&&!isBody()&&members.size()>1)for(Floater member:connected())member.setDead();
    }
    protected Floater resolve(UUID id){if(id==null||!(world instanceof WorldServer))return null;Entity e=((WorldServer)world).getEntityFromUuid(id);return e instanceof Floater?(Floater)e:null;}
    public Floater head(){Floater head=resolve(headId);return head==null?this:head;}
    public boolean isBody(){return dataManager.get(BODY);}
    public boolean isSpecial(){return dataManager.get(SPECIAL);}
    public void setSpecial(boolean special){dataManager.set(SPECIAL,special);}
    public void joinWorm(Floater next){
        if(next==this||next.world!=world)return;
        Set<UUID> seen=new HashSet<>();Floater cursor=next;
        while(cursor!=null){if(cursor==this||!seen.add(cursor.getUniqueID()))return;cursor=resolve(cursor.nextId);}
        Floater head=next.head();nextId=next.getUniqueID();headId=head.getUniqueID();dataManager.set(BODY,true);
        head.members.addAll(members);head.totalMaxHealth+=totalMaxHealth;
        for(Floater segment:connected())segment.headId=headId;
        head.members.add(getUniqueID());
    }
    public void leaveWorm(){nextId=null;dataManager.set(BODY,false);}
    public List<Floater> connected(){List<Floater> result=new ArrayList<>();for(UUID id:new ArrayList<>(head().members)){Floater e=id.equals(getUniqueID())?this:resolve(id);if(e!=null)result.add(e);}if(result.isEmpty())result.add(this);return result;}
    public static Floater generate(World world,int count,double x,double y,double z,boolean millipede){
        if(count<1||count>256)throw new IllegalArgumentException("Worm segment count must be 1..256");
        Floater head=null,previous=null;
        for(int i=0;i<count;i++){
            Floater segment=millipede?new SculkMillipede(world):new Floater(world);segment.setLocationAndAngles(x,y,z,0,0);
            if(!world.spawnEntity(segment))break;
            if(previous!=null)segment.joinWorm(previous);else{head=segment;head.setSpecial(true);}previous=segment;
        }return head;
    }
    @Override public void setDead(){
        if(isDead){super.setDead();return;}
        if(!world.isRemote&&members!=null){
            Floater old=head();List<Floater> group=connected();Floater replacement=null;
            for(Floater member:group)if(member!=this&&member.isEntityAlive()){
                if(getUniqueID().equals(member.nextId)){member.leaveWorm();replacement=member;}
                else if(replacement==null)replacement=member;
            }
            old.members.remove(getUniqueID());
            if(old==this&&replacement!=null){replacement.members.clear();replacement.members.addAll(old.members);replacement.totalMaxHealth=old.totalMaxHealth;
                for(Floater member:group)if(member!=this)member.headId=replacement.getUniqueID();}
        }
        super.setDead();
    }
    @Override public boolean canBePushed(){return false;}
    @Override public void applyEntityCollision(Entity entity){}
    @Override public void knockBack(Entity entity,float strength,double x,double z){}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return this;}
    @Override public float getEyeHeight(){return height/2;}
    @Override public int getBrightnessForRender(){return 15728880;}
    @Override protected SoundEvent getAmbientSound(){return null;}
    @Override protected ResourceLocation getLootTable(){return Content.id("entities/"+(this instanceof SculkMillipede?"sculk_millipede":"floater"));}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);if(nextId!=null)n.setUniqueId("next_worm",nextId);if(headId!=null)n.setUniqueId("worm_head",headId);n.setFloat("total_max_health",totalMaxHealth);n.setInteger("WormAge",age);n.setBoolean("special",isSpecial());NBTTagList list=new NBTTagList();for(UUID id:head().members)list.appendTag(new NBTTagString(id.toString()));n.setTag("worm_parts",list);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);nextId=n.hasUniqueId("next_worm")?n.getUniqueId("next_worm"):null;headId=n.hasUniqueId("worm_head")?n.getUniqueId("worm_head"):getUniqueID();dataManager.set(BODY,nextId!=null);setSpecial(n.getBoolean("special"));age=n.getInteger("WormAge");totalMaxHealth=Math.max(getMaxHealth(),n.getFloat("total_max_health"));members.clear();NBTTagList list=n.getTagList("worm_parts",8);for(int i=0;i<list.tagCount();i++)try{members.add(UUID.fromString(list.getStringTagAt(i)));}catch(IllegalArgumentException ignored){}members.add(getUniqueID());}
}
