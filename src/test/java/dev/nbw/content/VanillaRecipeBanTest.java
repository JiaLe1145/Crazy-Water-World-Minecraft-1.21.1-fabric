package dev.nbw.content;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 原版武器配方禁用守卫（2026-12-02 补，用户要求"禁用原版弓合成"）。
 *
 * <p><b>现状</b>：原版弓从 {@code d1a978b}（首发近战切片那批）起就已经被禁了——
 * {@code data/minecraft/recipe/bow.json} 被替换成"屏障材料"的无序配方，生存里拿不到屏障，
 * 等于不可合成。同一手法还禁了弩、五种剑、五种斧和重锤。
 *
 * <p><b>为什么还要这个测试</b>：这种"用同名配方覆盖"的禁用是隐式的——文件被删、被改回原版、
 * 或有人加了一条产出弓的模组配方，界面上都不会报错，只会在游戏里悄悄"能合成弓了"。
 * 这里把"弓不可合成"钉成断言：谁把禁用改回去，谁就先红。
 *
 * <p>注意：禁的是<b>合成</b>，不拦战利品/生物掉落（用户明确说的是"合成"）。
 */
class VanillaRecipeBanTest {

	/** 被同手法禁用的原版武器配方（文件名 → 被禁物品的 id）。 */
	private static final java.util.Map<String, String> BANNED = java.util.Map.ofEntries(
			java.util.Map.entry("bow", "minecraft:bow"),
			java.util.Map.entry("crossbow", "minecraft:crossbow"),
			java.util.Map.entry("wooden_sword", "minecraft:wooden_sword"),
			java.util.Map.entry("stone_sword", "minecraft:stone_sword"),
			java.util.Map.entry("iron_sword", "minecraft:iron_sword"),
			java.util.Map.entry("golden_sword", "minecraft:golden_sword"),
			java.util.Map.entry("diamond_sword", "minecraft:diamond_sword"),
			java.util.Map.entry("wooden_axe", "minecraft:wooden_axe"),
			java.util.Map.entry("stone_axe", "minecraft:stone_axe"),
			java.util.Map.entry("iron_axe", "minecraft:iron_axe"),
			java.util.Map.entry("golden_axe", "minecraft:golden_axe"),
			java.util.Map.entry("diamond_axe", "minecraft:diamond_axe"),
			java.util.Map.entry("mace", "minecraft:mace"));

	@Test
	void bowCraftingIsDisabledByABarrierRecipe() throws IOException {
		JsonObject bow = recipe("minecraft", "bow");
		assertEquals("minecraft:barrier", bow.getAsJsonObject("result").get("id").getAsString(),
				"原版弓配方必须被替换成屏障配方（结果不是弓 = 不可合成）");
		assertTrue(ingredientsContain(bow, "minecraft:barrier"), "禁用方式：材料是屏障");
	}

	/** 同一批禁用武器也不能被悄悄改回来（剑/斧/弩/重锤）。 */
	@Test
	void everyBannedVanillaWeaponStillYieldsBarrier() throws IOException {
		for (var entry : BANNED.entrySet()) {
			String file = entry.getKey();
			String banned = entry.getValue();
			JsonObject recipe;
			try {
				recipe = recipe("minecraft", file);
			} catch (AssertionError missing) {
				// 少一个禁用文件本身就是回归：这里给出更明确的报错
				fail("原版配方覆盖缺失：data/minecraft/recipe/" + file + ".json（会导致 " + banned + " 又能合成）");
				continue;
			}
			assertEquals("minecraft:barrier", recipe.getAsJsonObject("result").get("id").getAsString(),
					file + " 的禁用配方结果必须是屏障");
			assertTrue(ingredientsContain(recipe, "minecraft:barrier"),
					file + " 的禁用配方材料必须是屏障（否则可能被凑出来）");
			assertNotEquals(banned, recipe.getAsJsonObject("result").get("id").getAsString(),
					file + " 仍在产出被禁物品");
		}
	}

	/** 本模组的配方（data/nbw/recipe）不许偷偷加一条"产出原版弓"的配方。 */
	@Test
	void noModRecipeProducesAVanillaBow() throws IOException {
		Path dir = dir("/data/nbw/recipe");
		List<String> offenders = new ArrayList<>();
		try (Stream<Path> files = Files.list(dir)) {
			for (Path path : files.filter(p -> p.toString().endsWith(".json")).toList()) {
				JsonObject json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
						.getAsJsonObject();
				String result = resultId(json);
				if ("minecraft:bow".equals(result)) {
					offenders.add(path.getFileName().toString());
				}
			}
		}
		assertTrue(offenders.isEmpty(), "这些模组配方会产出原版弓（用户已要求禁用）：" + offenders);
	}

	// ---------------------------------------------------------------- 工具

	private static JsonObject recipe(String namespace, String file) throws IOException {
		Path base = dir("/data/" + namespace + "/recipe");
		Path path = base.resolve(file + ".json");
		assertTrue(Files.isRegularFile(path), "缺少配方文件：" + path);
		try (InputStream in = Files.newInputStream(path)) {
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
					.getAsJsonObject();
		}
	}

	private static Path dir(String classpath) {
		URL url = Objects.requireNonNull(VanillaRecipeBanTest.class.getResource(classpath),
				classpath + " 不在 classpath 上（resources 没进测试运行时）");
		try {
			return Path.of(url.toURI());
		} catch (Exception e) {
			throw new AssertionError(classpath + " 不可遍历", e);
		}
	}

	private static boolean ingredientsContain(JsonObject recipe, String itemId) {
		if (recipe.has("key")) {
			for (var entry : recipe.getAsJsonObject("key").entrySet()) {
				if (itemId.equals(itemOf(entry.getValue()))) {
					return true;
				}
			}
		}
		if (recipe.has("ingredients")) {
			for (JsonElement element : recipe.getAsJsonArray("ingredients")) {
				if (itemId.equals(itemOf(element))) {
					return true;
				}
			}
		}
		return false;
	}

	private static String itemOf(JsonElement element) {
		if (element.isJsonObject()) {
			JsonObject object = element.getAsJsonObject();
			if (object.has("item")) {
				return object.get("item").getAsString();
			}
		}
		return null;
	}

	/** 取一个配方产出的物品 id；形状配方与无序配方都覆盖。 */
	private static String resultId(JsonObject recipe) {
		if (!recipe.has("result")) {
			return null;
		}
		JsonElement result = recipe.get("result");
		if (result.isJsonObject() && result.getAsJsonObject().has("id")) {
			return result.getAsJsonObject().get("id").getAsString();
		}
		if (result.isJsonArray()) {
			// 少数配方（如多产出）会是数组；这里只关心"有没有弓"
			JsonArray array = result.getAsJsonArray();
			if (!array.isEmpty() && array.get(0).isJsonObject() && array.get(0).getAsJsonObject().has("id")) {
				return array.get(0).getAsJsonObject().get("id").getAsString();
			}
		}
		return null;
	}
}
