package za.co.neroland.neroarcade.client.render;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
//? if <26.4 {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.client.screen.ScreenPixels;
import za.co.neroland.neroarcade.client.screen.ScreenRenderer;
import za.co.neroland.neroarcade.client.screen.ThemePalettes;

/**
 * One 128x128 dynamic texture showing a {@link ScreenRenderer} frame (the 64x64 logical screen at 2x, sampled
 * nearest-neighbour, scanlines optional). Created on first upload, registered with the texture manager under a
 * fixed id, re-uploaded only when the frame's checksum or the look changed. Render thread only. CLIENT-ONLY.
 */
public final class ScreenTexture {

    private final Identifier id;
    //? if >=26.4 {
    // 26.4 has no DynamicTexture: a GPU texture plus a CPU image, registered through an external texture provider.
    private net.minecraft.client.renderer.texture.@Nullable TextureResources texture;
    private @Nullable NativeImage image;
    //?} else {
    /*private @Nullable DynamicTexture texture;
    *///?}
    private long lastChecksum;
    private ThemePalettes.@Nullable Theme lastTheme;
    private boolean lastScanlines;
    private boolean lastCutout;
    private int uploads;

    public ScreenTexture(Identifier id) {
        this.id = id;
    }

    public Identifier id() {
        return id;
    }

    /** Uploads the renderer's current frame if it differs from what the GPU has. */
    public void upload(ScreenRenderer renderer, ThemePalettes.Theme theme, boolean scanlines) {
        upload(renderer, theme, scanlines, false);
    }

    /** As above; {@code cutout} leaves palette index 0 transparent. */
    public void upload(ScreenRenderer renderer, ThemePalettes.Theme theme, boolean scanlines, boolean cutout) {
        long checksum = renderer.checksum();
        //? if >=26.4 {
        net.minecraft.client.renderer.texture.TextureResources current = texture;
        //?} else {
        /*DynamicTexture current = texture;
        *///?}
        if (current != null && checksum == lastChecksum && theme == lastTheme && scanlines == lastScanlines
                && cutout == lastCutout) {
            return;
        }
        //? if >=26.4 {
        if (current == null) {
            int size = ScreenPixels.TEXTURE;
            com.mojang.renderpearl.api.device.GpuDevice device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
            com.mojang.renderpearl.api.textures.GpuTexture gpu = device.createTexture(id.toString(),
                    com.mojang.renderpearl.api.textures.GpuTexture.USAGE_COPY_DST
                            | com.mojang.renderpearl.api.textures.GpuTexture.USAGE_TEXTURE_BINDING,
                    com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, size, size, 1, 1);
            current = new net.minecraft.client.renderer.texture.TextureResources(gpu, device.createTextureView(gpu),
                    com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
                            .getRepeat(com.mojang.renderpearl.api.textures.FilterMode.NEAREST));
            Minecraft.getInstance().getTextureManager().registerProvider(id,
                    new net.minecraft.client.renderer.texture.ExternalTextureProvider(current));
            texture = current;
            image = new NativeImage(size, size, false);
        }
        NativeImage image = this.image;
        //?} else if >=1.21.5 {
        /*if (current == null) {
            current = new DynamicTexture(id::toString, ScreenPixels.TEXTURE, ScreenPixels.TEXTURE, false);
            Minecraft.getInstance().getTextureManager().register(id, current);
            texture = current;
        }
        NativeImage image = current.getPixels();
        *///?} else {
        /*if (current == null) {
            current = new DynamicTexture(ScreenPixels.TEXTURE, ScreenPixels.TEXTURE, false);
            Minecraft.getInstance().getTextureManager().register(id, current);
            texture = current;
        }
        NativeImage image = current.getPixels();
        *///?}
        byte[] pixels = renderer.pixels();
        for (int ty = 0; ty < ScreenPixels.TEXTURE; ty++) {
            for (int tx = 0; tx < ScreenPixels.TEXTURE; tx++) {
                //? if >=1.21.2 {
                image.setPixel(tx, ty, cutout ? ScreenPixels.cutout(pixels, theme, tx, ty)
                        : ScreenPixels.texel(pixels, theme, scanlines, tx, ty));
                //?} else {
                /*// 1.21.1's NativeImage takes ABGR; texel(..) is ARGB, so swap red and blue.
                int argb = cutout ? ScreenPixels.cutout(pixels, theme, tx, ty)
                        : ScreenPixels.texel(pixels, theme, scanlines, tx, ty);
                image.setPixelRGBA(tx, ty, (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16));
                *///?}
            }
        }
        //? if >=26.4 {
        image.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(),
                current.texture());
        //?} else {
        /*current.upload();
        *///?}
        uploads++;
        ArcadeBerStats.upload();
        lastChecksum = checksum;
        lastTheme = theme;
        lastScanlines = scanlines;
        lastCutout = cutout;
    }

    /** True once something was uploaded. */
    public boolean ready() {
        return texture != null;
    }

    /** Uploads so far (the budget readout). */
    public int uploads() {
        return uploads;
    }

    /** Forces the next upload (a new screen took this texture). */
    public void invalidate() {
        lastTheme = null;
    }

    /** Frees the GPU texture. */
    public void close() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(id);
            //? if >=26.4 {
            texture.close();
            if (image != null) {
                image.close();
                image = null;
            }
            //?}
            texture = null;
        }
        lastTheme = null;
    }
}
