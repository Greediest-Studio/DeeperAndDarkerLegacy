package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.*;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.*;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Original health-tier phase schedule. All attacks and transitions run on the server. */
public final class Overseer extends DadCreature {
    private static final DataParameter<Integer> INVULNERABLE=EntityDataManager.createKey(Overseer.class,DataSerializers.VARINT);
    private static final DataParameter<BlockPos> ALTAR=EntityDataManager.createKey(Overseer.class,DataSerializers.BLOCK_POS);
    private static final DataParameter<Boolean> HAS_ALTAR=EntityDataManager.createKey(Overseer.class,DataSerializers.BOOLEAN);
    private static final UUID ARMOR=UUID.fromString("94be3129-a9e0-4338-b12c-84f0659d4ae8"),TOUGHNESS=UUID.fromString("4df817f4-0700-47d2-a25f-c58435279699");
    private final BossInfoServer boss=new BossInfoServer(getDisplayName(),BossInfo.Color.PURPLE,BossInfo.Overlay.PROGRESS);
    private final Deque<Phase> phases=new ArrayDeque<>();
    private final Set<UUID> crystals=new LinkedHashSet<>(),lasers=new LinkedHashSet<>();
    private BlockPos altar;
    public Overseer(World w){super(w);setSize(2,2);setNoGravity(true);isImmuneToFire=true;experienceValue=50;enablePersistence();boss.setDarkenSky(true);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(INVULNERABLE,220);dataManager.register(ALTAR,BlockPos.ORIGIN);dataManager.register(HAS_ALTAR,false);}
    @Override protected void initEntityAI(){}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();attributes(1000,40,0);getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(15);getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).setBaseValue(7);getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(100);}
    public int invulnerableTicks(){return dataManager.get(INVULNERABLE);}
    public void setAltar(BlockPos pos){altar=pos.toImmutable();dataManager.set(ALTAR,altar);dataManager.set(HAS_ALTAR,true);lockAltar(true);}
    public BlockPos altar(){return dataManager.get(HAS_ALTAR)?dataManager.get(ALTAR):null;}
    private void lockAltar(boolean locked){if(!world.isRemote&&altar!=null&&world.isBlockLoaded(altar)&&world.getBlockState(altar).getBlock()==Content.block("sculk_altar"))world.setBlockState(altar,LegacyBlocks.Stateful.with(world.getBlockState(altar),"boss_locked",Boolean.toString(locked)),2);}
    @Override public void onLivingUpdate(){
        setNoGravity(true);motionX=motionY=motionZ=0;
        if(!world.isRemote){
            if(altar!=null&&world.isBlockLoaded(altar)&&world.getBlockState(altar).getBlock()!=Content.block("sculk_altar")){setDead();return;}
            if(invulnerableTicks()>0){dataManager.set(INVULNERABLE,invulnerableTicks()-1);setHealth(getMaxHealth());}
        }
        super.onLivingUpdate();
    }
    @Override protected void updateAITasks(){
        super.updateAITasks();boss.setPercent(getHealth()/getMaxHealth());if(invulnerableTicks()>0)return;
        if(phases.isEmpty())populate();Phase phase=phases.peek();if(!phase.started){phase.started=true;start(phase);}
        if(phase.kind==4){
            if(rand.nextFloat()<phase.probability){shoot();phase.remaining--;}
        }else phase.remaining--;
        if(phase.remaining<=0||phase.kind==1&&crystals.isEmpty()){end(phase);phases.removeFirst();}
    }
    private void populate(){
        float h=getHealth()/getMaxHealth();int tier=h>.75?0:h>.5?1:h>.25?2:3;
        phases.add(new Phase(1,new int[]{300,400,500,450}[tier],new int[]{3,4,5,5}[tier],0,0,0));
        phases.add(new Phase(0,100,0,0,0,0));phases.add(new Phase(2,tier==3?300:400,3+tier,0,0,0));
        phases.add(new Phase(3,1000,tier<2?3:4,new int[]{4,5,5,6}[tier],tier==0?6:8,0));
        if(tier>=2)phases.add(new Phase(4,tier==2?100:300,0,0,0,tier==2?.05F:.15F));
    }
    private void armor(boolean enabled){
        getEntityAttribute(SharedMonsterAttributes.ARMOR).removeModifier(ARMOR);getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).removeModifier(TOUGHNESS);
        if(enabled){getEntityAttribute(SharedMonsterAttributes.ARMOR).applyModifier(new AttributeModifier(ARMOR,"Overseer phase armor",10000,0));getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).applyModifier(new AttributeModifier(TOUGHNESS,"Overseer phase toughness",10000,0));}
    }
    private void start(Phase p){
        if(p.kind==1||p.kind==2)armor(true);
        if(p.kind==1)for(int i=0;i<p.count;i++){
            OverseerCrystal crystal=new OverseerCrystal(world);crystal.setOwner(this);crystal.setPosition(posX,posY,posZ);
            double yaw=rand.nextDouble()*Math.PI*2,pitch=(rand.nextDouble()-.5)*Math.PI/4,distance=7+rand.nextDouble()*3;
            crystal.move(MoverType.SELF,-Math.sin(yaw)*Math.cos(pitch)*distance,-Math.sin(pitch)*distance,Math.cos(yaw)*Math.cos(pitch)*distance);
            if(world.isBlockLoaded(crystal.getPosition())&&world.spawnEntity(crystal))crystals.add(crystal.getUniqueID());
        }
        if(p.kind==2)for(int i=0;i<p.count;i++){
            OverseerLaser laser=new OverseerLaser(world);laser.configure(this,p.count,i);laser.setPosition(posX,posY,posZ);if(world.spawnEntity(laser))lasers.add(laser.getUniqueID());
        }
        if(p.kind==3)for(int i=0;i<p.count;i++)Floater.generate(world,p.min+rand.nextInt(p.max-p.min+1),posX,posY,posZ,false);
    }
    private void end(Phase p){
        if(p.kind==1){for(UUID id:new ArrayList<>(crystals)){Entity e=((WorldServer)world).getEntityFromUuid(id);if(e instanceof OverseerCrystal&&!e.isDead){heal(200);e.setDead();}}crystals.clear();armor(false);}
        if(p.kind==2){for(UUID id:lasers){Entity e=((WorldServer)world).getEntityFromUuid(id);if(e instanceof OverseerLaser)((OverseerLaser)e).fade();}lasers.clear();armor(false);}
    }
    private void shoot(){
        EntityPlayer target=world.getNearestAttackablePlayer(posX,posY,posZ,80,80,null,p->p!=null&&!p.isSpectator()&&!p.capabilities.isCreativeMode);
        double x,y,z;
        if(target!=null){x=target.posX+rand.nextInt(7)-3-posX;y=target.posY+target.getEyeHeight()*.5+rand.nextInt(7)-3-(posY+getEyeHeight());z=target.posZ+rand.nextInt(7)-3-posZ;}
        else{x=rand.nextGaussian();y=rand.nextGaussian();z=rand.nextGaussian();}
        world.spawnEntity(new CrystalProjectile(world,this,x,y,z));
    }
    public void crystalBroken(UUID id){crystals.remove(id);}
    public boolean ownsCrystal(UUID id){return crystals.contains(id);}
    public boolean ownsLaser(UUID id){return lasers.contains(id);}
    @Override public boolean attackEntityFrom(DamageSource source,float amount){return invulnerableTicks()<=0&&super.attackEntityFrom(source,amount);}
    @Override public void setDead(){
        if(!world.isRemote){lockAltar(false);for(UUID id:new ArrayList<>(crystals)){Entity e=((WorldServer)world).getEntityFromUuid(id);if(e!=null)e.setDead();}for(UUID id:lasers){Entity e=((WorldServer)world).getEntityFromUuid(id);if(e instanceof OverseerLaser)((OverseerLaser)e).fade();}crystals.clear();lasers.clear();}
        super.setDead();
    }
    @Override public void travel(float x,float y,float z){}
    @Override public boolean canBePushed(){return false;}
    @Override public void applyEntityCollision(Entity entity){}
    @Override public void knockBack(Entity entity,float strength,double x,double z){}
    @Override public boolean isNonBoss(){return false;}
    @Override public Entity changeDimension(int dimension){return this;}
    @Override public Entity changeDimension(int dimension,net.minecraftforge.common.util.ITeleporter teleporter){return this;}
    @Override public float getEyeHeight(){return height*.5F;}
    @Override public void addTrackingPlayer(EntityPlayerMP p){super.addTrackingPlayer(p);boss.addPlayer(p);}
    @Override public void removeTrackingPlayer(EntityPlayerMP p){super.removeTrackingPlayer(p);boss.removePlayer(p);}
    @Override public void setCustomNameTag(String name){super.setCustomNameTag(name);if(boss!=null)boss.setName(getDisplayName());}
    @Override public void writeEntityToNBT(NBTTagCompound n){
        super.writeEntityToNBT(n);n.setInteger("invulnerable_ticks",invulnerableTicks());if(altar!=null)n.setLong("origin_position",altar.toLong());
        NBTTagList l=new NBTTagList();for(Phase p:phases)l.appendTag(p.write());n.setTag("phases",l);n.setTag("crystals",uuids(crystals));n.setTag("lasers",uuids(lasers));
    }
    @Override public void readEntityFromNBT(NBTTagCompound n){
        super.readEntityFromNBT(n);dataManager.set(INVULNERABLE,n.hasKey("invulnerable_ticks")?n.getInteger("invulnerable_ticks"):220);altar=n.hasKey("origin_position")?BlockPos.fromLong(n.getLong("origin_position")):null;
        dataManager.set(HAS_ALTAR,altar!=null);if(altar!=null)dataManager.set(ALTAR,altar);
        phases.clear();NBTTagList l=n.getTagList("phases",10);for(int i=0;i<l.tagCount();i++)phases.add(Phase.read(l.getCompoundTagAt(i)));readUuids(n.getTagList("crystals",8),crystals);readUuids(n.getTagList("lasers",8),lasers);
    }
    private static NBTTagList uuids(Set<UUID> ids){NBTTagList l=new NBTTagList();for(UUID id:ids)l.appendTag(new NBTTagString(id.toString()));return l;}
    private static void readUuids(NBTTagList l,Set<UUID> ids){ids.clear();for(int i=0;i<l.tagCount();i++)try{ids.add(UUID.fromString(l.getStringTagAt(i)));}catch(IllegalArgumentException ignored){}}
    private static final class Phase {
        final int kind,count,min,max;final float probability;int remaining;boolean started;
        Phase(int kind,int time,int count,int min,int max,float probability){this.kind=kind;remaining=time;this.count=count;this.min=min;this.max=max;this.probability=probability;}
        NBTTagCompound write(){NBTTagCompound n=new NBTTagCompound();n.setInteger("kind",kind);n.setInteger("remaining",remaining);n.setInteger("count",count);n.setInteger("min",min);n.setInteger("max",max);n.setFloat("probability",probability);n.setBoolean("started",started);return n;}
        static Phase read(NBTTagCompound n){Phase p=new Phase(n.getInteger("kind"),n.getInteger("remaining"),n.getInteger("count"),n.getInteger("min"),n.getInteger("max"),n.getFloat("probability"));p.started=n.getBoolean("started");return p;}
    }
}
