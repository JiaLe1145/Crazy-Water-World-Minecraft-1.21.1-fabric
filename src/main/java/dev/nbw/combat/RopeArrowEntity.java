package dev.nbw.combat;

import dev.nbw.content.NbwContent;
import dev.nbw.content.NbwEntities;
import dev.nbw.domain.combat.GrappleRule;
import dev.nbw.round.RoundManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

/**
 * 绳索箭（2026-12-02 新增）：钩爪枪打出去的投射物，只在命中<b>玩家</b>时生效。
 *
 * <p>为什么用投射物而不是 hitscan：用户要的是"打出一根绳索箭"——要有飞行过程，命中后由
 * {@link GrappleService} 以 3 格/秒持续拖拽；hitscan 没有"命中位置"，也演不出绳子绷直的过程。
 *
 * <p>命中规则：
 * <ul>
 *   <li>命中<b>敌方玩家</b> → 2 点伤害 + 交给 {@link GrappleService} 拖拽，箭消失；</li>
 *   <li>命中同队玩家 → 直接穿过去（不伤人、不消耗拖拽名额）；</li>
 *   <li>命中非玩家实体/方块 → 作废（不插墙、不掉箭：弹药是一次性的）；</li>
 *   <li>飞行超过 {@link GrappleRule#RANGE} 格（20 格）或存活超过 10 秒 → 作废。</li>
 * </ul>
 */
public class RopeArrowEntity extends PersistentProjectileEntity {

	/** 累计飞行距离（格）：射程判定用。 */
	private double travelled;

	/** 飞行兜底寿命（tick）：10 秒，防止箭永远挂在世界里。 */
	private static final int MAX_AGE_TICKS = 20 * 10;

	public RopeArrowEntity(EntityType<? extends RopeArrowEntity> type, World world) {
		super(type, world);
		this.pickupType = PickupPermission.DISALLOWED;   // 一次性的：不插地、不回收
	}

	/** 从射击者眼睛位置朝准星方向发射。 */
	public static RopeArrowEntity shoot(ServerPlayerEntity shooter) {
		RopeArrowEntity arrow = new RopeArrowEntity(NbwEntities.ROPE_ARROW, shooter.getServerWorld());
		arrow.setOwner(shooter);
		arrow.setPosition(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
		arrow.setVelocity(shooter, shooter.getPitch(), shooter.getYaw(), 0.0f,
				GrappleRule.PROJECTILE_SPEED, 0.4f);
		arrow.setDamage(GrappleRule.DAMAGE);
		if (NbwContent.ropeArrow != null) {
			arrow.setStack(new ItemStack(NbwContent.ropeArrow));   // 客户端渲染要知道画哪张图
		}
		return arrow;
	}

	@Override
	protected ItemStack getDefaultItemStack() {
		return NbwContent.ropeArrow == null ? ItemStack.EMPTY : new ItemStack(NbwContent.ropeArrow);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getWorld().isClient()) {
			return;
		}
		this.travelled += this.getVelocity().length();
		if (GrappleRule.outOfRange(this.travelled) || this.age > MAX_AGE_TICKS) {
			this.discard();
		}
	}

	@Override
	protected void onEntityHit(EntityHitResult result) {
		Entity target = result.getEntity();
		Entity owner = this.getOwner();
		if (!(target instanceof ServerPlayerEntity victim) || !(owner instanceof ServerPlayerEntity shooter)) {
			this.discard();   // 只对玩家生效
			return;
		}
		if (RoundManager.machine().sameTeam(shooter.getUuid(), victim.getUuid())) {
			return;   // 队友：穿过去（canHit 已经拦过，这里兜底）
		}
		victim.damage(this.getDamageSources().thrown(this, shooter), (float) GrappleRule.DAMAGE);
		CombatStats.onDamage(shooter, victim, GrappleRule.DAMAGE);   // 战绩（M5-3）
		this.playSound(this.getHitSound(), 1.0f, 1.2f);              // 命中反馈（覆盖了父类，自己补）
		GrappleService.begin(shooter, victim);
		this.discard();
	}

	@Override
	protected void onBlockHit(BlockHitResult result) {
		this.discard();   // 射空作废：弹药一次性，避免地上堆满绳索箭
	}

	/** 同队玩家直接穿过去（与石矛同一口径：服务端 ALLOW_DAMAGE 挡不住"命中即消失"）。 */
	@Override
	protected boolean canHit(Entity entity) {
		if (!super.canHit(entity)) {
			return false;
		}
		if (!this.getWorld().isClient()
				&& entity instanceof ServerPlayerEntity victim
				&& this.getOwner() instanceof ServerPlayerEntity shooter) {
			return !RoundManager.machine().sameTeam(shooter.getUuid(), victim.getUuid());
		}
		return true;
	}

	/** 比普通箭略平（0.03）：20 格内"指哪打哪"的手感，且不至于一点弧度都没有。 */
	@Override
	protected double getGravity() {
		return 0.03;
	}

	/** 给探针读：已经飞了多少格。 */
	public double travelled() {
		return this.travelled;
	}
}
