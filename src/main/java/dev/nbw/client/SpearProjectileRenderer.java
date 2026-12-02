package dev.nbw.client;

import dev.nbw.combat.SpearProjectileEntity;
import dev.nbw.content.NbwContent;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/**
 * 投出去的石矛的渲染（2026-11-25 新增；2026-12-02 抽出 {@link ProjectileItemRender} 公用）。
 *
 * <p>不建 3D 模型：直接用物品模型（{@code nbw:item/stone_spear}，贴图是 1.21.11 原版石矛的
 * 16×16 图），在飞行方向上身姿对齐——玩家看到的是"那支矛飞出去了"，而不是另一个替身模型。
 */
public class SpearProjectileRenderer extends EntityRenderer<SpearProjectileEntity> {

	/** {@code EntityRenderer#getTexture} 在 1.21.1 仍是抽象方法，方块/物品模型渲染不会取它。 */
	private static final Identifier UNUSED_TEXTURE = Identifier.ofVanilla("textures/entity/chest/normal.png");

	/** 显示尺寸：物品模型是 1×1 格，×1.45 让矛看起来接近 2 格长。 */
	private static final float SCALE = 1.45f;

	public SpearProjectileRenderer(EntityRendererFactory.Context context) {
		super(context);
		this.shadowRadius = 0.2f;
	}

	@Override
	public void render(SpearProjectileEntity entity, float yaw, float tickDelta, MatrixStack matrices,
			VertexConsumerProvider vertexConsumers, int light) {
		ItemStack stack = entity.getItemStack();
		if (stack.isEmpty()) {
			if (NbwContent.stoneSpear == null) {
				return;
			}
			stack = new ItemStack(NbwContent.stoneSpear);
		}
		ProjectileItemRender.renderCross(stack, entity.getWorld(), entity.getVelocity(), SCALE, 0.25f,
				matrices, vertexConsumers, light);
		super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
	}

	@Override
	public Identifier getTexture(SpearProjectileEntity entity) {
		return UNUSED_TEXTURE;
	}
}
