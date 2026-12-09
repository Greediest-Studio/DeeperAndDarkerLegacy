package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.*;
import sculk.core.world.SculkHeight;

public final class MazeBlocks {
    private MazeBlocks(){}
    private static final ThreadLocal<Boolean> BREAKING=ThreadLocal.withInitial(()->false);
    private static void linked(World world,BlockPos first,Block block,boolean fragile){
        if(world.isRemote||BREAKING.get())return;
        BREAKING.set(true);
        try{
            Queue<BlockPos> pending=new ArrayDeque<>();Set<BlockPos> visited=new HashSet<>();pending.add(first);visited.add(first);
            while(!pending.isEmpty()){BlockPos current=pending.remove();for(EnumFacing face:EnumFacing.values()){
                BlockPos next=current.offset(face);
                if(!world.isBlockLoaded(next)||!visited.add(next)||world.getBlockState(next).getBlock()!=block)continue;
                // The original crack propagates through the 10% that remain too.
                pending.add(next);if(!fragile||world.rand.nextFloat()<.9F)world.destroyBlock(next,false);
            }}
        }finally{BREAKING.set(false);}
    }
    public static final class Lock extends Block {
        private final boolean large;
        Lock(JsonObject definition){super(Material.ROCK);large=definition.get("id").getAsString().equals("gloomslate_lock");}
        @Override public boolean onBlockActivated(World world,BlockPos pos,IBlockState state,EntityPlayer player,EnumHand hand,EnumFacing side,float x,float y,float z){
            ItemStack key=player.getHeldItem(hand);String type=large?"large":"small";
            if(!LegacyRecipes.isInTag(key,"deeperdarker:unlocks_"+type+"_lock")){
                if(LegacyRecipes.isInTag(key,"deeperdarker:unlocks_"+(large?"small":"large")+"_lock")){
                    if(!world.isRemote)player.sendStatusMessage(new TextComponentTranslation("deeperdarker.key_type.too_"+(large?"small":"large")),true);return true;
                }
                return false;
            }
            if(!world.isRemote&&player.canPlayerEdit(pos,side,key)){world.destroyBlock(pos,false);linked(world,pos,this,false);}return true;
        }
    }
    public static final class Fragile extends Block {
        Fragile(){super(Material.ROCK);}
        @Override public void onPlayerDestroy(World world,BlockPos pos,IBlockState state){linked(world,pos,this,true);}
        @Override public void onExplosionDestroy(World world,BlockPos pos,Explosion explosion){linked(world,pos,this,true);}
    }
    public static final class Statue extends LegacyBlocks.Stateful {
        public static final net.minecraft.block.properties.PropertyBool ENABLED=net.minecraft.block.properties.PropertyBool.create("enabled");
        public static final net.minecraft.block.properties.PropertyEnum<net.minecraft.block.BlockDoublePlant.EnumBlockHalf> HALF=
                net.minecraft.block.properties.PropertyEnum.create("half",net.minecraft.block.BlockDoublePlant.EnumBlockHalf.class);
        Statue(JsonObject definition){super(definition,Material.ROCK);setDefaultState(getDefaultState().withProperty(ENABLED,true));}
        // Model variants omit ENABLED because it does not change the mesh.
        // Gameplay states must still declare it independently of those variants.
        @Override protected net.minecraft.block.state.BlockStateContainer createBlockState(){return new net.minecraft.block.state.BlockStateContainer(this,HALF,ENABLED);}
        private boolean upper(IBlockState s){return s.getValue(HALF)==net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER;}
        // Preserve old saves: metadata 0/1 are enabled lower/upper halves.
        @Override public IBlockState getStateFromMeta(int meta){return getDefaultState().withProperty(HALF,(meta&1)==0?net.minecraft.block.BlockDoublePlant.EnumBlockHalf.LOWER:net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER).withProperty(ENABLED,(meta&2)==0);}
        @Override public int getMetaFromState(IBlockState state){return (upper(state)?1:0)|(state.getValue(ENABLED)?0:2);}
        @Override public boolean hasTileEntity(IBlockState state){return !upper(state);}
        @Override public TileEntity createTileEntity(World world,IBlockState state){return new Destination();}
        @Override public boolean canPlaceBlockAt(World world,BlockPos pos){return pos.getY()<xy177.farmersfuturedelight.core.FFDHeightHooks.maxYExclusive(world)-1&&super.canPlaceBlockAt(world,pos)&&world.getBlockState(pos.up()).getBlock().isReplaceable(world,pos.up());}
        @Override public void onBlockPlacedBy(World world,BlockPos pos,IBlockState state,EntityLivingBase entity,ItemStack stack){world.setBlockState(pos.up(),with(state,"half","upper"),3);}
        @Override public void neighborChanged(IBlockState state,World world,BlockPos pos,Block block,BlockPos from){
            BlockPos other=upper(state)?pos.down():pos.up();
            IBlockState counterpart=world.getBlockState(other);
            if(counterpart.getBlock()!=this||upper(counterpart)==upper(state))world.setBlockToAir(pos);
            else if(from.equals(other)&&!state.getValue(ENABLED).equals(counterpart.getValue(ENABLED)))
                world.setBlockState(pos,state.withProperty(ENABLED,counterpart.getValue(ENABLED)),3);
        }
        @Override public boolean isOpaqueCube(IBlockState state){return false;}
        @Override public boolean isFullCube(IBlockState state){return false;}
        @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return upper(state)?new AxisAlignedBB(.25,0,.25,.75,.5,.75):FULL_BLOCK_AABB;}
        @Override public boolean onBlockActivated(World world,BlockPos pos,IBlockState state,EntityPlayer player,EnumHand hand,EnumFacing face,float x,float y,float z){
            if(!state.getValue(ENABLED))return false;
            TileEntity tile=world.getTileEntity(upper(state)?pos.down():pos);
            if(!(tile instanceof Destination)||((Destination)tile).target==null)return false;
            if(!world.isRemote){BlockPos target=((Destination)tile).target;player.setPositionAndUpdate(target.getX()+.5,target.getY(),target.getZ()+.5);player.fallDistance=0;world.playSound(null,target,net.minecraft.init.SoundEvents.ENTITY_ENDERMEN_TELEPORT,SoundCategory.PLAYERS,1,1);}return true;
        }
        @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void randomDisplayTick(IBlockState state,World world,BlockPos pos,Random random){
            if(!state.getValue(ENABLED))return;
            for(int i=0;i<2;i++){double a=random.nextDouble()*Math.PI*2,r=.25+random.nextDouble()*.25;world.spawnParticle(EnumParticleTypes.PORTAL,pos.getX()+.5+Math.sin(a)*r,pos.getY(),pos.getZ()+.5+Math.cos(a)*r,Math.sin(a)*r,0,Math.cos(a)*r);}
        }
    }
    public static final class Destination extends TileEntity {
        public BlockPos target;
        @Override public void readFromNBT(NBTTagCompound n){super.readFromNBT(n);target=null;if(n.hasKey("teleport_pos",10)){NBTTagCompound p=n.getCompoundTag("teleport_pos");target=new BlockPos(p.getInteger("x"),p.getInteger("y"),p.getInteger("z"));}}
        @Override public NBTTagCompound writeToNBT(NBTTagCompound n){super.writeToNBT(n);if(target!=null){NBTTagCompound p=new NBTTagCompound();p.setInteger("x",target.getX());p.setInteger("y",target.getY());p.setInteger("z",target.getZ());n.setTag("teleport_pos",p);}return n;}
    }
}
