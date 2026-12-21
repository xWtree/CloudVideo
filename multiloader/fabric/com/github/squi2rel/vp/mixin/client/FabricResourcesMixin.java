package com.github.squi2rel.vp.mixin.client;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ReloadableResourceManager.class)
abstract class FabricResourcesMixin {
    @Shadow @Final private PackType type;

    // 只有 Loader 时也要让游戏读取模组的字形、贴图和着色器。已安装资源加载模块时由它接管。
    @ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true)
    private List<PackResources> cloudvideo$clientAssets(List<PackResources> packs) {
        if (type != PackType.CLIENT_RESOURCES) return packs;
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("fabric-resource-loader-v0") || loader.isModLoaded("fabric-resource-loader-v1")
                || packs.stream().anyMatch(pack -> "videoplayer".equals(pack.packId()))) return packs;

        var root = loader.getModContainer("videoplayer").orElseThrow().getRootPaths().stream()
                .filter(path -> Files.isDirectory(path.resolve("assets/cloudvideo"))).findFirst();
        if (root.isEmpty()) return packs;
        var info = new PackLocationInfo("videoplayer", Component.literal("CloudVideo"),
                PackSource.BUILT_IN, Optional.empty());
        // 复制列表，保留玩家资源包的覆盖优先级。文件系统由 Loader 管理。
        var result = new ArrayList<>(packs);
        result.add(0, new PathPackResources(info, root.get()));
        return result;
    }
}
