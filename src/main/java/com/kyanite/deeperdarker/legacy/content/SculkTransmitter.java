package com.kyanite.deeperdarker.legacy.content;

import com.google.gson.*;
import com.kyanite.deeperdarker.legacy.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.Container;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentKeybind;
import net.minecraft.world.*;
import net.minecraftforge.common.*;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@Mod.EventBusSubscriber(modid="deeperdarker")
public final class SculkTransmitter extends Item {
    private static final Map<EntityPlayer,Session> SESSIONS=new WeakHashMap<>();
    private static final Set<Block> ALLOWED=new HashSet<>();
    public static void init(){
        JsonObject tag=SourceData.DATA.getAsJsonObject("deeperdarker/tags/blocks/transmittable.json");
        for(JsonElement value:tag.getAsJsonArray("values")){
            String name=value.isJsonObject()?value.getAsJsonObject().get("id").getAsString():value.getAsString();if(name.startsWith("#"))continue;
            try{ALLOWED.add(ModernRegistry.state(name).getBlock());}catch(IllegalArgumentException|IllegalStateException absent){/* Optional providers listed by upstream. */}
        }
        ALLOWED.add(net.minecraft.init.Blocks.ANVIL);ALLOWED.add(net.minecraft.init.Blocks.ENCHANTING_TABLE);ALLOWED.add(Content.block("dead_mans_chest"));
        ForgeChunkManager.setForcedChunkLoadingCallback(DeeperDarkerLegacy.INSTANCE,(tickets,world)->{for(ForgeChunkManager.Ticket ticket:tickets)ForgeChunkManager.releaseTicket(ticket);});
    }
    public static boolean allowed(World world,BlockPos pos){Block block=world.getBlockState(pos).getBlock();return ALLOWED.contains(block)||block instanceof BlockChest||block instanceof BlockShulkerBox;}
    public static boolean linked(ItemStack stack){return stack.getItem() instanceof SculkTransmitter&&stack.hasTagCompound()&&stack.getTagCompound().hasKey("block_pos",4)&&stack.getTagCompound().hasKey("dimension",99);}
    @Override public EnumActionResult onItemUse(EntityPlayer player,World world,BlockPos pos,EnumHand hand,EnumFacing facing,float x,float y,float z){return use(player,player.getHeldItem(hand),pos,hand);}
    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){ItemStack stack=player.getHeldItem(hand);return new ActionResult<>(use(player,stack,null,hand),stack);}
    private EnumActionResult use(EntityPlayer player,ItemStack stack,BlockPos clicked,EnumHand hand){
        if(player.world.isRemote)return EnumActionResult.SUCCESS;
        if(player.isSneaking()){
            boolean connect=clicked!=null&&allowed(player.world,clicked);
            if(!linked(stack)&&!connect){message(player,"tile.deeperdarker.not_transmittable.name");return EnumActionResult.FAIL;}
            if(clicked!=null&&!player.canPlayerEdit(clicked,EnumFacing.UP,stack))return EnumActionResult.FAIL;
            NBTTagCompound n=stack.hasTagCompound()?stack.getTagCompound():new NBTTagCompound();stack.setTagCompound(n);
            long now=player.world.getTotalWorldTime();String action=connect?"link":"unlink";
            boolean confirmed=LegacyConfig.transmitterConfirmation==0||!linked(stack)||n.getString("dadl_pending").equals(action)&&n.getLong("dadl_confirm_until")>=now&&(!connect||n.getLong("dadl_pending_pos")==clicked.toLong());
            if(!confirmed){n.setString("dadl_pending",action);n.setLong("dadl_confirm_until",now+20L*LegacyConfig.transmitterConfirmation);if(connect)n.setLong("dadl_pending_pos",clicked.toLong());message(player,"item.deeperdarker.sculk_transmitter."+action+"_confirm.name",new TextComponentKeybind("key.use"));return EnumActionResult.SUCCESS;}
            n.removeTag("dadl_pending");n.removeTag("dadl_confirm_until");n.removeTag("dadl_pending_pos");
            if(connect){n.setLong("block_pos",clicked.toLong());n.setInteger("dimension",player.dimension);n.setString("block",player.world.getBlockState(clicked).getBlock().getRegistryName().toString());}
            else{n.removeTag("block_pos");n.removeTag("dimension");n.removeTag("block");}
            message(player,connect?"tile.deeperdarker.linked.name":"tile.deeperdarker.unlinked.name");return EnumActionResult.SUCCESS;
        }
        return open(player,stack,hand)?EnumActionResult.SUCCESS:EnumActionResult.FAIL;
    }
    public static boolean open(EntityPlayer player,ItemStack stack,EnumHand hand){
        if(player.world.isRemote||!(player instanceof EntityPlayerMP)||!linked(stack)||player.isSpectator())return false;
        NBTTagCompound n=stack.getTagCompound();int dimension=n.getInteger("dimension");
        if(!DimensionManager.isDimensionRegistered(dimension))return false;WorldServer target=player.getServer().getWorld(dimension);if(target==null)return false;
        BlockPos pos=BlockPos.fromLong(n.getLong("block_pos"));
        if(pos.getY()<xy177.farmersfuturedelight.core.FFDHeightHooks.minY(target)||pos.getY()>=xy177.farmersfuturedelight.core.FFDHeightHooks.maxYExclusive(target)||!target.getWorldBorder().contains(pos)||!target.isBlockModifiable(player,pos))return false;
        release(player);target.getChunk(pos);
        if(!allowed(target,pos)||!String.valueOf(target.getBlockState(pos).getBlock().getRegistryName()).equals(n.getString("block"))){message(player,"tile.deeperdarker.not_found.name");return false;}
        ForgeChunkManager.Ticket ticket=ForgeChunkManager.requestTicket(DeeperDarkerLegacy.INSTANCE,target,ForgeChunkManager.Type.NORMAL);if(ticket==null)return false;
        // Hold only while its GUI is open. Neighbor halves may be in a second chunk.
        for(int x=(pos.getX()-1)>>4;x<=(pos.getX()+1)>>4;x++)for(int z=(pos.getZ()-1)>>4;z<=(pos.getZ()+1)>>4;z++)ForgeChunkManager.forceChunk(ticket,new ChunkPos(x,z));
        Container previous=player.openContainer;
        boolean used;
        try{used=target.getBlockState(pos).getBlock().onBlockActivated(target,pos,target.getBlockState(pos),player,hand,EnumFacing.SOUTH,.5F,.5F,.5F);}
        catch(RuntimeException failure){ForgeChunkManager.releaseTicket(ticket);throw failure;}
        if(player.openContainer!=previous)SESSIONS.put(player,new Session(player.openContainer,target,pos,n.getString("block"),ticket));else ForgeChunkManager.releaseTicket(ticket);
        return used;
    }
    public static boolean canInteract(boolean original,Object container,EntityPlayer player){
        if(player.world.isRemote)return original;Session session=SESSIONS.get(player);if(session==null||session.container!=container)return original;
        if(player.isDead||!session.world.isBlockLoaded(session.pos)||!String.valueOf(session.world.getBlockState(session.pos).getBlock().getRegistryName()).equals(session.block))return false;
        for(int i=0;i<player.inventory.getSizeInventory();i++){ItemStack stack=player.inventory.getStackInSlot(i);if(linked(stack)){NBTTagCompound n=stack.getTagCompound();if(n.getInteger("dimension")==session.world.provider.getDimension()&&n.getLong("block_pos")==session.pos.toLong()&&n.getString("block").equals(session.block))return true;}}
        return false;
    }
    private static void release(EntityPlayer player){Session old=SESSIONS.remove(player);if(old!=null)ForgeChunkManager.releaseTicket(old.ticket);}
    @SubscribeEvent public static void closed(PlayerContainerEvent.Close event){release(event.getEntityPlayer());}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){release(event.player);}
    private static void message(EntityPlayer player,String key,Object... arguments){
        player.sendStatusMessage(new TextComponentTranslation(key,arguments),true);
    }
    @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public void addInformation(ItemStack stack,World world,List<String> lines,net.minecraft.client.util.ITooltipFlag flags){
        if(!linked(stack)){
            lines.add(net.minecraft.client.resources.I18n.format("tooltips.deeperdarker.sculk_transmitter.not_linked"));
            return;
        }
        NBTTagCompound n=stack.getTagCompound();
        BlockPos pos=BlockPos.fromLong(n.getLong("block_pos"));
        String id=n.getString("block");
        Block block=Block.getBlockFromName(id);
        String name=block==null?id:net.minecraft.client.resources.I18n.format(block.getTranslationKey()+".name");
        lines.add(net.minecraft.client.resources.I18n.format("tooltips.deeperdarker.sculk_transmitter.linked",name));
        lines.add(net.minecraft.client.resources.I18n.format("tooltips.deeperdarker.sculk_transmitter.location",pos.getX(),pos.getY(),pos.getZ()));
        lines.add(net.minecraft.client.resources.I18n.format("tooltips.deeperdarker.sculk_transmitter.location_advanced",n.getInteger("dimension")));
    }
    private static final class Session {
        final Container container;final WorldServer world;final BlockPos pos;final String block;final ForgeChunkManager.Ticket ticket;
        Session(Container c,WorldServer w,BlockPos p,String b,ForgeChunkManager.Ticket ticket){container=c;world=w;pos=p;block=b;this.ticket=ticket;}
    }
}
