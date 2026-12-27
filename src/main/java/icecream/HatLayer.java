package icecream;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class HatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public HatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (!IceCreamClient.enabled[5] || state.isInvisible || mc.player == null || state.id != mc.player.getId()) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        collector.submitCustomGeometry(pose,
                RenderTypes.entityCutoutNoCull(Identifier.withDefaultNamespace("textures/misc/white.png")),
                (matrix, buffer) -> {
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * i / 8, b = Math.PI * (i + 1) / 8;
                        float[][] points = {
                                {0, -0.78f, 0}, {0, -0.78f, 0},
                                {(float) Math.cos(b) * 0.6f, -0.47f, (float) Math.sin(b) * 0.6f},
                                {(float) Math.cos(a) * 0.6f, -0.47f, (float) Math.sin(a) * 0.6f}};
                        int color = i % 2 == 0 ? 0xFFD9B66F : 0xFFCBA45C;
                        for (float[] p : points) {
                            buffer.addVertex(matrix, p[0], p[1], p[2]).setColor(color).setUv(0, 0)
                                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix, 0, -1, 0);
                        }
                    }
                });
        pose.popPose();
    }
}
