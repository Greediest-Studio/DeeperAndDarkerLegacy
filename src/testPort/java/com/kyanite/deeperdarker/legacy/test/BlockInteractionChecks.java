package com.kyanite.deeperdarker.legacy.test;

import com.kyanite.deeperdarker.legacy.LegacyConfig;
import com.kyanite.deeperdarker.legacy.content.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.*;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.event.entity.player.UseHoeEvent;
import sculk.core.world.SculkHeight;

/** Exercise actual placement, removal, event dispatch and persistent inventories. */
final class BlockInteractionChecks {
    static void run(WorldServer world,BiConsumer<Boolean,String> check) {
        net.minecraft.world.IBlockAccess unreadable=(net.minecraft.world.IBlockAccess)java.lang.reflect.Proxy.newProxyInstance(
                BlockInteractionChecks.class.getClassLoader(),new Class[]{net.minecraft.world.IBlockAccess.class},
                (proxy,method,args)->{throw new AssertionError("Lighting queried unpublished chunk through "+method.getName());});
        Acid acid=(Acid)Content.block("acid");
        for(int level=0;level<4;level++){
            IBlockState state=acid.getDefaultState().withProperty(Acid.LEVEL,level);
            check.accept(state.getLightValue(unreadable,new BlockPos(-1072,SculkHeight.minY()+32,-3312))==(int)((4-level)/4F*15),
                    "acid light uses supplied fluid state without recursive world access");
        }
        FakePlayer player=FakePlayerFactory.get(world,new GameProfile(UUID.fromString("e723968a-6017-4706-8334-f2bf6a04c0b8"),"DADL Blocks"));
        player.capabilities.isCreativeMode=false;
        BlockPos pos=new BlockPos(6,SculkHeight.minY()+24,6);
        for(BlockPos p:BlockPos.getAllInBox(pos.add(-2,-1,-2),pos.add(2,3,2)))world.setBlockState(p,Blocks.AIR.getDefaultState(),2);
        checkAmber(world,player,pos,check);
        checkChest(world,player,pos,check);
        checkFarming(world,player,pos,check);
        checkFlamesAndLamp(world,player,pos,check);
        checkFountain(world,pos,check);
        checkUtilities(world,player,pos,check);
    }
    private static void checkAmber(WorldServer world,FakePlayer player,BlockPos pos,BiConsumer<Boolean,String> check) {
        Block amber=Content.block("crystallized_amber");
        ItemStack specimen=new ItemStack(Items.DIAMOND,3);specimen.setStackDisplayName("Amber specimen");
        NBTTagCompound content=new NBTTagCompound();content.setString("type","deeperdarker:item_stack");content.setTag("stack",specimen.writeToNBT(new NBTTagCompound()));
        ItemStack block=new ItemStack(amber);block.getOrCreateSubCompound("BlockEntityTag").setTag("content",content);
        player.setHeldItem(EnumHand.MAIN_HAND,block);
        IBlockState state=amber.getStateForPlacement(world,pos,EnumFacing.UP,0,0,0,0,player,EnumHand.MAIN_HAND);
        world.setBlockState(pos,state,3);amber.onBlockPlacedBy(world,pos,state,player,block);
        Amber.Contents tile=(Amber.Contents)world.getTileEntity(pos);
        Amber.Contents restored=new Amber.Contents();restored.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
        check.accept(restored.content.equals(content),"amber placement and save retain item name and count");
        world.setBlockToAir(pos);
        java.util.List<EntityItem> drops=world.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(pos).grow(1));
        check.accept(drops.size()==1&&ItemStack.areItemStacksEqual(drops.get(0).getItem(),specimen),"breaking amber releases exactly its saved contents");
        for(EntityItem drop:drops)drop.setDead();

