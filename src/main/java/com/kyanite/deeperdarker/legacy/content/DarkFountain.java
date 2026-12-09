package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import sculk.core.world.CoreWorldData;

/** Source fountain timing, occlusion and damage, using the world's actual height. */
public final class DarkFountain extends Block {
    public static final PropertyBool HAS_BEAM=PropertyBool.create("has_beam");
    private static final DamageSource DAMAGE=new DamageSource("deeperdarker.dark_fountain");
    private static final AxisAlignedBB COLUMN=new AxisAlignedBB(7/16D,0,7/16D,9/16D,1,9/16D);
    private static Set<String> passThrough,blockedFluids;
    DarkFountain(){super(Material.ROCK);setDefaultState(blockState.getBaseState().withProperty(HAS_BEAM,false));}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,HAS_BEAM);}
    @Override public IBlockState getStateFromMeta(int meta){return getDefaultState().withProperty(HAS_BEAM,(meta&1)!=0);}
    @Override public int getMetaFromState(IBlockState state){return state.getValue(HAS_BEAM)?1:0;}
    @Override public boolean hasTileEntity(IBlockState state){return true;}
    @Override public TileEntity createTileEntity(World world,IBlockState state){return new Fountain();}
    @Override public void breakBlock(World world,BlockPos pos,IBlockState state){super.breakBlock(world,pos,state);world.removeTileEntity(pos);}

    static boolean passes(World world,BlockPos pos,IBlockState state){
        if(passThrough==null){passThrough=tag("blocks","deeperdarker:dark_fountain_beam_passthrough",new HashSet<>());blockedFluids=tag("fluids","deeperdarker:blocks_dark_fountain_beam",new HashSet<>());}
        String id=String.valueOf(state.getBlock().getRegistryName());
        if(passThrough.contains(id))return true;
        if(state.getBlock().isAir(state,world,pos))return true;
        if(state.isOpaqueCube())return false;
        if(state.getMaterial().isLiquid()){
            String fluid=state.getMaterial()==Material.WATER?"minecraft:water":state.getMaterial()==Material.LAVA?"minecraft:lava":id;
            return !blockedFluids.contains(fluid)&&!blockedFluids.contains(id);
        }
        // A plant's visible shape may stop a beam even without entity collision.
        AxisAlignedBB shape=state.getBoundingBox(world,pos);
        return shape==null||!shape.intersects(COLUMN);
    }
    private static Set<String> tag(String kind,String name,Set<String> active){
        Set<String> result=new HashSet<>();if(!active.add(name))return result;
        ResourceLocation id=new ResourceLocation(name);JsonObject data=SourceData.DATA.getAsJsonObject(id.getNamespace()+"/tags/"+kind+"/"+id.getPath()+".json");
        if(data!=null)for(JsonElement value:data.getAsJsonArray("values")){
            String member=value.isJsonObject()?value.getAsJsonObject().get("id").getAsString():value.getAsString();
            if(member.startsWith("#"))result.addAll(tag(kind,member.substring(1),active));else result.add(member);
        }
        active.remove(name);return result;
    }

    public static final class Fountain extends TileEntity implements ITickable {
        private int ticks,previousTicks,up,down;
        public int ticks(){return ticks;}
        public int previousTicks(){return previousTicks;}
        public int up(){return up;}
        public int down(){return down;}
        public AxisAlignedBB beam(){return new AxisAlignedBB(pos.getX(),pos.getY()-down,pos.getZ(),pos.getX()+1,pos.getY()+up+1,pos.getZ()+1);}
        @Override public void update(){
            if(world==null)return;previousTicks=ticks;
            if(world.isRemote){if(ticks>0)ticks--;return;}
            IBlockState state=world.getBlockState(pos);if(!(state.getBlock() instanceof DarkFountain))return;
            boolean started=false;
            if(ticks==0){
                if(world.rand.nextFloat()>=.01F){if(state.getValue(HAS_BEAM)){world.setBlockState(pos,state.withProperty(HAS_BEAM,false),3);sync();}return;}
                ticks=50+world.rand.nextInt(30);previousTicks=ticks;started=true;
                world.setBlockState(pos,state.withProperty(HAS_BEAM,true),3);
            }else ticks--;
            int oldUp=up,oldDown=down;
            up=scan(1);down=scan(-1);markDirty();
            if(started||up!=oldUp||down!=oldDown)sync();
            // Snapshot before callbacks: damage handlers may mutate the world's entity list.
            for(Entity entity:new ArrayList<>(world.getEntitiesWithinAABBExcludingEntity(null,beam()))){
                if(!entity.attackEntityFrom(DAMAGE,3))continue;
                float yaw=world.rand.nextFloat()*(float)(Math.PI*2);double lateral=Math.cos(Math.PI/8)*1.5;
                entity.motionX=Math.sin(yaw)*lateral;entity.motionY=Math.sin(Math.PI/8)*1.5;entity.motionZ=Math.cos(yaw)*lateral;entity.velocityChanged=true;
            }
        }
        private int scan(int direction){
            int count=0,min=CoreWorldData.minY(world),max=CoreWorldData.maxY(world);
            BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos(pos);
            for(int y=pos.getY()+direction;y>=min&&y<max;y+=direction){
                cursor.setY(y);
                if(!world.isBlockLoaded(cursor,false)||!passes(world,cursor,world.getBlockState(cursor)))break;
                count++;
            }
            return count;
        }
        private void sync(){markDirty();IBlockState state=world.getBlockState(pos);world.notifyBlockUpdate(pos,state,state,3);}
        @Override public boolean shouldRefresh(World world,BlockPos pos,IBlockState oldState,IBlockState newState){return oldState.getBlock()!=newState.getBlock();}
        @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){
            super.writeToNBT(tag);tag.setInteger("fountain_ticks_left",ticks);tag.setInteger("beam_blocks_up",up);tag.setInteger("beam_blocks_down",down);return tag;
        }
        @Override public void readFromNBT(NBTTagCompound tag){
            super.readFromNBT(tag);ticks=MathHelper.clamp(tag.getInteger("fountain_ticks_left"),0,80);previousTicks=ticks;
            up=MathHelper.clamp(tag.getInteger("beam_blocks_up"),0,384);down=MathHelper.clamp(tag.getInteger("beam_blocks_down"),0,384);
        }
        @Override public NBTTagCompound getUpdateTag(){return writeToNBT(new NBTTagCompound());}
        @Override public SPacketUpdateTileEntity getUpdatePacket(){return new SPacketUpdateTileEntity(pos,0,getUpdateTag());}
        @Override public void onDataPacket(NetworkManager network,SPacketUpdateTileEntity packet){readFromNBT(packet.getNbtCompound());}
        @Override public AxisAlignedBB getRenderBoundingBox(){return beam().grow(.3,0,.3);}
    }
}
