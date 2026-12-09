package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.storage.loot.LootContext;

public final class Amber extends LegacyBlocks.Stateful {
    public static final net.minecraft.block.properties.PropertyBool FOSSILIZED=net.minecraft.block.properties.PropertyBool.create("fossilized"),INTACT=net.minecraft.block.properties.PropertyBool.create("intact");
    @Override protected net.minecraft.block.state.BlockStateContainer createBlockState(){return new net.minecraft.block.state.BlockStateContainer(this,FOSSILIZED,INTACT);}
    Amber(JsonObject definition){super(definition,Material.GLASS);setDefaultState(with(with(getDefaultState(),"fossilized","false"),"intact","false"));setLightOpacity(0);}
    @Override public boolean hasTileEntity(IBlockState state){return true;}
    @Override public TileEntity createTileEntity(World world,IBlockState state){return new Contents();}
    @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.TRANSLUCENT;}
    @Override public boolean isOpaqueCube(IBlockState state){return false;}
    @Override public boolean isFullCube(IBlockState state){return true;}
    @Override public IBlockState getStateForPlacement(World world,BlockPos pos,EnumFacing face,float x,float y,float z,int meta,EntityLivingBase placer,EnumHand hand){return with(getDefaultState(),"fossilized",Boolean.toString(placer.getHeldItem(hand).getSubCompound("BlockEntityTag")!=null));}
    @Override public void onBlockPlacedBy(World world,BlockPos pos,IBlockState state,EntityLivingBase placer,ItemStack stack){
        TileEntity tile=world.getTileEntity(pos);if(tile instanceof Contents){NBTTagCompound tag=stack.getSubCompound("BlockEntityTag");if(tag!=null&&tag.hasKey("content",10))((Contents)tile).content=tag.getCompoundTag("content").copy();((Contents)tile).initialize();tile.markDirty();world.notifyBlockUpdate(pos,state,state,3);}
    }
    @Override public boolean removedByPlayer(IBlockState state,World world,BlockPos pos,EntityPlayer player,boolean willHarvest){
        if(!world.isRemote&&(player.capabilities.isCreativeMode||net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH,player.getHeldItemMainhand())>0)){
            Contents tile=(Contents)world.getTileEntity(pos);
            if(tile!=null){tile.initialize();tile.intact=true;}
        }
        return super.removedByPlayer(state,world,pos,player,willHarvest);
    }
    @Override public void harvestBlock(World world,EntityPlayer player,BlockPos pos,IBlockState state,TileEntity raw,ItemStack tool){
        if(!world.isRemote&&raw instanceof Contents&&net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH,tool)>0){
            Contents tile=(Contents)raw;ItemStack stack=new ItemStack(this);if(tile.content!=null){NBTTagCompound data=new NBTTagCompound(),block=new NBTTagCompound();block.setTag("content",tile.content.copy());data.setTag("BlockEntityTag",block);stack.setTagCompound(data);}spawnAsEntity(world,pos,stack);
        }
    }
    @Override public void breakBlock(World world,BlockPos pos,IBlockState state){
        TileEntity raw=world.getTileEntity(pos);
        if(!world.isRemote&&raw instanceof Contents){Contents tile=(Contents)raw;tile.initialize(state);if(!tile.intact&&tile.content!=null){
            if(tile.content.getString("type").equals("deeperdarker:item_stack"))spawnAsEntity(world,pos,new ItemStack(tile.content.getCompoundTag("stack")));
            else{Entity entity=EntityList.createEntityByIDFromName(new ResourceLocation(tile.content.getString("entity_type")),world);if(entity!=null){entity.setLocationAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);world.spawnEntity(entity);}}
            tile.content=null;
        }}
        super.breakBlock(world,pos,state);world.removeTileEntity(pos);
    }
    public static final class Contents extends TileEntity {
        public NBTTagCompound content;boolean intact;
        @Override public void onLoad(){initialize();}
        void initialize(){
            if(world!=null)initialize(world.getBlockState(pos));
        }
        void initialize(IBlockState state){
            if(world==null||world.isRemote||content!=null)return;
            if(!(state.getBlock() instanceof Amber)||state!=LegacyBlocks.Stateful.with(state,"fossilized","true"))return;
            Random random=new Random(pos.toLong());NBTTagCompound chosen=new NBTTagCompound();chosen.setFloat("rotation",random.nextFloat()*180);
            if(world.rand.nextInt(7)==0){chosen.setString("type","deeperdarker:entity");chosen.setString("entity_type","deeperdarker:sculk_leech");}
            else{
                List<ItemStack> loot=world.getLootTableManager().getLootTableFromLocation(Content.id("chests/crystallized_amber")).generateLootForPools(random,new LootContext.Builder((WorldServer)world).build());
                if(loot.isEmpty())return;chosen.setString("type","deeperdarker:item_stack");chosen.setTag("stack",loot.get(0).writeToNBT(new NBTTagCompound()));
            }
            content=chosen;markDirty();world.notifyBlockUpdate(pos,state,state,3);
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound n){super.writeToNBT(n);if(content!=null)n.setTag("content",content.copy());return n;}
        @Override public void readFromNBT(NBTTagCompound n){super.readFromNBT(n);content=n.hasKey("content",10)?n.getCompoundTag("content").copy():null;intact=false;}
        @Override public NBTTagCompound getUpdateTag(){return writeToNBT(new NBTTagCompound());}
        @Override public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket(){return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos,1,getUpdateTag());}
        @Override public void onDataPacket(net.minecraft.network.NetworkManager network,net.minecraft.network.play.server.SPacketUpdateTileEntity packet){readFromNBT(packet.getNbtCompound());}
    }
}
