package dev.nbw.content;

import dev.nbw.combat.RopeArrowEntity;
import dev.nbw.domain.combat.GrappleRule;
import dev.nbw.round.RoundManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * 钩爪枪（2026-12-02 新增）：右键打出一根绳索箭，命中玩家后造成 2 伤害并把人拽过来。
 *
 * <p><b>为什么单独一个物品类</b>：现有远程武器（{@link RangedWeaponItem}）是服务端 hitscan——
 * 没有飞行过程、没有实体、也做不到"命中后持续拖拽"。钩爪枪要的是看得见的绳索箭 + 持续拉力，
 * 所以走投射物实体（{@link RopeArrowEntity}）+ 逐 tick 拖拽（{@code GrappleService}）。
 *
 * <p><b>冷却走原版</b>：{@code player.getItemCooldownManager().set(this, 40s)}，物品栏上会显示
 * 原版冷却遮罩、客户端也会拒绝再次使用（用户明确要求"直接采用原版冷却机制"）。
 *
 * <p><b>弹药</b>：消耗背包里的 {@code nbw:rope_arrow}；创造模式不消耗、也不需要弹药。
 * 没有弹药时给一句动作栏提示，不进入冷却（避免"空枪也烧 40 秒"）。
 */
public final class GrappleGunItem extends Item {

	public GrappleGunItem(Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (user.getItemCooldownManager().isCoolingDown(this)) {
			return TypedActionResult.pass(stack);   // 原版冷却：客户端就能挡住
		}
		if (world.isClient()) {
			return TypedActionResult.consume(stack);   // 客户端只抬手；箭由服务端生成
		}
		if (!(user instanceof ServerPlayerEntity sp)) {
			return TypedActionResult.pass(stack);
		}
		if (sp.isSpectator() || !RoundManager.phase().allowsPvp()) {
			return TypedActionResult.pass(stack);
		}
		int ammoSlot = findAmmo(sp);
		if (ammoSlot < 0 && !sp.isCreative()) {
			sp.sendMessage(Text.literal("§7[cww] 没有绳索箭（燧石+木棍+羽毛+2线 合成）"), true);
			return TypedActionResult.consume(stack);
		}
		RopeArrowEntity arrow = RopeArrowEntity.shoot(sp);
		if (!sp.getServerWorld().spawnEntity(arrow)) {
			sp.sendMessage(Text.literal("§7[cww] 发射失败（区块未加载）"), true);
			return TypedActionResult.pass(stack);
		}
		if (ammoSlot >= 0 && !sp.isCreative()) {
			sp.getInventory().removeStack(ammoSlot, 1);
		}
		sp.getItemCooldownManager().set(this, GrappleRule.COOLDOWN_TICKS);
		sp.getServerWorld().playSound(null, sp.getX(), sp.getEyeY(), sp.getZ(),
				SoundEvents.ITEM_CROSSBOW_SHOOT, SoundCategory.PLAYERS, 0.9f, 1.15f);
		return TypedActionResult.consume(stack);
	}

	/** 背包里第一格绳索箭（含副手/盔甲格也无所谓，能取到就行）；没有返回 -1。 */
	private static int findAmmo(ServerPlayerEntity player) {
		if (NbwContent.ropeArrow == null) {
			return -1;
		}
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.size(); i++) {
			if (inventory.getStack(i).isOf(NbwContent.ropeArrow)) {
				return i;
			}
		}
		return -1;
	}
}
