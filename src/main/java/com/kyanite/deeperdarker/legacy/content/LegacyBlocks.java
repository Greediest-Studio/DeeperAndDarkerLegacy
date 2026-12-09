package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import java.util.*;
import javax.annotation.Nullable;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Source state names are retained where possible within 1.12 block data. */
public final class LegacyBlocks {
    private LegacyBlocks() { }
    public static Block create(JsonObject d,Block prototype) {
        String type=d.get("base").getAsString();Material material=prototype.getDefaultState().getMaterial();
        switch(type) {
            case "LockBlock":return new MazeBlocks.Lock(d);
            case "FragileBlock":return new MazeBlocks.Fragile();
            case "ReturnStatueBlock":return new MazeBlocks.Statue(d);
            case "CrystallizedAmberBlock":return new Amber(d);
            case "EchoFarmlandBlock":return new FarmingBlocks.Farmland();
            case "SculkBerryBlock":return new FarmingBlocks.Berry();
            case "GeyserBlock":return new FarmingBlocks.Geyser();
            case "SculkTissueBlock":return new FarmingBlocks.Tissue();
            case "GloomyCactusBlock":return new FarmingBlocks.Cactus();
            case "SculkAltarBlock":return new SculkAltar();
            case "DeadMansChestBlock":return new DeadMansChest();
            case "AncientVaseBlock":return new AncientVase();
            case "AcidLiquidBlock":return new Acid();
            case "SculkJawBlock":return new SculkJaw(d);
            case "InfestedSculkBlock":return new FunctionalBlocks.Infested();
            case "SculkLampBlock":return new FunctionalBlocks.Lamp(d);
            case "SculkFireBlock":return new FunctionalBlocks.Fire(d);
            case "DDSoulFireBlock":return new FunctionalBlocks.SoulFire(d);
            case "DarkFountainBlock":return new DarkFountain();
            case "TorchBlock":case "WallTorchBlock":return new UtilityBlocks.Torch();
            case "DropExperienceBlock":return new UtilityBlocks.Ore(d,false);
            case "RedStoneOreBlock":return new UtilityBlocks.RedstoneOre(d);
            case "SculkTubersBlock":return new UtilityBlocks.Tubers(d);
            case "BloomingStemBlock":return new BloomingStem(d.get("id").getAsString().startsWith("stripped_"));
            case "ToxicAirBlock":return new ToxicAir();
            case "ShatteredHeadBlock":return new ShatteredHead();
            case "ShatteredWallHeadBlock":return new ShatteredHead.Wall();
            case "StairBlock":return new Stairs(prototype.getDefaultState());
            case "SlabBlock":return new Slab(material);
            case "WallBlock":return new Wall(prototype);
            case "FenceBlock":return new BlockFence(Material.WOOD,Material.WOOD.getMaterialMapColor());
            case "FenceGateBlock":return new BlockFenceGate(BlockPlanks.EnumType.OAK);
            case "DoorBlock":return new Door();
            case "TrapDoorBlock":return new Trapdoor();
            case "PressurePlateBlock":return new Plate();
            case "ButtonBlock":return new Button();
            case "LeavesBlock":return new Leaves(d);
            case "SculkVinesBlock":case "SculkVinesPlantBlock":
            case "SculkTendrilsBlock":case "SculkTendrilsPlantBlock":
            case "GlowingVinesBlock":case "GlowingVinesPlantBlock":
            case "GlowingRootsBlock":case "GlowingRootsPlantBlock":return new ClimbablePlant(d,material);
            case "HalfTransparentBlock":return new Glass();
            case "IronBarsBlock":return new Pane();
            case "RotatedPillarBlock":return new Log();
            case "SculkFernBlock":case "GlowingGrassBlock":case "GloomyGrassBlock":case "LilyFlowerBlock":return new Plant(d);
            default:return new Stateful(d,material);
        }
    }
    public static class Stairs extends BlockStairs { Stairs(IBlockState model) { super(model);useNeighborBrightness=true; } }
    public static class Wall extends BlockWall {
        Wall(Block model) { super(model); }
        @Override public void getSubBlocks(CreativeTabs tab,NonNullList<ItemStack> items) { items.add(new ItemStack(this)); }
    }
    public static class Door extends BlockDoor {
        Door(){super(Material.WOOD);}
        @Override public Item getItemDropped(IBlockState s,Random r,int fortune){return s.getValue(HALF)==EnumDoorHalf.UPPER?net.minecraft.init.Items.AIR:Item.getItemFromBlock(this);}
        @Override public ItemStack getItem(World w,BlockPos p,IBlockState s){return new ItemStack(this);}
    }
    public static class Trapdoor extends BlockTrapDoor { Trapdoor(){super(Material.WOOD);} }
    public static class Plate extends BlockPressurePlate { Plate(){super(Material.WOOD,Sensitivity.EVERYTHING);} }
    public static class Button extends BlockButtonWood { }
    public static class Glass extends BlockGlass { Glass(){super(Material.GLASS,false);} }
    public static class Pane extends BlockPane { Pane(){super(Material.GLASS,true);} }
    public static class Log extends BlockRotatedPillar {
        Log(){super(Material.WOOD);}
        @Override public boolean isWood(IBlockAccess world,BlockPos pos){return true;}
        @Override public boolean canSustainLeaves(IBlockState state,IBlockAccess world,BlockPos pos){return true;}
    }
    public static class Leaves extends BlockLeaves {
        @Override public boolean canCreatureSpawn(IBlockState state, IBlockAccess world, BlockPos pos,
                                                   EntityLiving.SpawnPlacementType type) {
            return false;
        }

