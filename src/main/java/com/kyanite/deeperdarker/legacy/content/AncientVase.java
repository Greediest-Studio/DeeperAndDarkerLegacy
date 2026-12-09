package com.kyanite.deeperdarker.legacy.content;

import com.kyanite.deeperdarker.legacy.entity.*;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class AncientVase extends BlockFalling {
    public static final PropertyBool SAFE=PropertyBool.create("safe"),WATERLOGGED=PropertyBool.create("waterlogged");
    public AncientVase(){super(Material.ROCK);setDefaultState(blockState.getBaseState().withProperty(SAFE,false).withProperty(WATERLOGGED,false));}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,SAFE,WATERLOGGED);}
    @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(SAFE,(m&1)!=0).withProperty(WATERLOGGED,(m&2)!=0);}
    @Override public int getMetaFromState(IBlockState s){return(s.getValue(SAFE)?1:0)|(s.getValue(WATERLOGGED)?2:0);}
    @Override public int damageDropped(IBlockState state){return 0;}
    @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int meta,EntityLivingBase placer,EnumHand hand){return getDefaultState().withProperty(SAFE,true).withProperty(WATERLOGGED,w.getBlockState(p).getMaterial()==Material.WATER);}
    @Override public boolean isFullCube(IBlockState s){return false;}
    @Override public boolean isOpaqueCube(IBlockState s){return false;}
    @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(.125,0,.125,.875,1,.875);}
    @Override public void harvestBlock(World w,EntityPlayer player,BlockPos p,IBlockState s,TileEntity tile,ItemStack tool){
        if(!w.isRemote&&!s.getValue(SAFE)&&w.getDifficulty()!=EnumDifficulty.PEACEFUL&&EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH,tool)==0&&w.rand.nextFloat()<com.kyanite.deeperdarker.legacy.LegacyConfig.vaseSpawnChance){
            boolean leeches=w.rand.nextDouble()<com.kyanite.deeperdarker.legacy.LegacyConfig.vaseLeechChance;for(int i=0,n=leeches?1+w.rand.nextInt(3):1;i<n;i++){
                DadCreature mob=leeches?new SculkLeech(w):new Stalker(w);mob.setLocationAndAngles(p.getX()+w.rand.nextFloat(),p.getY()+.15,p.getZ()+w.rand.nextFloat(),w.rand.nextFloat()*360,0);w.spawnEntity(mob);
            }return;
        }
        super.harvestBlock(w,player,p,s,tile,tool);
    }
}
