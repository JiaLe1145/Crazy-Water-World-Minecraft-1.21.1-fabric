package dev.nbw.content;

import dev.nbw.survival.SurvivalService;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * 绷带（M3 补，02 §3 / §7）：右键止血 + 骨折 −30s + 治疗 6 HP，消耗 1 个。
 *
 * <p>获取：医疗箱产出（02 §7：医疗箱 60s → 1 绷带）；2026-12-03 起也可用
 * 3 纸 + 1 线 合成（用户要求）。
 *
 * <p>治疗量 2026-12-03 按用户口径从 3 HP 提到 <b>6 HP</b>；止血/接骨两项旧效果保留
 * （它们已经是这条物品链的一部分，删掉会让医疗箱跟着失去意义）。
 */
public final class BandageItem extends Item {

	/** 骨折缩短秒数（02 §3：夹板 −30s）。 */
	public static final int FRACTURE_REDUCE_SEC = 30;
	/** 治疗量（HP）：用户 2026-12-03 指定 6 点。 */
	public static final float HEAL = 6.0f;

	public BandageItem(Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
			SurvivalService.cureBleeding(sp);
			SurvivalService.reduceFracture(sp, FRACTURE_REDUCE_SEC);
			SurvivalService.heal(sp, HEAL);
			sp.sendMessage(Text.literal("§a[cww] 绷带：止血 + 接骨 −30s + 恢复 6 点血量"), true);
			ItemStack stack = sp.getStackInHand(hand);
			if (!sp.isCreative()) {
				stack.decrement(1);
			}
			return TypedActionResult.success(stack);
		}
		return TypedActionResult.success(user.getStackInHand(hand));
	}
}