        public static final int MAX_DISTANCE = 7;
        public static final PropertyInteger DISTANCE = PropertyInteger.create("distance", 1, MAX_DISTANCE);
        public static final PropertyBool PERSISTENT = PropertyBool.create("persistent");
        // Preserve the meanings of the old metadata values 0, 4, 8 and 12.
        private static final int[] NATURAL_META = {1, 2, 3, 5, 6, 7, 0};
        private static final int[] PERSISTENT_META = {9, 10, 11, 13, 14, 15, 4};
        private final String sapling;
        Leaves(JsonObject definition) {
            sapling = definition.get("id").getAsString().replace("leaves", "sapling");
            setDefaultState(blockState.getBaseState().withProperty(DISTANCE, MAX_DISTANCE).withProperty(PERSISTENT, false));
        }
        @Override protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, DISTANCE, PERSISTENT);
        }
        @Override public IBlockState getStateFromMeta(int meta) {
            for (int i = 0; i < MAX_DISTANCE - 1; i++) {
                if (meta == NATURAL_META[i]) return getDefaultState().withProperty(DISTANCE, i + 1);
                if (meta == PERSISTENT_META[i]) return getDefaultState().withProperty(DISTANCE, i + 1).withProperty(PERSISTENT, true);
            }
            return getDefaultState().withProperty(PERSISTENT, meta == 4 || meta == 12);
        }
        @Override public int getMetaFromState(IBlockState state) {
            return (state.getValue(PERSISTENT) ? PERSISTENT_META : NATURAL_META)[state.getValue(DISTANCE) - 1];
        }
        @Override public BlockPlanks.EnumType getWoodType(int meta){return BlockPlanks.EnumType.OAK;}
        @Override public java.util.List<ItemStack> onSheared(ItemStack tool,IBlockAccess world,BlockPos pos,int fortune){return Collections.singletonList(new ItemStack(this));}
        @Override public Item getItemDropped(IBlockState s,Random r,int fortune){return Content.item(sapling);}
        @Override public boolean isOpaqueCube(IBlockState s){return false;}
        @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT_MIPPED;}
        @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing face,
                float x, float y, float z, int meta, EntityLivingBase placer, EnumHand hand) {
            int distance = supportDistance(world, pos);
            return getDefaultState().withProperty(PERSISTENT, true)
                    .withProperty(DISTANCE, distance == 0 ? MAX_DISTANCE : distance);
        }
        @Override public void beginLeavesDecay(IBlockState state, World world, BlockPos pos) {
            if (!world.isRemote) world.scheduleUpdate(pos, this, 1);
        }
        @Override public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            beginLeavesDecay(state, world, pos);
        }
        @Override public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (!world.isRemote && updateDistance(world, pos, state) == 0) world.scheduleUpdate(pos, this, 20);
        }
        @Override public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (world.isRemote || state.getValue(PERSISTENT) || state.getValue(DISTANCE) != MAX_DISTANCE) return;
            if (updateDistance(world, pos, state) == MAX_DISTANCE) {
                dropBlockAsItem(world, pos, state, 0);
                world.setBlockToAir(pos);
            }
        }
        private int updateDistance(World world, BlockPos pos, IBlockState state) {
            int distance = supportDistance(world, pos);
            if (distance > 0 && distance != state.getValue(DISTANCE)) {
                world.setBlockState(pos, state.withProperty(DISTANCE, distance), 2);
                for (EnumFacing side : EnumFacing.VALUES) {
                    BlockPos adjacent = pos.offset(side);
                    if (!world.isBlockLoaded(adjacent)) continue;
                    IBlockState neighbor = world.getBlockState(adjacent);
                    if (neighbor.getBlock() instanceof Leaves) neighbor.getBlock().beginLeavesDecay(neighbor, world, adjacent);
                }
            }
            return distance;
        }
        private static int supportDistance(World world, BlockPos pos) {
            // Search actual support so old saves can recover distances in any tick order.
            Set<BlockPos> visited = new HashSet<>();
            List<BlockPos> frontier = Collections.singletonList(pos);
            visited.add(pos);
            boolean incomplete = false;
            for (int distance = 1; distance < MAX_DISTANCE && !frontier.isEmpty(); distance++) {
                List<BlockPos> next = new ArrayList<>();
                for (BlockPos leaf : frontier) for (EnumFacing side : EnumFacing.VALUES) {
                    BlockPos adjacent = leaf.offset(side);
                    if (!visited.add(adjacent) || !world.isValid(adjacent)) continue;
                    if (!world.isBlockLoaded(adjacent)) {
                        incomplete = true;
                        continue;
                    }
                    IBlockState state = world.getBlockState(adjacent);
                    Block block = state.getBlock();
                    if (block.canSustainLeaves(state, world, adjacent)) return incomplete ? 0 : distance;
                    if (block.isLeaves(state, world, adjacent)) next.add(adjacent);
                }
                frontier = next;
            }
            return incomplete ? 0 : MAX_DISTANCE;
        }
    }
    public static class Plant extends BlockBush {
        final JsonObject definition;
        Plant(JsonObject d){super(Material.PLANTS);definition=d;}
        @Override protected boolean canSustainBush(IBlockState state){return soil(state);}
        @Override public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT;}
    }
    static boolean soil(IBlockState state) {
        String id=String.valueOf(state.getBlock().getRegistryName());
        return state.isFullCube() && (id.equals("farmers_future_delight:sculk") || id.equals("minecraft:dirt")
                || id.equals("minecraft:grass") || id.equals("deeperdarker:sculk_stone") || id.equals("deeperdarker:gloomslate")
                || id.equals("deeperdarker:echo_soil") || id.equals("deeperdarker:sculk_grime") || id.equals("deeperdarker:gloomy_sculk"));
    }
    public enum SlabType implements IStringSerializable {
        BOTTOM,TOP,DOUBLE;
        public String getName(){return name().toLowerCase(Locale.ROOT);}
    }
    public static class Slab extends Block {
        public static final PropertyEnum<SlabType> TYPE=PropertyEnum.create("type",SlabType.class);
        Slab(Material material){super(material);setDefaultState(blockState.getBaseState().withProperty(TYPE,SlabType.BOTTOM));useNeighborBrightness=true;}
        @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,TYPE);}
        @Override public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(TYPE,SlabType.values()[Math.min(m&3,2)]);}
        @Override public int getMetaFromState(IBlockState s){return s.getValue(TYPE).ordinal();}
        @Override public boolean isFullCube(IBlockState s){return s.getValue(TYPE)==SlabType.DOUBLE;}
        @Override public boolean isOpaqueCube(IBlockState s){return isFullCube(s);}
        @Override public int quantityDropped(IBlockState s,int fortune,Random rand){return isFullCube(s)?2:1;}
        @Override public int damageDropped(IBlockState state){return 0;}
        @Override public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return isFullCube(s)?FULL_BLOCK_AABB:s.getValue(TYPE)==SlabType.TOP?new AxisAlignedBB(0,.5,0,1,1,1):new AxisAlignedBB(0,0,0,1,.5,1);}
        @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int m,EntityLivingBase e,EnumHand h){return getDefaultState().withProperty(TYPE,f==EnumFacing.DOWN || f!=EnumFacing.UP&&y>.5?SlabType.TOP:SlabType.BOTTOM);}
    }
    public static class SlabItem extends ItemBlock {
        final Slab slab;
        SlabItem(Slab b){super(b);slab=b;}
        private boolean merge(World w,BlockPos p,EntityPlayer player,EnumHand hand){
            IBlockState s=w.getBlockState(p);if(s.getBlock()!=slab || s.getValue(Slab.TYPE)==SlabType.DOUBLE)return false;
            if(!w.checkNoEntityCollision(Block.FULL_BLOCK_AABB.offset(p)))return false;
            if(!w.isRemote){w.setBlockState(p,s.withProperty(Slab.TYPE,SlabType.DOUBLE),3);if(!player.capabilities.isCreativeMode)player.getHeldItem(hand).shrink(1);}
            return true;
        }
        @Override public EnumActionResult onItemUse(EntityPlayer p,World w,BlockPos pos,EnumHand hand,EnumFacing face,float x,float y,float z){
            if(!p.canPlayerEdit(pos.offset(face),face,p.getHeldItem(hand)))return EnumActionResult.FAIL;
            IBlockState s=w.getBlockState(pos);
            if(s.getBlock()==slab && ((face==EnumFacing.UP&&s.getValue(Slab.TYPE)==SlabType.BOTTOM)||(face==EnumFacing.DOWN&&s.getValue(Slab.TYPE)==SlabType.TOP)) && merge(w,pos,p,hand))return EnumActionResult.SUCCESS;
            if(merge(w,pos.offset(face),p,hand))return EnumActionResult.SUCCESS;
            return super.onItemUse(p,w,pos,hand,face,x,y,z);
        }
    }
    /** Non-vanilla states are a small, explicitly checked metadata palette. */
    private static final class ClimbablePlant extends Stateful {
        ClimbablePlant(JsonObject definition, Material material) {
            super(definition, material);
        }

        @Override public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
            return true;
        }
    }
    public static class Stateful extends Block {
        private static final ThreadLocal<JsonObject> CONSTRUCTION=new ThreadLocal<>();
        protected final JsonObject definition;
        protected final String name;
        private final List<IBlockState> palette;
        private static Material prepare(JsonObject d,Material material){CONSTRUCTION.set(d);return SourceData.flag(d,"no_collision")?Material.PLANTS:material;}
        Stateful(JsonObject d,Material material){
            super(prepare(d,material));definition=d;name=d.get("id").getAsString();CONSTRUCTION.remove();
            palette=blockState.getValidStates();
            if(palette.size()>16)throw new IllegalStateException("Unmapped persistent state palette "+name+": "+palette.size());
            IBlockState state=blockState.getBaseState();
            for(IProperty<?> p:state.getPropertyKeys()) {
                if(p.getName().equals("facing"))state=set(state,p,"north");
                else if(p.getName().equals("lit"))state=set(state,p,name.equals("sculk_campfire")?"true":"false");
                else if(p.getName().equals("axis"))state=set(state,p,"y");
                else if(p.getName().equals("half"))state=set(state,p,"lower");
            }
            setDefaultState(state);
            if(SourceData.flag(d,"transparent")||SourceData.flag(d,"no_collision"))setLightOpacity(0);
        }
        @Override protected BlockStateContainer createBlockState(){
            JsonObject d=CONSTRUCTION.get();List<IProperty<?>> props=new ArrayList<>();
            if(d!=null)for(Map.Entry<String,JsonElement> e:d.getAsJsonObject("properties").entrySet()) {
                List<String> values=new ArrayList<>();for(JsonElement v:e.getValue().getAsJsonArray())values.add(v.getAsString());
                if(values.size()>1)props.add(new TextProperty(e.getKey(),values));
            }
            return new BlockStateContainer(this,props.toArray(new IProperty<?>[0]));
        }
        @SuppressWarnings({"rawtypes","unchecked"})
        public static IBlockState set(IBlockState s,IProperty p,String value){com.google.common.base.Optional parsed=p.parseValue(value);return parsed.isPresent()?s.withProperty(p,(Comparable)parsed.get()):s;}
        public static IBlockState with(IBlockState state,String key,String value){for(IProperty<?> p:state.getPropertyKeys())if(p.getName().equals(key))return set(state,p,value);return state;}
        @Override public IBlockState getStateFromMeta(int m){return blockState.getValidStates().get(Math.floorMod(m,blockState.getValidStates().size()));}
        @Override public int getMetaFromState(IBlockState s){return blockState.getValidStates().indexOf(s);}
        @Override public int damageDropped(IBlockState s){return 0;}
        @Override public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int m,EntityLivingBase placer,EnumHand hand){
            IBlockState s=getDefaultState();s=with(s,"facing",placer.getHorizontalFacing().getOpposite().getName());s=with(s,"axis",f.getAxis().getName());s=with(s,"hanging",Boolean.toString(f==EnumFacing.DOWN));return s;
        }
        @Override public IBlockState withRotation(IBlockState s,Rotation r){
            for(IProperty<?> p:s.getPropertyKeys())if(p.getName().equals("facing")) { EnumFacing f=EnumFacing.byName(s.getValue(p).toString());if(f!=null)s=set(s,p,r.rotate(f).getName()); }
            return s;
        }
        @Override public IBlockState withMirror(IBlockState s,Mirror m){
            for(IProperty<?> p:s.getPropertyKeys())if(p.getName().equals("facing")) { EnumFacing f=EnumFacing.byName(s.getValue(p).toString());if(f!=null)s=set(s,p,m.mirror(f).getName()); }
            return s;
        }
        @Override public boolean isOpaqueCube(IBlockState s){return definition==null || !SourceData.flag(definition,"transparent");}
        @Override public boolean isFullCube(IBlockState s){return isOpaqueCube(s);}
        @Override public BlockRenderLayer getRenderLayer(){return definition!=null&&SourceData.flag(definition,"transparent")?BlockRenderLayer.CUTOUT:BlockRenderLayer.SOLID;}
        @Nullable @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return definition!=null&&SourceData.flag(definition,"no_collision")?NULL_AABB:super.getCollisionBoundingBox(s,w,p);}
        @Override public boolean canSustainPlant(IBlockState s,IBlockAccess w,BlockPos p,EnumFacing face,net.minecraftforge.common.IPlantable plant){return face==EnumFacing.UP&&soil(s)||super.canSustainPlant(s,w,p,face,plant);}
    }
    private static final class TextProperty extends PropertyHelper<String> {
        private final Collection<String> values;
        TextProperty(String name,Collection<String> values){super(name,String.class);this.values=Collections.unmodifiableList(new ArrayList<>(values));}
        @Override public Collection<String> getAllowedValues(){return values;}
        @Override public com.google.common.base.Optional<String> parseValue(String value){for(String canonical:values)if(canonical.equals(value))return com.google.common.base.Optional.of(canonical);return com.google.common.base.Optional.absent();}
        @Override public String getName(String value){return value;}
    }
}
