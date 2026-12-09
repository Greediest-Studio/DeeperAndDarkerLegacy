package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Six directional weak points with the original summon/idle/slide/repair phase sequence. */
public final class OvercastVessel extends GolemBoss {
    private static final DataParameter<Integer> CRACKS=EntityDataManager.createKey(OvercastVessel.class,DataSerializers.VARINT);
    private static final DataParameter<Boolean> SLIDING=EntityDataManager.createKey(OvercastVessel.class,DataSerializers.BOOLEAN);
    private final Deque<Phase> phases=new ArrayDeque<>();
    private EnumFacing direction;
    private Vec3d destination;
    private double speed;
    private int moveWait;
    public OvercastVessel(World world){super(world);}
    @Override protected void entityInit(){super.entityInit();dataManager.register(CRACKS,0);dataManager.register(SLIDING,false);}
    @Override protected void applyEntityAttributes(){super.applyEntityAttributes();getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(1000);}
    @Override protected String slideSound(){return "entity.overcast_vessel.slide";}
    public boolean cracked(EnumFacing side){return (dataManager.get(CRACKS)&(1<<side.getIndex()))!=0;}
    public void crack(EnumFacing side){dataManager.set(CRACKS,dataManager.get(CRACKS)|(1<<side.getIndex()));SoundEvent s=Content.SOUNDS.get("entity.overcast_vessel.crack");if(s!=null)playSound(s,1,.9F+rand.nextFloat()*.2F);}
    public void repair(){dataManager.set(CRACKS,0);}
    @Override public void reset(){
        super.reset();phases.clear();direction=null;destination=null;speed=0;moveWait=0;dataManager.set(SLIDING,false);
        if(!world.isRemote)world.spawnEntity(new OvercastVesselItem(world,new ItemStack(Items.BRICK),this));
    }
    private void populate(){
        float hp=getHealth()/getMaxHealth();
        phases.add(Phase.items(hp>.8F?new String[]{"potty"}:hp>.5F?new String[]{"potty","pot","potter"}:new String[]{"potty","potty","pot","potter"}));
        phases.add(new Phase(0,hp>.8F?260:1200));phases.add(new Phase(1,hp>.5F?600:800));phases.add(new Phase(0,hp>.8F?140:hp>.5F?120:100));
        Phase repair=new Phase(2,0);ItemStack material=new ItemStack(Items.BRICK);
        if(hp<=.5F){
            List<Item> sherds=new ArrayList<>();
            for(Item item:net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValuesCollection())if(item.getRegistryName()!=null&&item.getRegistryName().getPath().endsWith("_pottery_sherd"))sherds.add(item);
            if(!sherds.isEmpty())material=new ItemStack(sherds.get(rand.nextInt(sherds.size())));
        }
        repair.items.add(material);phases.add(repair);
    }
    @Override protected void tickBoss(){
        if(phases.isEmpty())populate();Phase phase=phases.peek();
        if(!phase.started){
            phase.started=true;snap=phase.type!=1;dataManager.set(SLIDING,phase.type==1);
            if(phase.type==1){speed=0;moveWait=0;updateDestination();}
            if(phase.type==2)move(MoverType.SELF,0,-.5,0);
        }
        if(phase.type==0)phase.ticks--;
        else if(phase.type==1){phase.ticks--;slide();if(phases.peek()!=phase)return;}
        else if(phase.wait>0)phase.wait--;
        else if(!phase.items.isEmpty()){world.spawnEntity(new OvercastVesselItem(world,phase.items.removeFirst(),this));phase.wait=10;}
        if(phase.type==2?phase.items.isEmpty():phase.ticks<=0){phases.removeFirst();snap=true;dataManager.set(SLIDING,false);speed=0;}
    }
    private void updateDestination(){
        EntityLivingBase target=getAttackTarget();Vec3d position=target!=null?target.getPositionVector():origin==null?null:new Vec3d(origin).add(.5,0,.5);
        if(position==null){direction=null;return;}
        EnumFacing old=direction;direction=position.y-posY>.5?EnumFacing.UP:relativeSide(position,getEntityBoundingBox());
        float anger=direction==EnumFacing.UP?0:direction==EnumFacing.DOWN?.02F:.1F;
        destination=rand.nextFloat()<anger?null:position;
        if(old!=direction){speed=0;playSlide();}
    }
    private void slide(){
        if(direction==null)updateDestination();if(direction==null)return;
        if(moveWait>0){moveWait--;return;}
        speed+=.06;double sign=direction.getAxisDirection().getOffset();double delta=speed*sign;
        double before=coordinate(getPositionVector(),direction.getAxis());boolean overshot=false;
        if(destination!=null){double remaining=coordinate(destination,direction.getAxis())-before;if(remaining*sign<=speed){delta=remaining;overshot=true;}}
        double x=posX,y=posY,z=posZ;
        double dx=direction.getAxis()==EnumFacing.Axis.X?delta:0,dy=direction.getAxis()==EnumFacing.Axis.Y?delta:0,dz=direction.getAxis()==EnumFacing.Axis.Z?delta:0;
        // Never pull ungenerated chunks into a boss tick.
        AxisAlignedBB next=getEntityBoundingBox().offset(dx,dy,dz);
        if(!world.isAreaLoaded(new BlockPos(next.minX,next.minY,next.minZ),new BlockPos(next.maxX,next.maxY,next.maxZ))){reset();return;}
        move(MoverType.SELF,dx,dy,dz);
        boolean blocked=collidedHorizontally||collidedVertically||(x==posX&&y==posY&&z==posZ);
        if(overshot||blocked||(destination!=null&&(destination.y-posY>.5?EnumFacing.UP:relativeSide(destination,getEntityBoundingBox()))!=direction)){
            if(blocked&&destination==null&&!cracked(direction)){crack(direction);crack(direction.getOpposite());moveWait=60;}else moveWait=2;
            speed=0;updateDestination();
        }
        hurtPlayersInside(5);
    }
    private static double coordinate(Vec3d p,EnumFacing.Axis axis){return axis==EnumFacing.Axis.X?p.x:axis==EnumFacing.Axis.Y?p.y:p.z;}
    public static EnumFacing relativeSide(Vec3d p,AxisAlignedBB box){
        if(p.x>box.maxX)return EnumFacing.EAST;if(p.x<box.minX)return EnumFacing.WEST;
        if(p.z>box.maxZ)return EnumFacing.SOUTH;if(p.z<box.minZ)return EnumFacing.NORTH;
        return p.y>box.maxY?EnumFacing.UP:EnumFacing.DOWN;
    }
    @Override public boolean attackEntityFrom(DamageSource source,float amount){
        if(asleep())return super.attackEntityFrom(source,amount);
        if(!(source.getTrueSource() instanceof EntityPlayer)&&source!=DamageSource.OUT_OF_WORLD)return false;
        Vec3d location=source.getDamageLocation();if(location==null&&source.getTrueSource()!=null)location=source.getTrueSource().getPositionEyes(1);
        if(!source.canHarmInCreative()&&(location==null||!cracked(hitSide(location))))return false;
        return super.attackEntityFrom(source,amount);
    }
    private EnumFacing hitSide(Vec3d start){
        AxisAlignedBB box=getEntityBoundingBox();
        RayTraceResult hit=box.calculateIntercept(start,new Vec3d((box.minX+box.maxX)/2,(box.minY+box.maxY)/2,(box.minZ+box.maxZ)/2));
        return hit==null?relativeSide(start,getEntityBoundingBox()):hit.sideHit;
    }
    @Override public boolean canBeCollidedWith(){return !dataManager.get(SLIDING)&&!isDead;}
    @Override public void writeEntityToNBT(NBTTagCompound n){
        super.writeEntityToNBT(n);n.setInteger("cracks",dataManager.get(CRACKS));NBTTagList list=new NBTTagList();for(Phase phase:phases)list.appendTag(phase.write());n.setTag("phases",list);
        if(direction!=null)n.setInteger("slide_direction",direction.getIndex());
        if(destination!=null){n.setDouble("target_x",destination.x);n.setDouble("target_y",destination.y);n.setDouble("target_z",destination.z);}
        n.setDouble("slide_speed",speed);n.setInteger("slide_wait",moveWait);
    }
    @Override public void readEntityFromNBT(NBTTagCompound n){
        super.readEntityFromNBT(n);dataManager.set(CRACKS,n.getInteger("cracks")&63);phases.clear();NBTTagList list=n.getTagList("phases",10);for(int i=0;i<list.tagCount();i++)phases.add(Phase.read(list.getCompoundTagAt(i)));
        direction=n.hasKey("slide_direction")?EnumFacing.byIndex(n.getInteger("slide_direction")):null;destination=n.hasKey("target_x")?new Vec3d(n.getDouble("target_x"),n.getDouble("target_y"),n.getDouble("target_z")):null;
        speed=n.getDouble("slide_speed");moveWait=n.getInteger("slide_wait");dataManager.set(SLIDING,!phases.isEmpty()&&phases.peek().type==1);
    }
    private static final class Phase {
        final int type;int ticks,wait;boolean started;final Deque<ItemStack> items=new ArrayDeque<>();
        Phase(int type,int ticks){this.type=type;this.ticks=ticks;}
        static Phase items(String[] mobs){Phase p=new Phase(2,0);for(String mob:mobs)p.items.add(com.kyanite.deeperdarker.legacy.content.SpawnEgg.create(mob));return p;}
        NBTTagCompound write(){NBTTagCompound n=new NBTTagCompound();n.setInteger("type",type);n.setInteger("ticks",ticks);n.setInteger("wait",wait);n.setBoolean("started",started);NBTTagList l=new NBTTagList();for(ItemStack item:items)l.appendTag(item.writeToNBT(new NBTTagCompound()));n.setTag("items",l);return n;}
        static Phase read(NBTTagCompound n){Phase p=new Phase(n.getInteger("type"),n.getInteger("ticks"));p.wait=n.getInteger("wait");p.started=n.getBoolean("started");NBTTagList l=n.getTagList("items",10);for(int i=0;i<l.tagCount();i++)p.items.add(new ItemStack(l.getCompoundTagAt(i)));return p;}
    }
}
