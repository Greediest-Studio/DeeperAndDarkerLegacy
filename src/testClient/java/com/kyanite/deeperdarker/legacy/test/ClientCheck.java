package com.kyanite.deeperdarker.legacy.test;

import com.google.gson.GsonBuilder;
import com.kyanite.deeperdarker.legacy.content.*;
import com.kyanite.deeperdarker.legacy.client.SourceModel;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid="dadl_client_check",version="test",clientSideOnly=true,dependencies="required-after:deeperdarker")
public final class ClientCheck {
    private boolean done;private int ticks;
    @Mod.EventHandler public void loaded(FMLLoadCompleteEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event)throws Exception {
        Minecraft mc=Minecraft.getMinecraft();
        if(done||event.phase!=TickEvent.Phase.END||!(mc.currentScreen instanceof GuiMainMenu)||++ticks<10)return;
        done=true;Set<String> errors=new LinkedHashSet<>();Map<String,Object> report=new LinkedHashMap<>();int states=0;
        try {
            IBakedModel missing=mc.getRenderItem().getItemModelMesher().getModelManager().getMissingModel();
            for(Block block:Content.BLOCKS.values())for(IBlockState state:block.getBlockState().getValidStates()){
                if(state.getRenderType()!=EnumBlockRenderType.MODEL)continue;
                states++;IBakedModel model=mc.getBlockRendererDispatcher().getBlockModelShapes().getModelForState(state);
                if(model==missing)errors.add("Missing block model: "+state);else quads(model,state,"Block "+state,errors);
            }
            for(Item item:Content.ITEMS.values()){
                IBakedModel model=mc.getRenderItem().getItemModelWithOverrides(item.getDefaultInstance(),null,null);
                if(model==missing)errors.add("Missing item model: "+item.getRegistryName());else if(!model.isBuiltInRenderer())quads(model,null,"Item "+item.getRegistryName(),errors);
            }
            for(String model:SourceData.read("meshes.json").entrySet().stream().map(java.util.Map.Entry::getKey).toArray(String[]::new))new SourceModel(model,SourceModel.firstMethod(model));
            for(Class<? extends net.minecraft.entity.Entity> type:com.kyanite.deeperdarker.legacy.entity.EntityContent.TYPES.values()){
                if(!mc.getRenderManager().entityRenderMap.containsKey(type))errors.add("Missing entity renderer: "+type.getName());
            }
            fountain(mc,errors);
            statue(mc,errors);
            for(String soul:new String[]{"patience","fortitude","corruption","purity","virtue"}){
                ItemStack stack=new ItemStack(Content.item(soul+"_soul"));
                if(stack.getDisplayName().equals(stack.getTranslationKey()+".name"))errors.add("Untranslated soul item: "+soul);
            }
        }catch(Throwable error){error.printStackTrace();errors.add(error.toString());}
        report.put("blockStates",states);report.put("items",Content.ITEMS.size());report.put("errors",errors);
        Path file=Paths.get(System.getProperty("dadl.client.output"));Files.createDirectories(file.getParent());Files.write(file,new GsonBuilder().setPrettyPrinting().create().toJson(report).getBytes(StandardCharsets.UTF_8));mc.shutdown();
    }
    private static void quads(IBakedModel model,IBlockState state,String label,Set<String> errors){
        if(model.getParticleTexture().getIconName().equals("missingno"))errors.add("Missing particle texture: "+label);
        for(EnumFacing side:EnumFacing.values())for(BakedQuad quad:model.getQuads(state,side,0))if(quad.getSprite().getIconName().equals("missingno"))errors.add("Missing texture: "+label);
        for(BakedQuad quad:model.getQuads(state,null,0))if(quad.getSprite().getIconName().equals("missingno"))errors.add("Missing texture: "+label);
    }
    private static void statue(Minecraft mc,Set<String> errors){
        final int[] particles={0};
        net.minecraft.client.multiplayer.WorldClient world=new net.minecraft.client.multiplayer.WorldClient(null,
                new net.minecraft.world.WorldSettings(1,net.minecraft.world.GameType.CREATIVE,false,false,net.minecraft.world.WorldType.FLAT),0,net.minecraft.world.EnumDifficulty.NORMAL,mc.profiler){
            @Override public void spawnParticle(EnumParticleTypes type,double x,double y,double z,double dx,double dy,double dz,int... args){
                if(type==EnumParticleTypes.PORTAL)particles[0]++;
            }
        };
        Block statue=Content.block("return_statue");
        for(IBlockState state:statue.getBlockState().getValidStates()){
            int before=particles[0];
            statue.randomDisplayTick(state,world,new net.minecraft.util.math.BlockPos(8,64,8),new Random(1));
            int expected=state.getValue(MazeBlocks.Statue.ENABLED)?2:0;
            if(particles[0]-before!=expected)errors.add("Return statue particle toggle: "+state);
        }
    }
    private static void fountain(Minecraft mc,Set<String> errors)throws Exception {
        for(String name:new String[]{"beam","beam_light"})try(net.minecraft.client.resources.IResource resource=mc.getResourceManager().getResource(Content.id("textures/entity/dark_fountain/"+name+".png"))){
            if(javax.imageio.ImageIO.read(resource.getInputStream())==null)errors.add("Unreadable fountain texture: "+name);
        }
        net.minecraft.client.multiplayer.WorldClient world=new net.minecraft.client.multiplayer.WorldClient(null,
                new net.minecraft.world.WorldSettings(1,net.minecraft.world.GameType.CREATIVE,false,false,net.minecraft.world.WorldType.FLAT),0,net.minecraft.world.EnumDifficulty.NORMAL,mc.profiler);
        DarkFountain.Fountain tile=new DarkFountain.Fountain();
        net.minecraft.nbt.NBTTagCompound tag=new net.minecraft.nbt.NBTTagCompound();tag.setInteger("x",8);tag.setInteger("y",64);tag.setInteger("z",8);
        tag.setInteger("fountain_ticks_left",30);tag.setInteger("beam_blocks_up",4);tag.setInteger("beam_blocks_down",3);tile.readFromNBT(tag);tile.setWorld(world);
        net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher dispatcher=net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance;
        net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer<DarkFountain.Fountain> renderer=dispatcher.getRenderer(tile);
        if(renderer==null){errors.add("Missing dark fountain renderer");return;}
        net.minecraft.entity.Entity previous=mc.getRenderViewEntity();net.minecraft.client.renderer.texture.TextureManager previousTextures=dispatcher.renderEngine;
        net.minecraft.entity.passive.EntityPig camera=new net.minecraft.entity.passive.EntityPig(world);camera.setPosition(8,66,12);camera.prevPosX=8;camera.prevPosY=66;camera.prevPosZ=12;
        try {
            mc.setRenderViewEntity(camera);dispatcher.renderEngine=mc.getTextureManager();
            for(int i=0;i<16&&org.lwjgl.opengl.GL11.glGetError()!=org.lwjgl.opengl.GL11.GL_NO_ERROR;i++){}
            renderer.render(tile,0,0,0,.5F,-1,1);
            tile.update();renderer.render(tile,0,0,0,.5F,-1,1);
            int error=org.lwjgl.opengl.GL11.glGetError();if(error!=org.lwjgl.opengl.GL11.GL_NO_ERROR)errors.add("Fountain OpenGL error: "+error);
            if(!org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK))errors.add("Fountain left depth writes disabled");
            net.minecraft.client.renderer.Tessellator.getInstance().getBuffer().begin(org.lwjgl.opengl.GL11.GL_QUADS,net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION);
            net.minecraft.client.renderer.Tessellator.getInstance().draw();
        }finally{mc.setRenderViewEntity(previous);dispatcher.renderEngine=previousTextures;}
    }
}
