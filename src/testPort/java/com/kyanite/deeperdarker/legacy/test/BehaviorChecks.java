package com.kyanite.deeperdarker.legacy.test;

import com.kyanite.deeperdarker.legacy.content.*;
import com.kyanite.deeperdarker.legacy.entity.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import sculk.core.SculkCore;
import sculk.core.api.SculkPortalActivators;
import sculk.core.world.*;

final class BehaviorChecks {
    static void run(WorldServer world,BiConsumer<Boolean,String> check)throws Exception {
        FakePlayer player=FakePlayerFactory.get(world,new GameProfile(UUID.fromString("570088d2-7725-4ad0-b458-bd54ef620762"),"DADL Test"));
        player.capabilities.isCreativeMode=false;
        checkStatue(world,player,check);
        for(String id:EntityContent.TYPES.keySet()){
            Entity entity=net.minecraft.entity.EntityList.createEntityByIDFromName(Content.id(id),world);
            check.accept(entity!=null,"create registered entity "+id);
            NBTTagCompound tag=new NBTTagCompound();entity.writeToNBTAtomically(tag);
            check.accept(net.minecraft.entity.EntityList.createEntityFromNBT(tag,world).getClass()==entity.getClass(),"save/load entity "+id);
        }
        SculkCentipede centipede=new SculkCentipede(world);centipede.setAttackTarget(player);
        NBTTagCompound angry=centipede.writeToNBT(new NBTTagCompound());
        check.accept(angry.getInteger("AngerTime")>=300&&angry.getInteger("AngerTime")<=600,"neutral anger timer");
        check.accept(angry.getUniqueId("AngryAt").equals(player.getUniqueID()),"neutral anger UUID");
        SculkLeech leech=new SculkLeech(world);player.addExperience(20);int before=player.experienceTotal;leech.attackEntityAsMob(player);
        check.accept(player.experienceTotal==before-4,"leech drains four XP");
        Bubblox bubble=new Bubblox(world);bubble.setBubbleSize(2);
        check.accept(bubble.width==.75F&&bubble.height==.75F,"large bubblox collision bounds");
        Bubblox restored=new Bubblox(world);restored.readFromNBT(bubble.writeToNBT(new NBTTagCompound()));
        check.accept(restored.getBubbleSize()==2&&restored.width==.75F,"bubblox size survives NBT");
        SculkSnapper snapper=new SculkSnapper(world);snapper.setTamedBy(player);
        check.accept(snapper.getMaxHealth()==16&&player.getUniqueID().equals(snapper.getOwnerId()),"snapper tame attributes and owner");
        AcidSprite sprite=new AcidSprite(world);
        check.accept(!sprite.friendly(player),"acid sprite rejects unarmored survival player");
        net.minecraft.village.MerchantRecipeList offers=sprite.getRecipes(player);
        check.accept(offers.size()==5,"acid sprite selects two common and three soul offers");
        offers.get(0).incrementToolUses();AcidSprite loaded=new AcidSprite(world);loaded.readFromNBT(sprite.writeToNBT(new NBTTagCompound()));
        check.accept(loaded.getRecipes(player).get(0).getToolUses()==1,"merchant offer use count persists");
        Floater head=Floater.generate(world,3,8,SculkHeight.minY()+24,8,false);
        check.accept(head!=null&&head.connected().size()==3,"linked floater segments spawn");
        java.util.List<Floater> members=head.connected();
        Floater tail=members.get(2);NBTTagCompound saved=tail.writeToNBT(new NBTTagCompound());
        check.accept(saved.hasUniqueId("next_worm")&&saved.getTagList("worm_parts",8).tagCount()==3,"worm references persist");
        head.setDead();check.accept(!tail.head().isDead&&tail.connected().size()==2,"worm elects a live head after death");
        for(Floater member:members)member.setDead();
        checkGolems(world,player,check);
        checkOverseer(world,player,check);
        DadChestBoat boat=new DadChestBoat(world);boat.wood("sculk_spruce");boat.setInventorySlotContents(5,new ItemStack(Items.DIAMOND,37));
        DadChestBoat boatLoaded=new DadChestBoat(world);boatLoaded.readFromNBT(boat.writeToNBT(new NBTTagCompound()));
        check.accept(boatLoaded.wood().equals("sculk_spruce")&&boatLoaded.getStackInSlot(5).getCount()==37,"chest boat preserves wood and inventory");
        check.accept(boatLoaded.getItemBoat()==Content.item("sculk_spruce_chest_boat"),"chest boat drops correct wood variant");
        net.minecraftforge.items.IItemHandler cargo=boatLoaded.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,null);
        check.accept(cargo!=null&&cargo.extractItem(5,7,false).getCount()==7&&boatLoaded.getStackInSlot(5).getCount()==30,"chest boat supports hopper item capability");
        for(java.util.Map.Entry<String,com.google.gson.JsonElement> e:SourceData.DATA.entrySet())if(e.getKey().startsWith("deeperdarker/loot_tables/")){
            LegacyLoot.Context loot=new LegacyLoot.Context(new java.util.Random(123));loot.entity=new Sludge(world);
            if(e.getKey().contains("/blocks/")){
                String name=e.getKey().substring(e.getKey().lastIndexOf('/')+1,e.getKey().length()-5);
                if(!Content.BLOCKS.containsKey(name))continue; // Optional upstream Create integration.
                loot.state=Content.block(name).getDefaultState();
            }
            LegacyLoot.evaluate(e.getValue().getAsJsonObject(),loot);check.accept(true,"loot evaluator "+e.getKey());
        }
        LegacyLoot.Context mined=new LegacyLoot.Context(new java.util.Random(1));mined.state=Content.block("sculk_stone").getDefaultState();
        com.google.gson.JsonObject stoneLoot=SourceData.DATA.getAsJsonObject("deeperdarker/loot_tables/blocks/sculk_stone.json");
        check.accept(LegacyLoot.evaluate(stoneLoot,mined).get(0).getItem()==Content.item("cobbled_sculk_stone"),"stone drops cobbled variant");
        mined.silk=true;check.accept(LegacyLoot.evaluate(stoneLoot,mined).get(0).getItem()==Content.item("sculk_stone"),"silk touch retains stone");
        checkRawLead(check);
        net.minecraft.world.storage.loot.LootContext entityLoot=new net.minecraft.world.storage.loot.LootContext.Builder(world).withLootedEntity(new Shattered(world)).build();
        check.accept(!world.getLootTableManager().getLootTableFromLocation(Content.id("entities/shattered")).generateLootForPools(new java.util.Random(1),entityLoot).isEmpty(),"entity loot connected to Minecraft manager");
        ItemStack iron=new ItemStack(Items.IRON_SWORD);iron.setStackDisplayName("Preserved");iron.setItemDamage(17);
        ItemStack resistant=craft("acid_resistant_item",iron,new ItemStack(Content.item("fizz")));
        check.accept(resistant.getTagCompound().getBoolean("deeperdarker:acid_resistant"),"source acid protection NBT");
        check.accept(resistant.getItemDamage()==17&&resistant.getDisplayName().equals("Preserved"),"component recipes preserve item data");
        check.accept(craft("acid_resistant_item",resistant,new ItemStack(Content.item("fizz"))).isEmpty(),"acid protection cannot be applied twice");
        ItemStack amber=craft("add_crystallized_amber_item",new ItemStack(Content.item("crystallized_amber")),new ItemStack(Items.DIAMOND,64));
        NBTTagCompound content=amber.getTagCompound().getCompoundTag("BlockEntityTag").getCompoundTag("content");
        check.accept(content.getString("type").equals("deeperdarker:item_stack")&&new ItemStack(content.getCompoundTag("stack")).getCount()==1,"amber schema and no input stack duplication");
        ItemStack smooth=craft("smooth_crystallized_amber",amber,ItemStack.EMPTY);
        check.accept(smooth.getTagCompound().equals(amber.getTagCompound()),"smoothing retains amber contents");
        check.accept(!ModernRegistry.stack("minecraft:chain",1).isEmpty()&&!ModernRegistry.stack("minecraft:scute",1).isEmpty(),"legacy ingredient aliases");
        NBTTagCompound oldBucket = new NBTTagCompound();
        oldBucket.setString("id", "deeperdarker:acid_bucket");
        oldBucket.setByte("Count", (byte) 1);
        ItemStack migratedBucket = new ItemStack(oldBucket);
        check.accept(!ForgeRegistries.ITEMS.containsKey(Content.id("acid_bucket"))
                && migratedBucket.getItem() == Acid.bucket(1).getItem()
                && FluidUtil.getFluidContained(migratedBucket) != null
                && FluidUtil.getFluidContained(migratedBucket).getFluid() == Acid.FLUID,
                "old acid bucket loads with acid in the universal bucket");
        boolean customCompatibility = Boolean.getBoolean("dadl.test.customCompatibility");
        boolean aslLoaded = Loader.isModLoaded("sculks_of_arda");
        boolean mergeExpected = customCompatibility && aslLoaded;
        check.accept(ForgeRegistries.ITEMS.containsKey(Content.id("sculk_bone")) != mergeExpected,
                "Sculk Bone is registered only when unmerged");
        NBTTagCompound oldBone = new NBTTagCompound();
        oldBone.setString("id", "deeperdarker:sculk_bone");
        oldBone.setByte("Count", (byte) 3);
        ItemStack restoredBone = new ItemStack(oldBone);
        ResourceLocation expectedBone = mergeExpected ? new ResourceLocation("sculks_of_arda:warden_claws") : Content.id("sculk_bone");
        check.accept(restoredBone.getCount() == 3 && expectedBone.equals(restoredBone.getItem().getRegistryName())
                && restoredBone.getItem() == ModernRegistry.stack("deeperdarker:sculk_bone", 1).getItem(),
                "saved Sculk Bone and recipe references resolve to the configured item");
        long portalTypes=ForgeRegistries.BLOCKS.getValuesCollection().stream().filter(b->b instanceof SculkPortalBlock).count();
        check.accept(portalTypes==1,"one shared portal block across addons");
        BlockPos bottom=new BlockPos(8,SculkHeight.minY()+16,8);Block frame=CoreWorldData.state("minecraft:reinforced_deepslate").getBlock();
        for(int x=-1;x<=2;x++)for(int y=-1;y<=3;y++)world.setBlockState(bottom.add(x,y,0),(x==-1||x==2||y==-1||y==3)?frame.getDefaultState():net.minecraft.init.Blocks.AIR.getDefaultState(),2);
        ItemStack heart=new ItemStack(Content.item("heart_of_the_deep"));
        check.accept(SculkPortalActivators.activate(world,bottom,player,heart),"heart activates shared portal");
        check.accept(heart.isEmpty(),"heart cost applied once");
        ItemStack striker=new ItemStack(Content.item("otherside_fire_striker"));
        check.accept(!SculkPortalActivators.activate(world,bottom,player,striker)&&striker.getItemDamage()==0,"active portal is not charged again");
        for(int x=0;x<2;x++)for(int y=0;y<3;y++)world.setBlockState(bottom.add(x,y,0),net.minecraft.init.Blocks.AIR.getDefaultState(),2);
        if (customCompatibility) {
            check.accept(SculkPortalActivators.activate(world,bottom,player,striker)&&striker.getItemDamage()==1,"explicitly listed striker opens the portal at its registered cost");
            check.accept(world.getBlockState(bottom).getBlock()==SculkCore.PORTAL,"canonical portal identity");
            player.capabilities.isCreativeMode=true;
            for(int x=0;x<2;x++)for(int y=0;y<3;y++)world.setBlockState(bottom.add(x,y,0),net.minecraft.init.Blocks.AIR.getDefaultState(),2);
            check.accept(SculkPortalActivators.activate(world,bottom,player,striker)&&striker.getItemDamage()==1,"creative activation is free");
            player.capabilities.isCreativeMode=false;
            check.accept(!SculkPortalActivators.activate(world,bottom.add(8,0,8),player,striker)&&striker.getItemDamage()==1,"invalid frame never consumes item");
        } else {
            check.accept(!SculkPortalActivators.activate(world,bottom,player,striker)&&striker.getItemDamage()==0,"striker is excluded from the default list");
        }
        if(aslLoaded) {
            for(int x=0;x<2;x++)for(int y=0;y<3;y++)world.setBlockState(bottom.add(x,y,0),net.minecraft.init.Blocks.AIR.getDefaultState(),2);
            ItemStack aslActivator=new ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.util.ResourceLocation("sculks_of_arda:sculk_world")));
            check.accept(SculkPortalActivators.activate(world,bottom,player,aslActivator)&&aslActivator.getItemDamage()==1,"ASL activator shares portal and applies its own cost");
            check.accept(world.getBlockState(bottom).getBlock()==SculkCore.PORTAL,"ASL activator uses canonical portal");
        }
        // Do not leave fixture portal data influencing the next mode's checks.
        for(int x=-1;x<=2;x++)for(int y=-1;y<=3;y++)world.setBlockState(bottom.add(x,y,0),net.minecraft.init.Blocks.AIR.getDefaultState(),2);
    }
    private static void checkRawLead(BiConsumer<Boolean,String> check) {
        boolean enabled=!com.kyanite.deeperdarker.legacy.world.TemplateData.rawOreDisabled("lead");
        check.accept(ForgeRegistries.BLOCKS.containsKey(Content.id("raw_lead_block"))==enabled,"raw lead block follows FFD");
        String[] names={"raw_lead","raw_lead_block"};
        String[] replacements={"sculk_stone_lead_ore","lead_block"};
        for(int i=0;i<names.length;i++) {
            ResourceLocation id=Content.id(names[i]);
            check.accept(ForgeRegistries.ITEMS.containsKey(id)==enabled,"item registration follows FFD: "+id);
            check.accept(ForgeRegistries.RECIPES.containsKey(id)==enabled,"crafting recipe follows FFD: "+id);
            NBTTagCompound saved=new NBTTagCompound();
            saved.setString("id",id.toString());
            saved.setByte("Count",(byte)3);
            ItemStack restored=new ItemStack(saved);
            check.accept(restored.getItem()==Content.item(enabled?names[i]:replacements[i])&&restored.getCount()==3,
                    "saved raw lead loads under current configuration: "+id);
        }
        LegacyLoot.Context minedLead=new LegacyLoot.Context(new java.util.Random(1));
        minedLead.state=Content.block("sculk_stone_lead_ore").getDefaultState();
        minedLead.fortune=20;
        com.google.gson.JsonObject loot=SourceData.DATA.getAsJsonObject("deeperdarker/loot_tables/blocks/sculk_stone_lead_ore.json");
        java.util.List<ItemStack> drops=LegacyLoot.evaluate(loot,minedLead);
        check.accept(drops.size()==1&&drops.get(0).getItem()==Content.item(enabled?"raw_lead":"sculk_stone_lead_ore")
                &&(enabled||drops.get(0).getCount()==1),"lead ore drops the configured item without duplicating ore blocks");
        ItemStack ore=new ItemStack(Content.item("sculk_stone_lead_ore"));
        check.accept(net.minecraft.item.crafting.FurnaceRecipes.instance().getSmeltingResult(ore).getItem()==Content.item("lead_ingot"),
                "lead ore still smelts into lead ingots");
    }
    private static void checkStatue(WorldServer world,FakePlayer player,BiConsumer<Boolean,String> check){
        MazeBlocks.Statue statue=(MazeBlocks.Statue)Content.block("return_statue");
        check.accept(statue.getBlockState().getValidStates().size()==4,"statue declares both halves and enabled states");
        for(net.minecraft.block.state.IBlockState state:statue.getBlockState().getValidStates())
            check.accept(statue.getStateFromMeta(statue.getMetaFromState(state))==state,"statue enabled and half persist through metadata");
        check.accept(statue.getStateFromMeta(0)==statue.getDefaultState(),"old lower statue stays enabled");
        check.accept(statue.getStateFromMeta(1).getValue(MazeBlocks.Statue.ENABLED)&&!statue.hasTileEntity(statue.getStateFromMeta(1)),"old upper statue stays enabled and upper");
        BlockPos pos=new BlockPos(2,SculkHeight.minY()+40,2);
        world.setBlockState(pos,statue.getDefaultState(),2);
        statue.onBlockPlacedBy(world,pos,statue.getDefaultState(),player,ItemStack.EMPTY);
        check.accept(world.getTileEntity(pos) instanceof MazeBlocks.Destination,"statue lower destination exists");
        check.accept(!statue.onBlockActivated(world,pos,world.getBlockState(pos),player,net.minecraft.util.EnumHand.MAIN_HAND,net.minecraft.util.EnumFacing.UP,0,0,0),"statue without destination does not teleport or crash");
        MazeBlocks.Destination tile=(MazeBlocks.Destination)world.getTileEntity(pos);tile.target=pos.add(10,0,0);
        world.setBlockState(pos,world.getBlockState(pos).withProperty(MazeBlocks.Statue.ENABLED,false),3);
        check.accept(!world.getBlockState(pos.up()).getValue(MazeBlocks.Statue.ENABLED),"statue disables both halves");
        for(BlockPos half:new BlockPos[]{pos,pos.up()})
            check.accept(!statue.onBlockActivated(world,half,world.getBlockState(half),player,net.minecraft.util.EnumHand.MAIN_HAND,net.minecraft.util.EnumFacing.UP,0,0,0),"disabled statue refuses teleport");
        world.setBlockState(pos.up(),world.getBlockState(pos.up()).withProperty(MazeBlocks.Statue.ENABLED,true),3);
        check.accept(world.getBlockState(pos).getValue(MazeBlocks.Statue.ENABLED),"statue enables both halves");
        world.setBlockToAir(pos.up());
        check.accept(world.isAirBlock(pos),"breaking statue removes counterpart");
    }
    private static void checkGolems(WorldServer world,FakePlayer player,BiConsumer<Boolean,String> check)throws Exception {
        int y=SculkHeight.minY()+32;
        player.setHealth(player.getMaxHealth());player.setPosition(12,y,12);
        BloomingGolem golem=new BloomingGolem(world);golem.setPosition(8.5,y,8.5);
        check.accept(golem.asleep()&&golem.width==3&&golem.getMaxHealth()==800,"blooming golem starts sleeping at source size and health");
        golem.wake(player);check.accept(!golem.asleep(),"golem wake targets survival player");
        golem.setHealth(400);check.accept(golem.moveSpeed()==2,"golem logarithmic speed at half health");
        for(BlockPos p:BlockPos.getAllInBox(new BlockPos(4,y-3,4),new BlockPos(14,y+5,12)))world.setBlockState(p,net.minecraft.init.Blocks.STONE.getDefaultState(),2);
        for(BlockPos p:BlockPos.getAllInBox(new BlockPos(7,y,7),new BlockPos(12,y+2,9)))world.setBlockToAir(p);
        java.lang.reflect.Method tick=BloomingGolem.class.getDeclaredMethod("tickBoss");tick.setAccessible(true);
        for(int i=0;i<25;i++)tick.invoke(golem);
        check.accept(golem.posX==11.5&&golem.posY==y&&golem.posZ==8.5,"maze golem moves exactly three blocks through only free exit");
        check.accept(world.getBlockState(new BlockPos(8,y,8)).getBlock()==Content.block("toxic_air"),"maze golem leaves toxic trail");
        BloomingGolem loaded=new BloomingGolem(world);loaded.readFromNBT(golem.writeToNBT(new NBTTagCompound()));
        check.accept(!loaded.asleep()&&loaded.getHealth()==400&&loaded.writeToNBT(new NBTTagCompound()).getTagList("visited_positions",4).tagCount()>0,"golem combat and visited maze path survive save");
        golem.reset();check.accept(golem.asleep()&&golem.posX==8.5&&golem.getHealth()==800,"golem reset returns to origin and heals");
        OvercastVessel vessel=new OvercastVessel(world);vessel.setPosition(8.5,y,8.5);vessel.wake(player);
        player.setPosition(8.5,y,12);net.minecraft.util.DamageSource hit=net.minecraft.util.DamageSource.causePlayerDamage(player);
        check.accept(!vessel.attackEntityFrom(hit,10)&&vessel.getHealth()==1000,"uncracked vessel face rejects damage");
        vessel.crack(net.minecraft.util.EnumFacing.SOUTH);
        check.accept(vessel.attackEntityFrom(hit,10)&&vessel.getHealth()<1000,"cracked face accepts player damage");
        java.lang.reflect.Method phase=OvercastVessel.class.getDeclaredMethod("tickBoss");phase.setAccessible(true);phase.invoke(vessel);
        NBTTagCompound state=vessel.writeToNBT(new NBTTagCompound());OvercastVessel restored=new OvercastVessel(world);restored.readFromNBT(state);
        check.accept(restored.cracked(net.minecraft.util.EnumFacing.SOUTH)&&restored.writeToNBT(new NBTTagCompound()).getTagList("phases",10).equals(state.getTagList("phases",10)),"vessel cracks and phase queue survive save");
        vessel.repair();check.accept(!vessel.cracked(net.minecraft.util.EnumFacing.SOUTH),"vessel repair closes cracks");
    }
    private static void checkOverseer(WorldServer world,FakePlayer player,BiConsumer<Boolean,String> check)throws Exception {
        BlockPos pos=new BlockPos(8,SculkHeight.minY()+48,8);world.setBlockState(pos,Content.block("sculk_altar").getDefaultState(),3);
        SculkAltar.Storage altar=(SculkAltar.Storage)world.getTileEntity(pos);
        check.accept(altar!=null&&!altar.trySummon(),"empty altar cannot summon");
        for(int i=0;i<10;i++)altar.items.set(i,new ItemStack(Content.item("shadow_crystal")));
        altar.items.set(0,new ItemStack(Content.item("patience_soul")));altar.items.set(1,new ItemStack(Content.item("fortitude_soul")));
        NBTTagCompound offering=altar.writeToNBT(new NBTTagCompound());SculkAltar.Storage saved=new SculkAltar.Storage();saved.readFromNBT(offering);
        check.accept(saved.items.get(1).getItem()==Content.item("fortitude_soul"),"altar offerings persist");
        String grief=world.getGameRules().getString("mobGriefing");world.getGameRules().setOrCreateGameRule("mobGriefing","false");
        check.accept(altar.trySummon(),"valid source altar recipe summons overseer");world.getGameRules().setOrCreateGameRule("mobGriefing",grief);
        check.accept(world.getBlockState(pos).getValue(SculkAltar.LOCKED)&&!altar.trySummon(),"altar lock prevents duplicate bosses");
        check.accept(altar.items.get(0).getItem()==Content.item("patience_soul")&&altar.items.get(2).isEmpty(),"altar consumes crystals and keeps souls");
        Overseer boss=world.getEntitiesWithinAABB(Overseer.class,new net.minecraft.util.math.AxisAlignedBB(pos).grow(8)).get(0);
        check.accept(boss.invulnerableTicks()==220&&!boss.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(player),10),"overseer summon protection lasts 220 ticks");
        NBTTagCompound awake=boss.writeToNBT(new NBTTagCompound());awake.setInteger("invulnerable_ticks",0);boss.readFromNBT(awake);
        java.lang.reflect.Method phase=Overseer.class.getDeclaredMethod("updateAITasks");phase.setAccessible(true);phase.invoke(boss);
        java.util.List<OverseerCrystal> crystals=world.getEntitiesWithinAABB(OverseerCrystal.class,boss.getEntityBoundingBox().grow(15));
        check.accept(crystals.size()==3,"first overseer phase creates three crystals");
        Overseer copy=new Overseer(world);copy.readFromNBT(boss.writeToNBT(new NBTTagCompound()));
        check.accept(copy.writeToNBT(new NBTTagCompound()).getTagList("crystals",8).tagCount()==3&&copy.altar().equals(pos),"overseer phase owners and altar survive reload");
        for(OverseerCrystal c:crystals){
            check.accept(!c.attackEntityFrom(net.minecraft.util.DamageSource.MAGIC,100)&&c.health()==3,"crystals resist non-melee damage");
            for(int i=0;i<3;i++)c.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(player),1);
            check.accept(c.isDead,"three melee hits destroy crystal");
        }
        phase.invoke(boss);check.accept(boss.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.ARMOR).getAttributeValue()==15,"destroying all crystals removes armor bonus");
        boss.setDead();check.accept(!world.getBlockState(pos).getValue(SculkAltar.LOCKED),"boss removal unlocks altar");world.setBlockToAir(pos);
    }
    private static ItemStack craft(String id,ItemStack first,ItemStack second){
        InventoryCrafting grid=new InventoryCrafting(new Container(){@Override public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p){return true;}},3,3);
        grid.setInventorySlotContents(0,first);grid.setInventorySlotContents(1,second);
        IRecipe recipe=ForgeRegistries.RECIPES.getValue(Content.id(id));return recipe.getCraftingResult(grid);
    }
}
