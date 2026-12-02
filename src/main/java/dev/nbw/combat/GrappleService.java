package dev.nbw.combat;

import dev.nbw.NBW;
import dev.nbw.domain.combat.GrappleRule;
import dev.nbw.round.RoundManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 钩爪拖拽的运行时（2026-12-02 新增）：命中之后把人以 3 格/秒拽向射击者，直到拉到位、
 * 超时、被挡住，或目标连按潜行 10 次挣脱。
 *
 * <p><b>为什么拖拽要"锚点"而不是每 tick 拿玩家当前位置算一步</b>：Minecraft 的位置是客户端权威的，
 * 被拉的人只要按住 W 就能每 tick 抵消掉 0.15 格的拉力（行走约 4.3 格/秒 &gt; 3 格/秒），
 * 拖拽会变成"拉不动"。这里每 tick 只在上一次<b>服务端设定</b>的位置上推进 0.15 格，
 * 等于把目标的位移权威暂时收到服务端——想脱离只能走"连按潜行"这条路（正是用户要的交互）。
 *
 * <p><b>提示</b>：命中时给被拉者一条聊天消息（含"连按潜行 10 次"），之后每秒一条动作栏进度。
 * 这是用户明确要求"此提示需要提醒被拉取的玩家"。
 */
public final class GrappleService {

	/** 一次拖拽的状态。{@code anchor} 是服务端上次设定的位置（客户端移动不会改它）。 */
	private static final class Pull {
		final ServerPlayerEntity shooter;
		final ServerPlayerEntity victim;
		final long startTick;
		Vec3d anchor;
		int presses;
		long lastPromptTick;

		Pull(ServerPlayerEntity shooter, ServerPlayerEntity victim, long now) {
			this.shooter = shooter;
			this.victim = victim;
			this.startTick = now;
			this.anchor = victim.getPos();
			this.lastPromptTick = now;
		}
	}

	private static final Map<UUID, Pull> PULLS = new LinkedHashMap<>();

	/** 运维计数（跨局保留）：命中 / 拉到位 / 挣脱 / 中断。 */
	private static long hits;
	private static long arrivals;
	private static long escapes;
	private static long breaks;

	private GrappleService() {
	}

	/** 绳索箭命中敌方玩家后调用：开始拖拽，并提醒被拉的人。 */
	public static void begin(ServerPlayerEntity shooter, ServerPlayerEntity victim) {
		if (shooter == null || victim == null || shooter == victim) {
			return;
		}
		if (PULLS.containsKey(victim.getUuid())) {
			return;   // 已经被拉着：不叠加
		}
		if (!RoundManager.phase().allowsPvp()) {
			return;
		}
		long now = shooter.getServer().getTicks();
		PULLS.put(victim.getUuid(), new Pull(shooter, victim, now));
		hits++;
		String hint = "§c[cww] 你被钩爪拉住了！§e连按潜行键（Shift）"
				+ GrappleRule.ESCAPE_PRESSES + " 次可挣脱";
		victim.sendMessage(Text.literal(hint), false);   // 聊天栏：一次说清楚规则
		shooter.sendMessage(Text.literal("§a[cww] 钩爪命中 " + victim.getName().getString()
				+ "，正在拉回（对方连按潜行可挣脱）"), true);
		NBW.LOGGER.info("[grapple] {} 钩中 {}（距离 {} 格）", name(shooter), name(victim),
				String.format(Locale.ROOT, "%.1f", shooter.getPos().distanceTo(victim.getPos())));
	}

	/**
	 * 被拉玩家按下了一次潜行键（由 {@code ServerPlayNetworkHandlerMixin} 按包计数调用）。
	 *
	 * @return 是否计入了一次挣脱按键（没被拉着时返回 false，调用方可忽略）
	 */
	public static boolean onSneakPress(ServerPlayerEntity player) {
		if (player == null) {
			return false;
		}
		Pull pull = PULLS.get(player.getUuid());
		if (pull == null) {
			return false;
		}
		pull.presses++;
		if (GrappleRule.escaped(pull.presses)) {
			PULLS.remove(player.getUuid());
			escapes++;
			player.sendMessage(Text.literal("§a[cww] 你挣脱了钩爪"), true);
			actionBar(pull.shooter, "§7[cww] 对方挣脱了钩爪");
			NBW.LOGGER.info("[grapple] {} 挣脱了 {} 的钩爪（{}/{} 次）", name(player), name(pull.shooter),
					pull.presses, GrappleRule.ESCAPE_PRESSES);
			return true;
		}
		player.sendMessage(Text.literal("§e[cww] 挣脱中… 还需 §f"
				+ GrappleRule.remainingPresses(pull.presses) + "§e 次潜行"), true);
		return true;
	}

