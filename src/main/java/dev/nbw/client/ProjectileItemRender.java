package dev.nbw.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 把"物品模型"当成飞行的投射物来画（2026-12-02 抽出来的公共工具）。
 *
 * <p>石矛和绳索箭都用这一套：不建 3D 模型，直接画物品贴图，但让贴图里的<b>对角线</b>对准飞行方向
 * （这些武器贴图都是 45° 斜放的，所以先绕本地 Z 转 45° 把"矛/箭身"摆到 +Y，再把 +Y 对齐速度）。
 *
 * <p><b>为什么画两片（十字）</b>：物品模型是一片平面四边形，只看侧面积它才有厚度；只画一片时，
 * 从正后方（投掷者最常看到的视角）会变成一条线消失。绕长轴再画一片，任何角度都至少有一片可见。
 */
public final class ProjectileItemRender {

	/** 这些物品贴图都是 45° 斜放：先把它转到本地 +Y。 */
	private static final float ART_DIAGONAL_DEG = 45.0f;

	private static final Vector3f UP = new Vector3f(0.0f, 1.0f, 0.0f);

	private ProjectileItemRender() {
	}

	/**
	 * @param stack           要画的物品（决定贴图）
	 * @param velocity        飞行速度；长度接近 0 时按"平躺"处理（插住/浮着）
	 * @param scale           缩放（物品模型是 1×1 格）
	 * @param liftY           抬高量（实体原点在碰撞箱底面）
	 */
	public static void renderCross(ItemStack stack, World world, Vec3d velocity, float scale, float liftY,
			MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		ItemRenderer itemRenderer = MinecraftClient.getInstance().getItemRenderer();
		BakedModel model = itemRenderer.getModel(stack, world, null, 0);

		Vector3f dir = velocity.lengthSquared() < 0.01
				? new Vector3f(1.0f, 0.0f, 0.0f)   // 静止：平躺，别指向天上
				: new Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z).normalize();

		matrices.push();
		matrices.translate(0.0, liftY, 0.0);
		matrices.multiply(new Quaternionf().rotationTo(UP, dir));   // 本地 +Y → 飞行方向
		for (int pass = 0; pass < 2; pass++) {
			matrices.push();
			if (pass == 1) {
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90));   // 绕长轴再画一片
			}
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(ART_DIAGONAL_DEG));   // 贴图对角 → +Y
			matrices.scale(scale, scale, scale);
			itemRenderer.renderItem(stack, ModelTransformationMode.NONE, false, matrices, vertexConsumers,
					light, OverlayTexture.DEFAULT_UV, model);
			matrices.pop();
		}
		matrices.pop();
	}
}
