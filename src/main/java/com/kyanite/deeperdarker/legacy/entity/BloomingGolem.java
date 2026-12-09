package com.kyanite.deeperdarker.legacy.entity;

import com.kyanite.deeperdarker.legacy.content.Content;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Source maze movement: 3-block steps, no revisits, toxic trail, speed increases with damage. */
public final class BloomingGolem extends GolemBoss {
    private int moveTimer=50;
    private final Set<BlockPos> visited=new HashSet<>();
    public BloomingGolem(World world){super(world);noClip=true;}
    public int moveSpeed(){return (int)Math.pow(5,1-getHealth()/getMaxHealth());}
    @Override protected String slideSound(){return "entity.blooming_golem.slide";}
    @Override public void reset(){super.reset();moveTimer=50;visited.clear();}
    @Override protected void tickBoss(){
        visited.add(getPosition());
        moveTimer-=moveSpeed();
        if(moveTimer<=0){
            moveTimer=50;AxisAlignedBB previous=getEntityBoundingBox().shrink(1e-7);boolean found=false;
            List<EnumFacing> directions=new ArrayList<>(Arrays.asList(EnumFacing.HORIZONTALS));Collections.shuffle(directions,rand);directions.add(EnumFacing.DOWN);directions.add(EnumFacing.UP);
            for(EnumFacing direction:directions){
                int dx=direction.getXOffset()*3,dy=direction.getYOffset()*3,dz=direction.getZOffset()*3;
                if(visited.contains(getPosition().add(dx,dy,dz)))continue;
                AxisAlignedBB next=previous.offset(dx,dy,dz);boolean free=true;
                for(BlockPos p:positions(next))if(!world.isBlockLoaded(p)||!passable(p)){free=false;break;}
                if(!free)continue;
                setPositionAndUpdate(posX+dx,posY+dy,posZ+dz);playSlide();
                if(net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world,this))for(BlockPos p:positions(next))if(destroyable(p))world.destroyBlock(p,true);
                found=true;break;
            }
            if(!found){reset();return;}
            if(net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world,this))for(BlockPos p:positions(previous)){
                IBlockState s=world.getBlockState(p);
                if(s.getBlock().isAir(s,world,p)||s.getBlock().isReplaceable(world,p))world.setBlockState(p,Content.block("toxic_air").getDefaultState(),2);
            }
        }
        hurtPlayersInside(1.5);
    }
    private Iterable<BlockPos> positions(AxisAlignedBB box){return BlockPos.getAllInBox(new BlockPos(box.minX,box.minY,box.minZ),new BlockPos(box.maxX,box.maxY,box.maxZ));}
    private boolean passable(BlockPos p){IBlockState s=world.getBlockState(p);Block b=s.getBlock();return b.isAir(s,world,p)||destroyable(p)||b==Content.block("toxic_air")||b==Content.block("return_statue");}
    private boolean destroyable(BlockPos p){IBlockState s=world.getBlockState(p);Block b=s.getBlock();return !b.isAir(s,world,p)&&(b.isReplaceable(world,p)||b==Content.block("sculk_grime_glass")||b==Content.block("fragile_sculk_grime_bricks"));}
    @Override public void writeEntityToNBT(NBTTagCompound n){super.writeEntityToNBT(n);n.setInteger("move_timer",moveTimer);NBTTagList list=new NBTTagList();for(BlockPos p:visited)list.appendTag(new NBTTagLong(p.toLong()));n.setTag("visited_positions",list);}
    @Override public void readEntityFromNBT(NBTTagCompound n){super.readEntityFromNBT(n);moveTimer=n.hasKey("move_timer")?n.getInteger("move_timer"):50;visited.clear();NBTTagList list=n.getTagList("visited_positions",4);for(int i=0;i<list.tagCount();i++)visited.add(BlockPos.fromLong(((NBTTagLong)list.get(i)).getLong()));}
}
