package com.nosiphus.nosifix.mixin;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class NosiFixNeoForgePlugin implements IMixinConfigPlugin {

    private static final Logger LOGGER = LoggerFactory.getLogger("NosiFix");

    private record PatchRule(String mixinShortName, String modId, @Nullable String maxAffectedVersion) {}

    private static final Map<String, PatchRule> PATCH_RULES = Map.of(
            //Chisels and Bits Pack Loading Order Fix
            ".chiselsandbits.AddPackFindersEventHandlerMixin",  new PatchRule("AddPackFindersEventHandlerMixin", "chiselsandbits", null),

            //WTHIT Capability Provider Fix - Patched in WTHIT 12.10.3
            ".wthit.EnergyCapabilityProviderMixin", new PatchRule("EnergyCapabilityProviderMixin", "wthit", "12.10.2"),
            ".wthit.FluidCapabilityProviderMixin",  new PatchRule("FluidCapabilityProviderMixin", "wthit", "12.10.2"),
            ".wthit.ItemCapabilityProviderMixin",   new PatchRule("ItemCapabilityProviderMixin", "wthit", "12.10.2")
    );

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        PatchRule rule = null;
        for (var entry : PATCH_RULES.entrySet()) {
            if (mixinClassName.endsWith(entry.getKey())) {
                rule = entry.getValue();
                break;
            }
        }

        if (rule == null) {
            return true;
        }

        ModFileInfo modInfo = LoadingModList.get().getModFileById(rule.modId());
        if (modInfo == null) {
            return false;
        }

        String installedStr = modInfo.versionString();

        if (rule.maxAffectedVersion() == null || rule.maxAffectedVersion().isBlank()) {
            LOGGER.info("Applying {} for mod {}. This issue has not been patched in a newer release.", rule.mixinShortName(), rule.modId());
            return true;
        }

        DefaultArtifactVersion installed = new DefaultArtifactVersion(installedStr);
        DefaultArtifactVersion maxAffected = new DefaultArtifactVersion(rule.maxAffectedVersion());

        if (installed.compareTo(maxAffected) <= 0) {
            LOGGER.info("Applying {} for mod {}. This issue has been patched in releases newer than but not including {}.", rule.mixinShortName(), rule.modId(), rule.maxAffectedVersion());
            return true;
        } else {
            LOGGER.info("Skipping {} for mod {}. This issue affects versions {} and earlier.", rule.mixinShortName(), rule.modId(), rule.maxAffectedVersion());
            return false;
        }
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
