package dev.nbw.content;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nbw.domain.loot.LootRoll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钩爪枪 / 绳索箭的配方、资源与获取链守卫（2026-12-02 新增）。
 *
 * <p>用户给了两条固定配方：
 * <ul>
 *   <li>钩爪枪：弓 + 2 线 + 2 木棍 + 2 燧石（3×3 摆法见下）；</li>
 *   <li>绳索箭：燧石 + 木棍 + 羽毛 + 2 线（无序合成，出 2 根）。</li>
 * </ul>
 * 这里逐格钉住，避免以后"顺手改成别的摆法"。
 *
 * <p>另外守一条<b>可玩性</b>：海上没有砂砾也没有鸡，燧石/羽毛如果不进补给箱池，
 * 钩爪枪在整局里根本合成不出来——所以要求 Common 池必须真的能抽到这两样。
 */
class GrappleResourceTest {

	private static JsonObject json(String path) throws IOException {
		try (InputStream in = GrappleResourceTest.class.getResourceAsStream(path)) {
			assertNotNull(in, path + " 不在 classpath 上");
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	/** 钩爪枪：弓 + 2 线 + 2 木棍 + 2 燧石，3×3 摆法固定。 */
	@Test
	void grappleGunRecipeMatchesTheRequestedShape() throws IOException {
		JsonObject recipe = json("/data/nbw/recipe/grapple_gun.json");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals("equipment", recipe.get("category").getAsString());

		JsonArray pattern = recipe.getAsJsonArray("pattern");
		assertEquals(3, pattern.size());
		assertEquals(" BS", pattern.get(0).getAsString());
		assertEquals("SX ", pattern.get(1).getAsString());
		assertEquals("FXF", pattern.get(2).getAsString());

		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals("minecraft:bow", key.getAsJsonObject("B").get("item").getAsString());
		assertEquals("minecraft:string", key.getAsJsonObject("S").get("item").getAsString());
		assertEquals("minecraft:stick", key.getAsJsonObject("X").get("item").getAsString());
		assertEquals("minecraft:flint", key.getAsJsonObject("F").get("item").getAsString());

		// 材料数量：线 ×2、木棍 ×2、燧石 ×2、弓 ×1
		assertEquals(2, countChar(pattern, 'S'), "线必须是 2 个");
		assertEquals(2, countChar(pattern, 'X'), "木棍必须是 2 个");
		assertEquals(2, countChar(pattern, 'F'), "燧石必须是 2 个");
		assertEquals(1, countChar(pattern, 'B'), "弓必须是 1 个");

		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("nbw:grapple_gun", result.get("id").getAsString());
		assertEquals(1, result.get("count").getAsInt());
	}

	/** 绳索箭：燧石 + 木棍 + 羽毛 + 2 线，无序，出 2 根。 */
	@Test
	void ropeArrowRecipeMatchesTheRequestedIngredients() throws IOException {
		JsonObject recipe = json("/data/nbw/recipe/rope_arrow.json");
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());

		JsonArray ingredients = recipe.getAsJsonArray("ingredients");
		assertEquals(5, ingredients.size(), "五样材料：燧石/木棍/羽毛/线/线");
		Set<String> ids = new LinkedHashSet<>();
		int strings = 0;
		for (JsonElement element : ingredients) {
			String id = element.getAsJsonObject().get("item").getAsString();
			ids.add(id);
			if ("minecraft:string".equals(id)) {
				strings++;
			}
		}
		assertTrue(ids.contains("minecraft:flint"), "缺燧石");
		assertTrue(ids.contains("minecraft:stick"), "缺木棍");
		assertTrue(ids.contains("minecraft:feather"), "缺羽毛");
		assertEquals(2, strings, "线必须是 2 根");

		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals("nbw:rope_arrow", result.get("id").getAsString());
		assertEquals(2, result.get("count").getAsInt(), "一次出 2 根绳索箭");
	}

	/** 两张贴图都必须存在、16×16、且不是全透明（"空气图标"）。 */
	@Test
	void bothTexturesAreRealSixteenPixelSprites() throws IOException {
		for (String name : new String[]{"grapple_gun", "rope_arrow"}) {
			URL url = Objects.requireNonNull(
					GrappleResourceTest.class.getResource("/assets/nbw/textures/item/" + name + ".png"),
					name + ".png 缺失");
			BufferedImage image = ImageIO.read(url);
			assertNotNull(image, name + ".png 不是可读图片");
			assertEquals(16, image.getWidth(), name + " 宽度必须是 16");
			assertEquals(16, image.getHeight(), name + " 高度必须是 16");
			int opaque = 0;
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					if ((image.getRGB(x, y) >>> 24) != 0) {
						opaque++;
					}
				}
			}
			assertTrue(opaque > 30, name + " 几乎全是透明像素（opaque=" + opaque + "）");
		}
	}

	/** 物品模型与其他物品一致：handheld + 指向自己的贴图。 */
	@Test
	void itemModelsUseHandheldAndOwnTexture() throws IOException {
		for (String name : new String[]{"grapple_gun", "rope_arrow"}) {
			JsonObject model = json("/assets/nbw/models/item/" + name + ".json");
			assertEquals("minecraft:item/handheld", model.get("parent").getAsString(), name);
			assertEquals("nbw:item/" + name,
					model.getAsJsonObject("textures").get("layer0").getAsString(), name);
		}
	}

	@Test
	void chineseNamesExist() throws IOException {
		JsonObject lang = json("/assets/nbw/lang/zh_cn.json");
		assertEquals("钩爪枪", lang.get("item.nbw.grapple_gun").getAsString());
		assertEquals("绳索箭", lang.get("item.nbw.rope_arrow").getAsString());
	}

	/** 海上没有砂砾/鸡：燧石与羽毛必须能从 Common 补给箱抽到，否则整条合成链在局内断掉。 */
	@Test
	void flintAndFeatherAreReachableFromCommonLoot() {
		Set<String> common = new LinkedHashSet<>();
		for (int i = 0; i <= 2000; i++) {
			common.add(LootRoll.rollItem(LootRoll.Rarity.COMMON, i / 2000.0).id());
		}
		assertTrue(common.contains("minecraft:flint"), "Common 池抽不到燧石：" + common);
		assertTrue(common.contains("minecraft:feather"), "Common 池抽不到羽毛：" + common);
	}

	private static int countChar(JsonArray pattern, char wanted) {
		int count = 0;
		for (JsonElement row : pattern) {
			for (char ch : row.getAsString().toCharArray()) {
				if (ch == wanted) {
					count++;
				}
			}
		}
		return count;
	}
}
