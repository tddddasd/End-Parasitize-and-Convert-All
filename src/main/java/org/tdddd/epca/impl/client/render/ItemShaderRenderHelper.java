package org.tdddd.epca.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.tdddd.epca.impl.events.render.ItemRenderRegistry;

public final class ItemShaderRenderHelper {

    private ItemShaderRenderHelper() {
    }

    public static void drawBinding(ItemLayerBinding binding, ItemStack stack, ItemDisplayContext ctx,
                                   PoseStack poseStack, MultiBufferSource buffer,
                                   int packedLight, int packedOverlay, boolean lateRender) {
        if (binding == null || stack == null || stack.isEmpty()) {
            return;
        }
        IItemShaderLayer layer = binding.layer();
        ItemLayerConfig config = binding.config();

        ShaderInstance shader = layer.shader();
        if (shader == null) {

            return;
        }

        if (!layer.prepare(stack, config, ctx, lateRender)) {
            return;
        }

        applyCustomUniforms(config, stack, shader);

        Minecraft mc = Minecraft.getInstance();
        TextureAtlas atlas = mc.getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);

        ResourceLocation mask = layer.maskTexture(stack, config);
        if (mask == null) {
            mask = ItemRenderRegistry.defaultMaskFor(stack);
        }
        TextureAtlasSprite sprite = atlas.getSprite(mask);

        ItemShaderRenderTypes types = layer.renderTypes();
        RenderType renderType = lateRender ? types.lateFor(ctx) : types.immediate();

        VertexConsumer consumer = buffer.getBuffer(renderType);
        mc.getItemRenderer().renderQuadList(poseStack, consumer, ItemShaderBakery.quads(sprite),
                stack, packedLight, packedOverlay);

        if (!lateRender && buffer instanceof MultiBufferSource.BufferSource bufferSource) {

            bufferSource.endBatch(renderType);
        }
    }

    private static void applyCustomUniforms(ItemLayerConfig config, ItemStack stack, ShaderInstance shader) {
        var shaper = config.uniformShaper();
        if (shaper != null) {
            try {
                shaper.accept(stack, shader);
            } catch (Exception ignored) {

            }
        }
    }

    public static ResourceLocation itemTexture(ItemStack stack) {
        ResourceLocation itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId == null) {
            return ResourceLocation.fromNamespaceAndPath("minecraft", "item/missingno");
        }
        return ResourceLocation.fromNamespaceAndPath(itemId.getNamespace(), "item/" + itemId.getPath());
    }
}