	/** PLAY 每 tick：推进所有拖拽（与其它 Service 同一处挂载）。 */
	public static void onEndTick(MinecraftServer server) {
		if (PULLS.isEmpty()) {
			return;
		}
		long now = server.getTicks();
		Iterator<Map.Entry<UUID, Pull>> iterator = PULLS.entrySet().iterator();
		while (iterator.hasNext()) {
			Pull pull = iterator.next().getValue();
			if (!stillValid(pull)) {
				iterator.remove();
				breaks++;
				actionBar(pull.victim, "§7[cww] 钩爪断了");
				continue;
			}
			if (GrappleRule.expired(pull.startTick, now)) {
				iterator.remove();
				breaks++;
				pull.victim.sendMessage(Text.literal("§7[cww] 绳子松脱了（拖拽超时）"), true);
				actionBar(pull.shooter, "§7[cww] 绳子松脱了（超时）");
				continue;
			}

			Vec3d target = pull.shooter.getPos().add(0.0, 0.5, 0.0);
			Vec3d delta = target.subtract(pull.anchor);
			double distance = delta.length();
			if (distance <= GrappleRule.ARRIVE_DISTANCE) {
				iterator.remove();
				arrivals++;
				pull.victim.sendMessage(Text.literal("§e[cww] 你被拉到了对方身边"), true);
				actionBar(pull.shooter, "§a[cww] 钩爪把人拉到位了");
				NBW.LOGGER.info("[grapple] {} 的钩爪把 {} 拉到 {} 格内", name(pull.shooter), name(pull.victim),
						String.format(Locale.ROOT, "%.1f", GrappleRule.ARRIVE_DISTANCE));
				continue;
			}

			double step = GrappleRule.pullStep(distance);
			Vec3d next = pull.anchor.add(delta.normalize().multiply(step));
			// 碰撞检测要"以目标当前碰撞箱平移到 next"为准（客户端可能已经动过，不能用 anchor 当基准）
			var probe = pull.victim.getBoundingBox().offset(next.subtract(pull.victim.getPos()));
			if (!pull.victim.getServerWorld().isSpaceEmpty(pull.victim, probe)) {
				iterator.remove();
				breaks++;
				pull.victim.sendMessage(Text.literal("§7[cww] 绳子被挡住了，钩爪松开"), true);
				actionBar(pull.shooter, "§7[cww] 绳子被挡住，拖拽中断");
				continue;
			}
			pull.anchor = next;
			pull.victim.setVelocity(Vec3d.ZERO);
			pull.victim.fallDistance = 0.0f;
			pull.victim.requestTeleport(next.x, next.y, next.z);

			if (now - pull.lastPromptTick >= GrappleRule.PROMPT_INTERVAL_TICKS) {
				pull.lastPromptTick = now;
				int remaining = GrappleRule.remainingPresses(pull.presses);
				pull.victim.sendMessage(Text.literal("§e[cww] 被钩爪拽住 §7| §f连按潜行挣脱（还需 "
						+ remaining + " 次）"), true);
			}
		}
	}

	/** 是否正被拖着（给探针/调试读）。 */
	public static boolean isPulled(UUID victim) {
		return PULLS.containsKey(victim);
	}

	/** 一行读数：给命令/日志。 */
	public static String status() {
		return String.format(Locale.ROOT,
				"[grapple] 命中=%d 拉到位=%d 挣脱=%d 中断=%d 进行中=%d｜射程 %.0f 格 伤害 %.1f 拖拽 %.1f 格/秒 挣脱 %d 次",
				hits, arrivals, escapes, breaks, PULLS.size(), GrappleRule.RANGE, GrappleRule.DAMAGE,
				GrappleRule.PULL_SPEED_PER_SECOND, GrappleRule.ESCAPE_PRESSES);
	}

	/** 局后清理：拖拽状态是局内的（累计计数是运维量，故意不清）。 */
	public static void reset() {
		PULLS.clear();
	}

	private static boolean stillValid(Pull pull) {
		ServerPlayerEntity shooter = pull.shooter;
		ServerPlayerEntity victim = pull.victim;
		return !shooter.isRemoved() && !victim.isRemoved()
				&& shooter.isAlive() && victim.isAlive()
				&& shooter.getServerWorld() == victim.getServerWorld()
				&& RoundManager.phase().allowsPvp();
	}

	private static void actionBar(ServerPlayerEntity player, String text) {
		if (player != null && !player.isRemoved()) {
			player.sendMessage(Text.literal(text), true);
		}
	}

	private static String name(ServerPlayerEntity player) {
		return player == null ? "?" : player.getName().getString();
	}
}
