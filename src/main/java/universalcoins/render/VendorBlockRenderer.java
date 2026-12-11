package universalcoins.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;
import universalcoins.tileentity.TileVendorBlock;

public class VendorBlockRenderer extends TileEntitySpecialRenderer<TileVendorBlock> {
    @Override
    public void render(TileVendorBlock vendor, double x, double y, double z, float partialTicks, int destroyStage,
            float alpha) {
        ItemStack stack = vendor.getSellItem();
        if (stack.isEmpty() || vendor.getWorld() == null) {
            return;
        }
        Minecraft client = Minecraft.getMinecraft();
        RenderItem renderer = client.getRenderItem();
        IBakedModel model = renderer.getItemModelWithOverrides(stack, vendor.getWorld(), null);
        if (model == client.getBlockRendererDispatcher().getBlockModelShapes().getModelManager().getMissingModel()) {
            return;
        }

        float time = client.player == null ? partialTicks : client.player.ticksExisted + partialTicks;
        float groundScale = model.getItemCameraTransforms().getTransform(TransformType.GROUND).scale.y;
        float height = 0.25F + 0.25F * groundScale + MathHelper.sin(time / 10.0F) * 0.1F;

        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        ITextureObject atlas = client.getTextureManager().getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        atlas.setBlurMipmap(false, false);
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        try {
            RenderHelper.enableStandardItemLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
            GlStateManager.translate(x + 0.5, y + height, z + 0.5);
            GlStateManager.rotate(time * 2.864789F, 0.0F, 1.0F, 0.0F);
            renderer.renderItem(stack, ForgeHooksClient.handleCameraTransforms(model, TransformType.GROUND, false));
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            atlas.restoreLastBlurMipmap();
        }
    }
}
