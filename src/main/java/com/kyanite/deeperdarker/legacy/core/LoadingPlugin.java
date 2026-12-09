package com.kyanite.deeperdarker.legacy.core;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("Deeper And Darker Legacy Hooks")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1003)
@IFMLLoadingPlugin.TransformerExclusions("com.kyanite.deeperdarker.legacy.core.")
public final class LoadingPlugin implements IFMLLoadingPlugin {
    @Override public String[] getASMTransformerClass(){return new String[]{"com.kyanite.deeperdarker.legacy.core.EffectTransformer","com.kyanite.deeperdarker.legacy.core.TemplateTransformer","com.kyanite.deeperdarker.legacy.core.ElytraTransformer","com.kyanite.deeperdarker.legacy.core.ContainerTransformer","com.kyanite.deeperdarker.legacy.core.SpawnEggTransformer"};}
    @Override public String getModContainerClass(){return null;}
    @Override public String getSetupClass(){return null;}
    @Override public String getAccessTransformerClass(){return null;}
    @Override public void injectData(Map<String,Object> data){}
}