        world.setBlockState(pos,state,3);amber.onBlockPlacedBy(world,pos,state,player,block);
        tile=(Amber.Contents)world.getTileEntity(pos);
        ItemStack silk=new ItemStack(Items.DIAMOND_PICKAXE);silk.addEnchantment(Enchantments.SILK_TOUCH,1);player.setHeldItem(EnumHand.MAIN_HAND,silk);
        amber.removedByPlayer(state,world,pos,player,true);amber.harvestBlock(world,player,pos,state,tile,silk);
        drops=world.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(pos).grow(1));
        drops.removeIf(entity->entity.isDead);
        check.accept(drops.size()==1&&drops.get(0).getItem().getItem()==net.minecraft.item.Item.getItemFromBlock(amber),"silk touch drops amber instead of releasing contents");
        check.accept(drops.get(0).getItem().getSubCompound("BlockEntityTag").getCompoundTag("content").equals(content),"silk touch retains amber contents");
        for(EntityItem drop:drops)drop.setDead();
    }
    private static void checkChest(WorldServer world,FakePlayer player,BlockPos pos,BiConsumer<Boolean,String> check) {
        DeadMansChest.Saved saved=DeadMansChest.Saved.get(world);saved.readFromNBT(new NBTTagCompound());
        ItemStack lost=new ItemStack(Items.DIAMOND_SWORD);lost.setStackDisplayName("Lost sword");lost.setItemDamage(31);
        EntityItem expired=new EntityItem(world,pos.getX(),pos.getY(),pos.getZ(),lost.copy());
        MinecraftForge.EVENT_BUS.post(new ItemExpireEvent(expired,0));
        NBTTagCompound persisted=saved.writeToNBT(new NBTTagCompound());
        check.accept(persisted.getTagList("stacks",10).tagCount()==1,"item expiration enters lost item pool");
        saved.readFromNBT(persisted);
        world.setBlockState(pos,Content.block("dead_mans_chest").getDefaultState(),3);
        DeadMansChest.Storage chest=(DeadMansChest.Storage)world.getTileEntity(pos);
        NBTTagCompound fresh=chest.writeToNBT(new NBTTagCompound());fresh.setBoolean("has_been_opened",false);chest.readFromNBT(fresh);
        chest.fillWithLoot(player);
        int count=0;
        for(int i=0;i<chest.getSizeInventory();i++)if(!chest.getStackInSlot(i).isEmpty()) {
            ItemStack recovered=chest.getStackInSlot(i);count+=recovered.getCount();
            check.accept(recovered.getDisplayName().equals("Lost sword")&&recovered.getItemDamage()==31,"recovered item retains name and durability");
        }
        check.accept(count==1&&saved.writeToNBT(new NBTTagCompound()).getTagList("stacks",10).tagCount()==0,"chest consumes recovered item once");
        chest.fillWithLoot(player);
        check.accept(chest.writeToNBT(new NBTTagCompound()).getBoolean("has_been_opened"),"chest stays opened after repeated access");
        chest.clear();world.setBlockToAir(pos);
    }
    private static void checkFarming(WorldServer world,FakePlayer player,BlockPos pos,BiConsumer<Boolean,String> check) {
        world.setBlockState(pos,Content.block("echo_soil").getDefaultState(),3);world.setBlockToAir(pos.up());
        UseHoeEvent till=new UseHoeEvent(player,new ItemStack(Items.IRON_HOE),world,pos);
        MinecraftForge.EVENT_BUS.post(till);
        check.accept(world.getBlockState(pos).getBlock()==Content.block("echo_farmland"),"hoe turns echo soil into farmland");
        ItemStack sprout=new ItemStack(Content.item("sculk_berry_sprout"),2);player.setHeldItem(EnumHand.MAIN_HAND,sprout);
        EnumActionResult planted=sprout.getItem().onItemUse(player,world,pos,EnumHand.MAIN_HAND,EnumFacing.UP,.5F,1,.5F);
        check.accept(planted==EnumActionResult.SUCCESS&&sprout.getCount()==1,"berry sprout plants and consumes one seed");
        FarmingBlocks.Berry berry=(FarmingBlocks.Berry)Content.block("sculk_berry");
        check.accept(world.getBlockState(pos.up()).getBlock()==berry&&berry.canBlockStay(world,pos.up(),world.getBlockState(pos.up())),"berry survives on echo farmland underground");
        net.minecraft.util.NonNullList<ItemStack> drops=net.minecraft.util.NonNullList.create();
        berry.getDrops(drops,world,pos.up(),berry.getStateFromMeta(2),0);
        check.accept(drops.stream().anyMatch(s->s.getItem()==Content.item("sculk_berry")),"mature berry drops edible crop");
        world.setBlockToAir(pos.up());
        Block geyser=Content.block("gloomy_geyser");world.setBlockState(pos,geyser.getDefaultState(),3);player.motionY=0;
        geyser.onEntityWalk(world,pos,player);
        check.accept(player.motionY==LegacyConfig.geyserVelocity&&player.velocityChanged,"geyser applies configured launch velocity");
        net.minecraft.entity.item.EntityXPOrb xp=new net.minecraft.entity.item.EntityXPOrb(world);xp.motionY=0;geyser.onEntityWalk(world,pos,xp);
        check.accept(xp.motionY==0,"geyser leaves XP orbs alone");world.setBlockToAir(pos);
    }
    private static void checkFlamesAndLamp(WorldServer world,FakePlayer player,BlockPos pos,BiConsumer<Boolean,String> check) {
        for(String kind:new String[]{"patience","fortitude","corruption","purity","virtue"}){
            Block fire=Content.block(kind+"_soul_fire");
            world.setBlockState(pos.down(),Blocks.STONE.getDefaultState(),3);
            player.setHeldItem(EnumHand.MAIN_HAND,new ItemStack(Content.item(kind+"_soul"),2));
            ItemStack held=player.getHeldItemMainhand();
            check.accept(held.getItem().onItemUse(player,world,pos.down(),EnumHand.MAIN_HAND,EnumFacing.UP,.5F,1,.5F)==EnumActionResult.SUCCESS,"place "+kind+" soul on solid support");
            check.accept(world.getBlockState(pos).getBlock()==fire&&held.getCount()==1,"soul item places its flame and consumes one");
            net.minecraft.entity.passive.EntityPig pig=new net.minecraft.entity.passive.EntityPig(world);float health=pig.getHealth();
            fire.onEntityCollision(world,pos,world.getBlockState(pos),pig);
            check.accept(pig.getHealth()==health&&!pig.isBurning(),"soul flame neither hurts nor ignites entities");
            check.accept(fire.getItem(world,pos,world.getBlockState(pos)).getItem()==Content.item(kind+"_soul"),"pick block returns soul item");
            world.setBlockToAir(pos.down());
            check.accept(world.isAirBlock(pos),"unsupported soul flame is removed");
            java.util.List<EntityItem> drops=world.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(pos).grow(1),e->!e.isDead&&e.getItem().getItem()==Content.item(kind+"_soul"));
            check.accept(drops.size()==1&&drops.get(0).getItem().getCount()==1,"unsupported flame returns exactly one soul");
            drops.forEach(EntityItem::setDead);
            check.accept(!fire.canPlaceBlockAt(world,pos),"soul cannot be placed without support");
        }
        Block lamp=Content.block("sculk_lamp");world.setBlockState(pos,lamp.getDefaultState(),3);
        check.accept(lamp.getLightValue(world.getBlockState(pos))==15,"sculk lamp is lit without redstone");
        world.setBlockState(pos.east(),Blocks.REDSTONE_BLOCK.getDefaultState(),3);world.setBlockToAir(pos.east());
        check.accept(lamp.getLightValue(world.getBlockState(pos))==15,"redstone changes do not switch off sculk lamp");
        IBlockState dark=LegacyBlocks.Stateful.with(lamp.getDefaultState(),"lit","false");world.setBlockState(pos,dark,3);
        lamp.neighborChanged(dark,world,pos,Blocks.STONE,pos.down());
        check.accept(lamp.getLightValue(world.getBlockState(pos))==0,"explicit unlit structure state is retained");world.setBlockToAir(pos);
    }
    private static void checkFountain(WorldServer world,BlockPos pos,BiConsumer<Boolean,String> check) {
        for(int dy=-4;dy<=5;dy++)world.setBlockState(pos.up(dy),dy==-4||dy==5?Blocks.STONE.getDefaultState():Blocks.AIR.getDefaultState(),2);
        Block fountain=Content.block("dark_fountain");world.setBlockState(pos,fountain.getDefaultState().withProperty(DarkFountain.HAS_BEAM,true),3);
        DarkFountain.Fountain tile=(DarkFountain.Fountain)world.getTileEntity(pos);
        NBTTagCompound saved=tile.writeToNBT(new NBTTagCompound());saved.setInteger("fountain_ticks_left",20);tile.readFromNBT(saved);
        net.minecraft.entity.passive.EntityPig pig=new net.minecraft.entity.passive.EntityPig(world);pig.setPosition(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);world.spawnEntity(pig);
        float health=pig.getHealth();int loaded=world.getChunkProvider().getLoadedChunkCount();tile.update();
        check.accept(tile.ticks()==19&&tile.up()==4&&tile.down()==3,"fountain counts down and stops at solid blocks in both directions");
        check.accept(pig.getHealth()==health-3&&pig.motionY>0&&pig.velocityChanged,"fountain beam deals three damage and synchronizes launch");
        check.accept(world.getChunkProvider().getLoadedChunkCount()==loaded,"fountain beam never loads adjacent chunks");
        pig.setDead();
        world.setBlockState(pos.up(2),Blocks.STONE.getDefaultState(),3);tile.update();
        check.accept(tile.up()==1&&tile.beam().maxY==pos.getY()+2,"new obstruction truncates damage and visual beam");
        world.setBlockToAir(pos.up(2));tile.update();check.accept(tile.up()==4,"removing obstruction restores beam");
        DarkFountain.Fountain restored=new DarkFountain.Fountain();restored.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
        check.accept(restored.ticks()==tile.ticks()&&restored.up()==4&&restored.down()==3,"fountain state survives save and reload");
        DarkFountain.Fountain client=new DarkFountain.Fountain();client.readFromNBT(tile.getUpdateTag());
        check.accept(client.ticks()==tile.ticks()&&client.up()==tile.up(),"fountain client update includes beam timer and extents");
        saved=tile.writeToNBT(new NBTTagCompound());saved.setInteger("fountain_ticks_left",1);tile.readFromNBT(saved);tile.update();
        world.rand.setSeed(1);tile.update();
        check.accept(!world.getBlockState(pos).getValue(DarkFountain.HAS_BEAM)&&world.getTileEntity(pos)==tile,"fountain ends without replacing its tile entity");
        // Clear the entire column so either height mode must terminate at its actual build bounds.
        int min=SculkHeight.minY(),max=SculkHeight.maxYExclusive();
        IBlockState[] column=new IBlockState[max-min];
        for(int y=min;y<max;y++)column[y-min]=world.getBlockState(new BlockPos(pos.getX(),y,pos.getZ()));
        for(int y=min;y<max;y++)if(y!=pos.getY())world.setBlockState(new BlockPos(pos.getX(),y,pos.getZ()),Blocks.AIR.getDefaultState(),2);
        saved=tile.writeToNBT(new NBTTagCompound());saved.setInteger("fountain_ticks_left",20);tile.readFromNBT(saved);tile.update();
        check.accept(tile.down()==pos.getY()-min&&tile.up()==max-pos.getY()-1,"fountain scan obeys configured min/max height");
        for(int y=min;y<max;y++)if(y!=pos.getY())world.setBlockState(new BlockPos(pos.getX(),y,pos.getZ()),column[y-min],2);
        for(int dy=-4;dy<=5;dy++)world.setBlockToAir(pos.up(dy));
    }
    private static void checkUtilities(WorldServer world,FakePlayer player,BlockPos pos,BiConsumer<Boolean,String> check) {
        player.setPosition(pos.getX()+3,pos.getY(),pos.getZ()+3);
        world.setBlockState(pos,Blocks.STONE.getDefaultState(),3);
        for(EnumFacing face:new EnumFacing[]{EnumFacing.UP,EnumFacing.NORTH,EnumFacing.EAST,EnumFacing.SOUTH,EnumFacing.WEST}){
            BlockPos placed=pos.offset(face);world.setBlockToAir(placed);
            ItemStack stack=new ItemStack(Content.item("sculk_torch"),2);player.setHeldItem(EnumHand.MAIN_HAND,stack);
            check.accept(stack.getItem().onItemUse(player,world,pos,EnumHand.MAIN_HAND,face,.5F,.5F,.5F)==EnumActionResult.SUCCESS,"torch placement succeeds on "+face);
            IBlockState state=world.getBlockState(placed);
            check.accept(state.getBlock()==Content.block(face==EnumFacing.UP?"sculk_torch":"sculk_wall_torch")&&state.getValue(net.minecraft.block.BlockTorch.FACING)==face,"torch uses correct registry block and support direction");
            check.accept(stack.getCount()==1&&state.getBlock().getItem(world,placed,state).getItem()==Content.item("sculk_torch"),"torch consumes one and picks canonical item");
            world.setBlockToAir(pos);
            check.accept(world.isAirBlock(placed),"torch drops after support removal");
            java.util.List<EntityItem> drops=world.getEntitiesWithinAABB(EntityItem.class,new AxisAlignedBB(placed).grow(1),e->!e.isDead&&e.getItem().getItem()==Content.item("sculk_torch"));
            check.accept(drops.size()==1&&drops.get(0).getItem().getCount()==1,"wall and floor torches drop one canonical torch");drops.forEach(EntityItem::setDead);
            world.setBlockState(pos,Blocks.STONE.getDefaultState(),3);
        }
        for(String base:new String[]{"sculk_stone","gloomslate"}){
            Block redstone=Content.block(base+"_redstone_ore");world.setBlockState(pos,redstone.getDefaultState(),3);
            check.accept(redstone.getLightValue(world.getBlockState(pos))==0,"redstone ore initially unlit");
            redstone.onBlockClicked(world,pos,player);check.accept(redstone.getLightValue(world.getBlockState(pos))==9,"mining lights redstone ore");
            redstone.updateTick(world,pos,world.getBlockState(pos),world.rand);check.accept(redstone.getLightValue(world.getBlockState(pos))==0,"redstone ore random tick extinguishes glow");
            for(String mineral:new String[]{"coal","iron","copper","gold","redstone","emerald","lapis","diamond"}){
                Block ore=Content.block(base+"_"+mineral+"_ore");
                int min=mineral.equals("coal")||mineral.equals("redstone")?1:mineral.equals("lapis")?4:mineral.equals("emerald")||mineral.equals("diamond")?5:0;
                int max=mineral.equals("coal")?4:mineral.equals("redstone")?5:mineral.equals("lapis")?8:mineral.equals("emerald")||mineral.equals("diamond")?10:0;
                for(int i=0;i<16;i++){int xp=ore.getExpDrop(ore.getDefaultState(),world,pos,0);check.accept(xp>=min&&xp<=max,"source XP range for "+base+" "+mineral);}
            }
        }
        Block tubers=Content.block("sculk_tubers");world.setBlockState(pos,Blocks.SNOW.getDefaultState(),3);
        IBlockState snowy=tubers.getStateForPlacement(world,pos.up(),EnumFacing.UP,0,0,0,0,player,EnumHand.MAIN_HAND);world.setBlockState(pos.up(),snowy,3);
        check.accept(snowy==LegacyBlocks.Stateful.with(snowy,"snowy","true"),"tubers placed on snow use snowy appearance");
        world.setBlockState(pos,Content.block("sculk_stone").getDefaultState(),3);IBlockState dry=world.getBlockState(pos.up());
        check.accept(dry.getBlock()==tubers&&dry==LegacyBlocks.Stateful.with(dry,"snowy","false"),"tubers update snow appearance when soil changes");
        check.accept(tubers.getCollisionBoundingBox(dry,world,pos.up())==null&&tubers.getBoundingBox(dry,world,pos.up()).maxY==.75,"tubers have plant collision and source outline");
        world.setBlockToAir(pos);check.accept(world.isAirBlock(pos.up()),"tubers break when support disappears");
    }
}
