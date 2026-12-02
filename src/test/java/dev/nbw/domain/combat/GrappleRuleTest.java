package dev.nbw.domain.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钩爪枪规则（2026-12-02 新增）。
 *
 * <p>用户口径写死在这里：命中 2 点伤害、射程 20 格、拖拽 3 格/秒、连按 10 次潜行挣脱、
 * 冷却 40 秒。任何"顺手调一下手感"的改动都会让这些断言变红，逼着改动者先确认需求。
 */
class GrappleRuleTest {

	@Test
	void userFacingNumbersArePinned() {
		assertEquals(2.0, GrappleRule.DAMAGE, 1.0e-9, "命中伤害必须是 2 点");
		assertEquals(20.0, GrappleRule.RANGE, 1.0e-9, "射程必须是 20 格");
		assertEquals(3.0, GrappleRule.PULL_SPEED_PER_SECOND, 1.0e-9, "拖拽必须是 3 格/秒");
		assertEquals(10, GrappleRule.ESCAPE_PRESSES, "挣脱必须是 10 次潜行");
		assertEquals(40 * 20, GrappleRule.COOLDOWN_TICKS, "冷却必须是 40 秒（原版冷却 tick 数）");
		assertEquals(2.0, GrappleRule.ARRIVE_DISTANCE, 1.0e-9, "拉到 2 格外就停，不塞进射击者身体");
	}

	/** 3 格/秒换算成每 tick 必须是 0.15 格——这是"手感"的唯一来源。 */
	@Test
	void pullSpeedConvertsToFifteenHundredthsPerTick() {
		assertEquals(0.15, GrappleRule.PULL_STEP_PER_TICK, 1.0e-9);
		assertEquals(0.0, GrappleRule.pullStep(2.0), 1.0e-9, "已经到 2 格内就不要再拉");
		assertEquals(0.0, GrappleRule.pullStep(1.0), 1.0e-9, "比到位距离还近也不动");
		assertEquals(0.15, GrappleRule.pullStep(10.0), 1.0e-9, "远距离时速度恒为 3 格/秒");
	}

	/** 最后一小段不能越过 2 格停位（否则会瞬移贴脸）。 */
	@Test
	void pullStepNeverOvershootsTheStopDistance() {
		for (double distance = 2.0; distance < 30.0; distance += 0.017) {
			double step = GrappleRule.pullStep(distance);
			assertTrue(step >= 0.0, "步长不能为负：" + distance);
			assertTrue(step <= GrappleRule.PULL_STEP_PER_TICK + 1.0e-12, "步长不能超过 0.15：" + distance);
			assertTrue(distance - step >= GrappleRule.ARRIVE_DISTANCE - 1.0e-9,
					"拉完这一步不能越过停位（distance=" + distance + ", step=" + step + "）");
		}
	}

	/** 一步 0.15 地推：从 20 格拉到 2 格需要 120 步 = 6 秒，与"3 格/秒"一致。 */
	@Test
	void reachingTheStopDistanceTakesSixSecondsPerEighteenBlocks() {
		double distance = 20.0;
		int ticks = 0;
		while (distance > GrappleRule.ARRIVE_DISTANCE) {
			distance -= GrappleRule.pullStep(distance);
			ticks++;
			assertTrue(ticks < 1000, "拉不动：距离仍为 " + distance);
		}
		assertTrue(ticks >= 119 && ticks <= 121,
				"20 格 → 2 格 = 18 格 / 3 格每秒 = 6 秒 = 120 tick（实测 " + ticks + "）");
	}

	@Test
	void escapeNeedsExactlyTenPresses() {
		assertEquals(10, GrappleRule.remainingPresses(0));
		assertTrue(GrappleRule.escaped(10), "第 10 次按键必须挣脱");
		assertFalse(GrappleRule.escaped(9), "第 9 次还不能挣脱");
		for (int presses = 0; presses < 10; presses++) {
			assertEquals(10 - presses, GrappleRule.remainingPresses(presses),
					"第 " + presses + " 次之后的剩余次数");
		}
		assertEquals(0, GrappleRule.remainingPresses(15), "超过 10 次也显示 0");
	}

	@Test
	void rangeAndTimeoutBoundaries() {
		assertFalse(GrappleRule.outOfRange(19.99));
		assertTrue(GrappleRule.outOfRange(20.01), "超过 20 格必须作废");
		assertFalse(GrappleRule.expired(0L, GrappleRule.MAX_PULL_TICKS));
		assertTrue(GrappleRule.expired(0L, GrappleRule.MAX_PULL_TICKS + 1), "超时边界");
		assertTrue(GrappleRule.MAX_PULL_TICKS >= 20 * 5, "拖拽至少给人 5 秒反应时间");
	}
}
