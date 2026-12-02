package dev.nbw.client;

import dev.nbw.combat.RopeArrowEntity;
import dev.nbw.content.NbwContent;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/**
 * 绳索箭的渲染（2026-12-02 新增）：与石矛同一套"物品贴图 + 按速度摆正 + 两片十字"，
 * 只是更短（×1.1）且贴图是 {@code nbw:item/rope_arrow}。
 */
public class RopeArrowRenderer extends EntityRenderer<RopeArrowEntity> {

	/** {@code EntityRenderer#getTexture} 在 1.21.1 仍是抽象方法，物品模型渲染不会取它。 */
	private static final Identifier UNUSED_TEXTURE = Identifier.ofVanilla("textures/entity/chest/normal.png");

	/** 箭比矛短：物品模型 1×1 格，×1.1 看起来约 1.4 格长。 */
	private static final float SCALE = 1.1f;

	public RopeArrowRenderer(EntityRendererFactory.Context context) {
		super(context);
		this.shadowRadius = 0.15f;
	}

	@Override
	public void render(RopeArrowEntity entity, float yaw, float tickDelta, MatrixStack matrices,
			VertexConsumerProvider vertexConsumers, int light) {
		ItemStack stack = entity.getItemStack();
		if (stack.isEmpty()) {
			if (NbwContent.ropeArrow == null) {
				return;
			}
			stack = new ItemStack(NbwContent.ropeArrow);
		}
		ProjectileItemRender.renderCross(stack, entity.getWorld(), entity.getVelocity(), SCALE, 0.25f,
				matrices, vertexConsumers, light);
		super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
	}

	@Override
	public Identifier getTexture(RopeArrowEntity entity) {
		return UNUSED_TEXTURE;
	}
}
