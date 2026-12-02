package dev.nbw.content;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nbw.domain.loot.LootRoll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 绷带（2026-12-03 按用户口径改版）：3 纸 + 1 线 合成、使用恢复 6 点生命。
 *
 * <p>原来绷带只能由医疗箱产出、治疗 3 HP；这次把配方与治疗量都钉住，避免以后被"顺手调平衡"。
 * 同时守住获取链：海上没有甘蔗，纸如果不进补给箱池，配方在局内就是死的。
 */
class BandageResourceTest {

	private static JsonObject json(String path) throws IOException {
		try (InputStream in = BandageResourceTest.class.getResourceAsStream(path)) {
			assertNotNull(in, path + " 不在 classpath 上");
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	/** 配方：3 纸 + 1 线（无序），出 1 个绷带。 */
	@Test
	void recipeIsThreePaperPlusOneString() throws IOException {
		JsonObject recipe = json("/data/nbw/recipe/bandage.json");
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());

		JsonArray ingredients = recipe.getAsJsonArray("ingredients");
		assertEquals(4, ingredients.size(), "3 张纸 + 1 根线 = 4 样材料");
		int paper = 0;
		int string = 0;
		for (JsonElement element : ingredients) {
			String id = element.getAsJsonObject().get("item").getAsString();
			if ("minecraft:paper".equals(id)) {
				paper++;
			} else if ("minecraft:string".equals(id)) {
				string++;
			}
		}
		assertEquals(3, paper, "纸必须是 3 张");
		assertEquals(1, string, "线必须是 1 根");

		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("nbw:bandage", result.get("id").getAsString());
		assertEquals(1, result.get("count").getAsInt());
	}

	/** 使用后恢复 6 点生命（用户口径）；旧的止血/接骨效果保留。 */
	@Test
	void healsSixPointsAndKeepsOldEffects() {
		assertEquals(6.0f, BandageItem.HEAL, 1.0e-6f, "绷带治疗量必须是 6 点");
		assertEquals(30, BandageItem.FRACTURE_REDUCE_SEC, "接骨 −30s 的旧效果不能丢");
	}

	/** 海上没有甘蔗：纸必须能从补给箱 Common 池抽到，否则配方不可达。 */
	@Test
	void paperIsReachableFromCommonLoot() {
		Set<String> common = new LinkedHashSet<>();
		for (int i = 0; i <= 2000; i++) {
			common.add(LootRoll.rollItem(LootRoll.Rarity.COMMON, i / 2000.0).id());
		}
		assertTrue(common.contains("minecraft:paper"), "Common 池抽不到纸：" + common);
	}

	/** 中文名沿用现有条目（这是同一件物品，不是新物品）。 */
	@Test
	void keepsTheExistingChineseName() throws IOException {
		JsonObject lang = json("/assets/nbw/lang/zh_cn.json");
		assertEquals("绷带", lang.get("item.nbw.bandage").getAsString());
	}
}
