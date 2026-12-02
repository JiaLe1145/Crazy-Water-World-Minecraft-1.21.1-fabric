package dev.nbw.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 对局血量上限（2026-12-02 用户要求）。
 *
 * <p>这里只钉"数值口径"：对局 30、原版 20、加值 +10。具体加/删修饰符与客户端同步在
 * {@link MatchHealthService} 里，需要真机看 HUD（15 颗心）才能验收。
 */
class MatchHealthServiceTest {

	@Test
	void matchMaxHealthIsThirtyWithPlusTenBonus() {
		assertEquals(30.0, MatchHealthService.MATCH_MAX_HEALTH, 1.0e-9, "对局血量上限必须是 30 点");
		assertEquals(20.0, MatchHealthService.BASE_MAX_HEALTH, 1.0e-9, "原版基础是 20 点");
		assertEquals(10.0, MatchHealthService.BONUS, 1.0e-9, "30 - 20 = +10");
	}
}
