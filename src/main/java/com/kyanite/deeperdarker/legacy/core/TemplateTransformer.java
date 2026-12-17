package com.kyanite.deeperdarker.legacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Preprocess only our NBT; composes with ASL's palette hook without replacing its calls. */
public final class TemplateTransformer implements IClassTransformer {
    @Override public byte[] transform(String name,String transformed,byte[] bytes){
        if(bytes!=null&&"xy177.farmersfuturedelight.common.worldgen.FFDStructureProcessors".equals(transformed))return processor(bytes);
        if(bytes==null||!"xy177.farmersfuturedelight.common.worldgen.FFDJigsawPlacement".equals(transformed))return bytes;
        ClassNode node=new ClassNode(Opcodes.ASM5);new ClassReader(bytes).accept(node,0);int patched=0;MethodNode parseWrapper=null;
        for(MethodNode method:node.methods){
            Type[] args=Type.getArgumentTypes(method.desc);
            if(method.name.equals("parseFinalState")&&args.length==1&&args[0].getDescriptor().equals("Ljava/lang/String;")
                    &&Type.getReturnType(method.desc).getDescriptor().equals("Lnet/minecraft/block/state/IBlockState;")){
                method.name="dadl$originalParseFinalState";
                MethodNode wrapper=new MethodNode(Opcodes.ACC_PUBLIC|Opcodes.ACC_STATIC,"parseFinalState",method.desc,null,null);
                wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));
                wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"com/kyanite/deeperdarker/legacy/world/TemplateData","rawOreFallback",method.desc,false));
                wrapper.instructions.add(new InsnNode(Opcodes.DUP));LabelNode original=new LabelNode();
                wrapper.instructions.add(new JumpInsnNode(Opcodes.IFNULL,original));wrapper.instructions.add(new InsnNode(Opcodes.ARETURN));
                wrapper.instructions.add(original);wrapper.instructions.add(new FrameNode(Opcodes.F_SAME1,0,null,1,new Object[]{"net/minecraft/block/state/IBlockState"}));wrapper.instructions.add(new InsnNode(Opcodes.POP));wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));
                wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,node.name,"dadl$originalParseFinalState",method.desc,false));wrapper.instructions.add(new InsnNode(Opcodes.ARETURN));parseWrapper=wrapper;patched++;
            }
            if(!(method.name.equals("readTemplate")||method.name.equals("loadTemplate"))
                    ||args.length!=3||!args[1].getDescriptor().equals("Ljava/io/File;"))continue;
            for(AbstractInsnNode i:method.instructions.toArray())if(i instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)i;Type[] parameters=Type.getArgumentTypes(call.desc);Type result=Type.getReturnType(call.desc);
                if(call.getOpcode()==Opcodes.INVOKESTATIC&&parameters.length==2&&parameters[0].getDescriptor().equals("Ljava/io/DataInput;")&&result.getSort()==Type.OBJECT){
                    InsnList hook=new InsnList();hook.add(new VarInsnNode(Opcodes.ALOAD,2));hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"com/kyanite/deeperdarker/legacy/world/TemplateData","prepare","("+result.getDescriptor()+args[2].getDescriptor()+")"+result.getDescriptor(),false));method.instructions.insert(call,hook);patched++;
                }
            }
        }
        if(parseWrapper!=null)node.methods.add(parseWrapper);
        if(patched!=2)throw new IllegalStateException("DADL expected one FFD template NBT loader and final-state hook, found "+patched);
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
    }
    private byte[] processor(byte[] bytes){
        ClassNode node=new ClassNode(Opcodes.ASM5);new ClassReader(bytes).accept(node,0);MethodNode original=null;
        for(MethodNode m:node.methods)if(m.name.equals("predicate")&&m.desc.equals("(Lcom/google/gson/JsonObject;)Ljava/util/function/BiPredicate;"))original=m;
        if(original==null)throw new IllegalStateException("Missing FFD structure predicate adapter");
        original.name="dadl$originalPredicate";
        MethodNode wrapper=new MethodNode(Opcodes.ACC_PRIVATE|Opcodes.ACC_STATIC,"predicate",original.desc,null,null);LabelNode fallback=new LabelNode();
        wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"com/kyanite/deeperdarker/legacy/world/TemplateData","extraPredicate",original.desc,false));wrapper.instructions.add(new InsnNode(Opcodes.DUP));wrapper.instructions.add(new JumpInsnNode(Opcodes.IFNULL,fallback));wrapper.instructions.add(new InsnNode(Opcodes.ARETURN));
        wrapper.instructions.add(fallback);wrapper.instructions.add(new FrameNode(Opcodes.F_SAME1,0,null,1,new Object[]{"java/util/function/BiPredicate"}));wrapper.instructions.add(new InsnNode(Opcodes.POP));wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,node.name,original.name,original.desc,false));wrapper.instructions.add(new InsnNode(Opcodes.ARETURN));node.methods.add(wrapper);
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
    }
}
