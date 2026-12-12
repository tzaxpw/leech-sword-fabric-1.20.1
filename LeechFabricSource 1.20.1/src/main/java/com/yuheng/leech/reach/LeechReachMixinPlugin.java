package com.yuheng.leech.reach;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Select one distance provider so the sword's bonus cannot be counted twice. */
public final class LeechReachMixinPlugin implements IMixinConfigPlugin {
    static boolean useMixin(String mixinClassName, boolean hasReachEntityAttributes) {
        return mixinClassName.endsWith(".ReachEntityAttributesMixin") == hasReachEntityAttributes;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return useMixin(mixinClassName, FabricLoader.getInstance().isModLoaded("reach-entity-attributes"));
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixinInfo) {}
}
