package dev.nbw.domain.combat;

/**
 * 钩爪枪的纯规则（2026-12-02 新增，用户口径见下）。
 *
 * <p>用户要求：右键打出一根绳索箭 → 命中玩家造成 <b>2 点伤害</b>；射程 <b>20 格</b>、弹速较快；
 * 命中后以 <b>3 格/秒</b>把目标拉向射击者；被拉的人<b>连按 10 次潜行</b>可挣脱；射击冷却
 * <b>40 秒</b>（走原版冷却机制）。
 *
 * <p>本类只放常量与纯函数——不碰 Minecraft 类型，方便单测锁住"3 格/秒 = 0.15 格/tick"
 * 这类容易被改坏的换算。
 */
public final class GrappleRule {

	/** 射程（格）：箭从枪口算起飞到这么远还没命中就作废。 */
	public static final double RANGE = 20.0;

	/** 弹速（格/tick）：3.2 比普通箭（≈3.0）略快，符合"弹速较快"。 */
	public static final float PROJECTILE_SPEED = 3.2f;

	/** 命中伤害（HP）：用户指定 2 点。 */
	public static final double DAMAGE = 2.0;

	/** 拖拽速度（格/秒）：用户指定 3 格/秒。 */
	public static final double PULL_SPEED_PER_SECOND = 3.0;

	/** 每 tick 的拖拽步长：3.0 / 20 = 0.15 格/tick。 */
	public static final double PULL_STEP_PER_TICK = PULL_SPEED_PER_SECOND / 20.0;

	/** 拉到离射击者这么近就停（格）：不把人塞进射击者身体里。 */
	public static final double ARRIVE_DISTANCE = 2.0;

	/** 挣脱需要的潜行按键次数：用户指定 10 次。 */
	public static final int ESCAPE_PRESSES = 10;

	/** 射击冷却（tick）：40 秒，直接交给原版 {@code ItemCooldownManager}。 */
	public static final int COOLDOWN_TICKS = 40 * 20;

	/** 一次拖拽的最长持续时间（tick）：8 秒，防止绳子永远挂在人身上。 */
	public static final int MAX_PULL_TICKS = 8 * 20;

	/** 给被拉玩家的提示间隔（tick）：每秒刷一次"还需几次"。 */
	public static final int PROMPT_INTERVAL_TICKS = 20;

	private GrappleRule() {
	}

	/**
	 * 这一 tick 应该把目标往射击者方向挪多少格。
	 *
	 * <p>停在 {@link #ARRIVE_DISTANCE} 外，且单步不超过 {@link #PULL_STEP_PER_TICK}——
	 * 因此手感恒为 3 格/秒，不会因为目标突然贴近而"瞬移"。
	 */
	public static double pullStep(double distance) {
		if (distance <= ARRIVE_DISTANCE) {
			return 0.0;
		}
		return Math.min(PULL_STEP_PER_TICK, distance - ARRIVE_DISTANCE);
	}

	/** 还剩几次潜行才能挣脱（已按完返回 0）。 */
	public static int remainingPresses(int presses) {
		return Math.max(0, ESCAPE_PRESSES - Math.max(0, presses));
	}

	/** 这次按键是否已经足够挣脱。 */
	public static boolean escaped(int presses) {
		return presses >= ESCAPE_PRESSES;
	}

	/** 箭飞了多远算超出射程。 */
	public static boolean outOfRange(double travelled) {
		return travelled > RANGE;
	}

	/** 拖拽是否超时。 */
	public static boolean expired(long startTick, long nowTick) {
		return nowTick - startTick > MAX_PULL_TICKS;
	}
}
