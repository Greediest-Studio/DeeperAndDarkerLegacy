package com.kyanite.deeperdarker.legacy.client;

import com.kyanite.deeperdarker.legacy.PlayerActions;
import com.kyanite.deeperdarker.legacy.content.*;
import net.minecraft.client.*;
import net.minecraft.client.model.ModelElytra;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="deeperdarker",value=Side.CLIENT)
public final class EquipmentRenderers {
    public static final KeyBinding BOOST=new KeyBinding("key.deeperdarker.boost",org.lwjgl.input.Keyboard.KEY_B,"key.categories.deeperdarker");
    public static final KeyBinding TRANSMIT=new KeyBinding("key.deeperdarker.transmit",org.lwjgl.input.Keyboard.KEY_V,"key.categories.deeperdarker");
    public static void init(){
        net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(BOOST);
        net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(TRANSMIT);
        java.util.Set<Render<?>> renderers=new java.util.HashSet<>(Minecraft.getMinecraft().getRenderManager().entityRenderMap.values());renderers.addAll(Minecraft.getMinecraft().getRenderManager().getSkinMap().values());
        for(Render<?> renderer:renderers)if(renderer instanceof RenderLivingBase)((RenderLivingBase)renderer).addLayer(new Wings((RenderLivingBase)renderer));
    }
    @SubscribeEvent public static void keys(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getMinecraft();
        if(mc.player==null||mc.currentScreen!=null)return;
        if(BOOST.isPressed())PlayerActions.CHANNEL.sendToServer(new PlayerActions.Action(0));
        if(TRANSMIT.isPressed())PlayerActions.CHANNEL.sendToServer(new PlayerActions.Action(1));
    }
    private static final class Wings implements LayerRenderer<EntityLivingBase>{
        final RenderLivingBase<?> renderer;final ModelElytra model=new ModelElytra();Wings(RenderLivingBase<?> renderer){this.renderer=renderer;}
        @Override public void doRenderLayer(EntityLivingBase e,float swing,float amount,float partial,float age,float yaw,float pitch,float scale){
            ItemStack stack=e.getItemStackFromSlot(EntityEquipmentSlot.CHEST);if(!(stack.getItem() instanceof SoulElytra))return;
            renderer.bindTexture(Content.id("textures/entity/soul_elytra.png"));GlStateManager.pushMatrix();GlStateManager.color(1,1,1,1);GlStateManager.translate(0,0,.125);
            model.setRotationAngles(swing,amount,age,yaw,pitch,scale,e);model.render(e,swing,amount,age,yaw,pitch,scale);GlStateManager.popMatrix();
        }
        @Override public boolean shouldCombineTextures(){return false;}
    }
}
