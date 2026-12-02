package dev.nbw.mixin;

import dev.nbw.combat.GrappleService;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 服务端潜行按键计数（2026-12-02 新增，钩爪挣脱用）。
 *
 * <p>为什么要拦包而不是每 tick 读 {@code isSneaking()}：玩家连按潜行时，按下与松手可能落在
 * <em>同一个服务端 tick 里</em>，轮询看不到这次按键——"连按 10 次"会被吃掉一部分，挣脱手感变差。
 * 客户端每次按下都会发 {@link ClientCommandC2SPacket.Mode#PRESS_SHIFT_KEY}，按包计数才准。
 *
 * <p>只做计数转发，不改原版行为：钩爪逻辑在 {@link GrappleService#onSneakPress}。
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {

	@Shadow
	public ServerPlayerEntity player;

	@Inject(method = "onClientCommand", at = @At("TAIL"))
	private void nbw$countSneakPress(ClientCommandC2SPacket packet, CallbackInfo ci) {
		if (packet.getMode() == ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY) {
			GrappleService.onSneakPress(this.player);
		}
	}
}
