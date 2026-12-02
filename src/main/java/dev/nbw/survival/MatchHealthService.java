package dev.nbw.survival;

import dev.nbw.NBW;
import dev.nbw.round.RoundManager;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.s2c.play.EntityAttributesS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * 对局内血量上限（2026-12-02，用户要求"玩家在对局内的血量提高为 30 点"）。
 *
 * <p><b>做法</b>：给参赛者的 {@code GENERIC_MAX_HEALTH} 加一个固定 id 的修饰符
 * （30 − 20 = <b>+10</b>），PLAY 开始时补满血；回大厅/局后清掉修饰符，恢复原版 20。
 * 用"固定 id + 幂等加/删"而不是直接改 base 值：跨局、掉线重连、重生都不会叠成 40/50。
 *
 * <p><b>为什么还要手动发属性包</b>：玩家<b>自己</b>的属性不会走 {@code EntityTrackerEntry}
 * （那只把属性同步给"看得到他"的其他人）。不显式发一次 {@link EntityAttributesS2CPacket}，
 * 客户端 HUD 仍按 20 血画心——服务端有 30 血、界面只有 10 颗心，看起来就像"没生效"。
 * 加了修饰符、删了修饰符都要发，客户端才会看到 15 颗心 / 回到 10 颗心。
 *
 * <p><b>边界</b>：只在 {@link dev.nbw.domain.round.Phase#matchActive()}（READY/PLAY/SETTLE）
 * 且玩家有队席时生效；大厅与围观者一律 20。淘汰后观战的人保留上限也无所谓（不显示血量），
 * 但当局结束时统一清掉，不留到下一局。
 */
public final class MatchHealthService {

	/** 对局内血量上限（HP）。用户指定 30 点。 */
	public static final double MATCH_MAX_HEALTH = 30.0;

	/** 原版玩家基础上限。 */
	public static final double BASE_MAX_HEALTH = 20.0;

	/** 需要加的修饰值：+10。 */
	public static final double BONUS = MATCH_MAX_HEALTH - BASE_MAX_HEALTH;

	/**
	 * 修饰符 id：固定不变。
	 *
	 * <p>固定 id 是"幂等"的关键——重复开局只加一次；清场时按 id 精确删除，
	 * 不会误伤别的来源（药水/装备）加的血量上限。
	 */
	public static final Identifier MODIFIER_ID = Identifier.of(NBW.MOD_ID, "match_max_health");

	private MatchHealthService() {
	}

	/** PLAY 开始：给所有在线参赛者加 +10 上限并补满血。 */
	public static void begin(MinecraftServer server) {
		if (server == null) {
			return;
		}
		int applied = 0;
		for (var id : RoundManager.participantIds()) {
			ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
			if (player == null) {
				continue;
			}
			apply(player, true);
			applied++;
		}
		NBW.LOGGER.info("[health] 对局血量上限 {}（基础 {} + 对局增益 {}），已补满 {} 人",
				MATCH_MAX_HEALTH, BASE_MAX_HEALTH, BONUS, applied);
	}

	/** 给一名玩家加上限（幂等）；{@code healToFull} 为 true 时顺便补满。 */
	public static void apply(ServerPlayerEntity player, boolean healToFull) {
		if (player == null) {
			return;
		}
		EntityAttributeInstance instance = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		if (instance == null) {
			return;
		}
		if (!instance.hasModifier(MODIFIER_ID)) {
			instance.addTemporaryModifier(new EntityAttributeModifier(MODIFIER_ID, BONUS,
					EntityAttributeModifier.Operation.ADD_VALUE));
		}
		syncToClient(player, instance);
		if (healToFull && player.isAlive()) {
			player.setHealth(player.getMaxHealth());
		} else if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	/** 去掉对局上限并压血（回大厅/局后）。 */
	public static void clear(ServerPlayerEntity player) {
		if (player == null) {
			return;
		}
		EntityAttributeInstance instance = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
		if (instance == null) {
			return;
		}
		if (instance.hasModifier(MODIFIER_ID)) {
			instance.removeModifier(MODIFIER_ID);
			syncToClient(player, instance);
		}
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	/** 局后清理：所有在线玩家恢复基础上限（含掉线重连残留的旧增益）。 */
	public static void end(MinecraftServer server) {
		if (server == null) {
			return;
		}
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			clear(player);
		}
	}

	/**
	 * 落位时对齐：对局中有队席就加上限、否则去掉。
	 *
	 * <p>覆盖 JOIN 与重生两条路径——两者最终都会走 {@code placeByPhase}；重生时属性是按
	 * 旧实体拷过来的，不重新对齐就可能出现"重生后回到 20 血"。
	 */
	public static void syncForPlacement(ServerPlayerEntity player, boolean inMatch) {
		if (inMatch) {
			apply(player, false);
		} else {
			clear(player);
		}
	}

	/**
	 * 把这条属性的当前值（基础值 + 修饰符）推给玩家自己。
	 *
	 * <p>只发这一条属性：{@link EntityAttributesS2CPacket} 的构造参数是属性实例集合，
	 * 传单条即可，不会覆盖客户端其它属性。
	 */
	private static void syncToClient(ServerPlayerEntity player, EntityAttributeInstance instance) {
		player.networkHandler.sendPacket(new EntityAttributesS2CPacket(player.getId(), List.of(instance)));
	}
}
