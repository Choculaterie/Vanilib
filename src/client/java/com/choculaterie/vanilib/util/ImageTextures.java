package com.choculaterie.vanilib.util;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ImageTextures {
    private static final Map<Identifier, TextureResources> TEXTURES = new ConcurrentHashMap<>();

    private ImageTextures() {
    }

    public static Identifier register(Identifier id, NativeImage image) {
        TextureResources texture;
        try (image) {
            texture = TextureResources.from2dImage(id::toString, image);
        }
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
        TextureResources previous = TEXTURES.put(id, texture);
        if (previous != null) {
            previous.close();
        }
        return id;
    }

    public static void release(Identifier id) {
        if (id == null) {
            return;
        }
        Minecraft.getInstance().getTextureManager().release(id);
        TextureResources texture = TEXTURES.remove(id);
        if (texture != null) {
            texture.close();
        }
    }
}
