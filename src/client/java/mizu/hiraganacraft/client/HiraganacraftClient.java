package mizu.hiraganacraft.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

public class HiraganacraftClient implements ClientModInitializer {
    public static final String MOD_ID = "hiraganacraft";

    @Override
    public void onInitializeClient() {
        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(
                        ResourceLocation.fromNamespaceAndPath(MOD_ID, "hiragana_lang"),
                        container,
                        ResourcePackActivationType.ALWAYS_ENABLED
                )
        );
    }
}
