package com.kyanite.deeperdarker.legacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraftforge.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Widen only vanilla flight checks to accept Soul Elytra, preserving other elytra mods. */
public final class ElytraTransformer implements IClassTransformer {
    @Override public byte[] transform(String name,String transformed,byte[] bytes){
        if(bytes==null||!transformed.equals("net.minecraft.entity.EntityLivingBase")&&!transformed.equals("net.minecraft.network.NetHandlerPlayServer")&&!transformed.equals("net.minecraft.client.entity.EntityPlayerSP"))return bytes;
        ClassNode node=new ClassNode(Opcodes.ASM5);new ClassReader(bytes).accept(node,0);int count=0;
        for(MethodNode method:node.methods)for(AbstractInsnNode instruction:method.instructions.toArray())if(instruction instanceof MethodInsnNode){
            MethodInsnNode usable=(MethodInsnNode)instruction;
            if(usable.getOpcode()!=Opcodes.INVOKESTATIC||!FMLDeobfuscatingRemapper.INSTANCE.map(usable.owner).equals("net/minecraft/item/ItemElytra")||!usable.desc.endsWith(")Z"))continue;
            AbstractInsnNode prior=usable.getPrevious();
            for(int i=0;i<8&&prior!=null;i++,prior=prior.getPrevious())if(prior instanceof FieldInsnNode&&prior.getOpcode()==Opcodes.GETSTATIC){
                FieldInsnNode field=(FieldInsnNode)prior;
                if(FMLDeobfuscatingRemapper.INSTANCE.map(field.owner).equals("net/minecraft/init/Items")){
                    method.instructions.insertBefore(field,new MethodInsnNode(Opcodes.INVOKESTATIC,"com/kyanite/deeperdarker/legacy/content/SoulElytra","vanillaFlightItem","("+field.desc+")"+field.desc,false));count++;break;
                }
            }
        }
        if(count!=1)throw new IllegalStateException("Expected one vanilla Soul Elytra flight gate in "+transformed+", found "+count);
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
    }
}
