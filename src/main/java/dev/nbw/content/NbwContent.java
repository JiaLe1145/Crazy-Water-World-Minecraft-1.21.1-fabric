package dev.nbw.content;

import dev.nbw.NBW;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * 我们的方块与方块实体注册（M2-4）。
 *
 * <p>注册写法照旧仓库 {@code SpikeContent}（那套在 1.21.1 + Yarn build.3 下编译并跑通过），
 * 不照教程、不照 Mojmap 名——本项目用 Yarn，抄错过 4 次映射名之后已经定死规矩。
 */
public final class NbwContent {

	public static final String RAFT_CORE = "raft_core";
	public static final String SAIL = "sail";
	public static final String OAR = "oar";
	public static final String REMOTE = "remote";
	public static final String ROPE = "rope";
	public static final String GRAPNEL = "grapnel";
	public static final String FRESH_WATER = "fresh_water";
	public static final String SEAWATER_FILTER = "seawater_filter";
	public static final String MEDICAL_KIT = "medical_kit";
	public static final String COMPOST_FARM = "compost_farm";
	public static final String KITCHEN = "kitchen";
	public static final String GENERATOR = "generator";
	public static final String REPAIR_TABLE = "repair_table";
	public static final String BALLISTA = "ballista";
	public static final String CATAPULT = "catapult";
	public static final String RAM = "ram";
	public static final String BALLISTA_BOLT = "ballista_bolt";
	public static final String BANDAGE = "bandage";
	public static final String WATER_PISTOL = "water_pistol";
	public static final String HAND_CROSSBOW = "hand_crossbow";
	public static final String HARPOON_GUN = "harpoon_gun";
	public static final String MUSKET = "musket";
	public static final String JAVELIN = "javelin";
	/** 石矛（2026-11-25）：左键戳击 3HP + 右键投掷 5HP；贴图/配方取自 1.21.11 原版石矛。 */
	public static final String STONE_SPEAR = "stone_spear";
	/** 钩爪枪（2026-12-02）：右键打出绳索箭，命中 2HP + 3 格/秒拖拽。 */
	public static final String GRAPPLE_GUN = "grapple_gun";
	/** 绳索箭（2026-12-02）：钩爪枪的弹药。 */
	public static final String ROPE_ARROW = "rope_arrow";

	public static RaftCoreBlock raftCore;
	public static SailBlock sail;
	public static OarBlock oar;
	public static Item remote;
	public static Item rope;
	public static Item grapnel;
	public static Item freshWater;
	public static Item bandage;
	public static WaterPistolItem waterPistol;
	public static SeawaterFilterBlock seawaterFilter;
	public static MedicalKitBlock medicalKit;
	public static ItemProductBlock compostFarm;
	public static ItemProductBlock kitchen;
	public static GeneratorBlock generator;
	public static RepairTableBlock repairTable;
	public static BallistaBlock ballista;
	public static CatapultBlock catapult;
	public static RamBlock ram;
	public static Item ballistaBolt;
	public static RangedWeaponItem handCrossbow;
	public static RangedWeaponItem harpoonGun;
	public static RangedWeaponItem musket;
	public static RangedWeaponItem javelin;
	/** 石矛：注册在 {@link NbwWeapons#register()}（近战表驱动），这里只留引用给投掷实体/物品组用。 */
	public static SpearItem stoneSpear;
	/** 钩爪枪（远程控制武器，2026-12-02）。 */
	public static GrappleGunItem grappleGun;
	/** 绳索箭弹药（2026-12-02）；钩爪枪与它的掉落实体都引用这里。 */
	public static Item ropeArrow;
	public static BlockEntityType<RaftCoreBlockEntity> raftCoreEntity;

	private NbwContent() {
	}

	public static void register() {
		raftCore = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, RAFT_CORE),
				new RaftCoreBlock(AbstractBlock.Settings.create()
						.strength(8.0f, 12.0f)     // 炸不轻易掉：筏心是队伍命脉，不是随手拆的
						.requiresTool()
						.luminance(s -> s.get(RaftCoreBlock.WRECKAGE) == Boolean.TRUE ? 2 : 10)));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, RAFT_CORE),
				new BlockItem(raftCore, new Item.Settings()));

		sail = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, SAIL),
				new SailBlock(AbstractBlock.Settings.create()
						.strength(-1.0f, 3600000.0f).nonOpaque().noCollision()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, SAIL),
				new BlockItem(sail, new Item.Settings()));

		// 桨台（问题③起只剩装饰）：推进功能已随遥控器删除，方块与物品注册保留（旧存档不炸），局内拿不到。
		oar = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, OAR),
				new OarBlock(AbstractBlock.Settings.create().strength(2.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, OAR),
				new BlockItem(oar, new Item.Settings()));

		// 海水过滤器（M4-4，01 §10）：放在筏上右键运转，产出淡水。功率池本轮不做。
		seawaterFilter = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, SEAWATER_FILTER),
				new SeawaterFilterBlock(AbstractBlock.Settings.create().strength(2.5f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, SEAWATER_FILTER),
				new BlockItem(seawaterFilter, new Item.Settings()));

		// 医疗箱（M4-4）：止血 + 接骨 + 治疗 5 HP，60s 冷却。
		medicalKit = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, MEDICAL_KIT),
				new MedicalKitBlock(AbstractBlock.Settings.create().strength(2.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, MEDICAL_KIT),
				new BlockItem(medicalKit, new Item.Settings()));

		// 堆肥农场 / 厨台（M4-4，02 §7）：堆肥 45s→2 营养原料，厨台 20s→1 熟食。
		compostFarm = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, COMPOST_FARM),
				new ItemProductBlock(() -> new ItemStack(net.minecraft.item.Items.BREAD, 2), "面包 2 个", 45,
						AbstractBlock.Settings.create().strength(1.5f)));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, COMPOST_FARM),
				new BlockItem(compostFarm, new Item.Settings()));
		kitchen = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, KITCHEN),
				new ItemProductBlock(() -> new ItemStack(net.minecraft.item.Items.COOKED_COD), "熟鳕鱼 1 个", 20,
						AbstractBlock.Settings.create().strength(2.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, KITCHEN),
				new BlockItem(kitchen, new Item.Settings()));

		// 电鳗发电机（M4 补，02 §7）：右键给本队电量池充能。
		generator = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, GENERATOR),
				new GeneratorBlock(AbstractBlock.Settings.create().strength(2.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, GENERATOR),
				new BlockItem(generator, new Item.Settings()));

		// 修理台（M4 补，02 §7）：1 电，修筏心 / 重置沉筏倒计时。
		repairTable = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, REPAIR_TABLE),
				new RepairTableBlock(AbstractBlock.Settings.create().strength(2.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, REPAIR_TABLE),
				new BlockItem(repairTable, new Item.Settings()));

		// 弩炮（09 §2.2 设施武器）：放上筏自动打敌方；7♥/发、32 格、1 电、风暴 −50%。
		ballista = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, BALLISTA),
				new BallistaBlock(AbstractBlock.Settings.create().strength(3.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, BALLISTA),
				new BlockItem(ballista, new Item.Settings()));

		// 投石机（09 §2.2 设施武器）：40 格拆家，只打敌方筏心；12♥/发、0 电、5s 一发。
		catapult = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, CATAPULT),
				new CatapultBlock(AbstractBlock.Settings.create().strength(3.5f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, CATAPULT),
				new BlockItem(catapult, new Item.Settings()));

		// 撞角（09 §2.2 设施武器）：筏在移动时对贴到筏心的敌人造成撞击伤害；2 电、8♥/次。
		ram = Registry.register(Registries.BLOCK, Identifier.of(NBW.MOD_ID, RAM),
				new RamBlock(AbstractBlock.Settings.create().strength(3.0f).requiresTool()));
		Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, RAM),
				new BlockItem(ram, new Item.Settings()));

		// 弩炮弹药（09 §2.2「需弹药（铁+木合成）」）：铁锭 + 2 木板 → 4 发。
		ballistaBolt = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, BALLISTA_BOLT),
				new Item(new Item.Settings()));

		// 远程武器（M4-7，09 §2.2）：右键 hitscan。伤害 HP / 装填 tick / 射程 格 / 拉近 格。
		// 09 §2.2 表里的伤害单位是 ♥，这里 ×2 换成 HP（与近战表口径一致：
		// weapons.json 里 cutlass 6.0 就是 3.0♥）。之前直接抄了 ♥ 值，远程实际只有一半伤害（2026-11-19 修）。
		// 2026-11-19 平衡下调：火铳 20 -> 7（3.5♥，用户指定），其余同步降到同一量级。
		handCrossbow = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, HAND_CROSSBOW),
				new RangedWeaponItem(new RangedWeaponItem.Spec("hand_crossbow", 7.0, 32, 26.0, 0.0),
						new Item.Settings().maxCount(1)));
		harpoonGun = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, HARPOON_GUN),
				new RangedWeaponItem(new RangedWeaponItem.Spec("harpoon_gun", 6.0, 60, 18.0, 3.0),
						new Item.Settings().maxCount(1)));
		musket = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, MUSKET),
				new RangedWeaponItem(new RangedWeaponItem.Spec("musket", 7.0, 90, 34.0, 0.0),
						new Item.Settings().maxCount(1)));
		javelin = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, JAVELIN),
				new RangedWeaponItem(new RangedWeaponItem.Spec("javelin", 8.0, 40, 20.0, 0.0),
						new Item.Settings().maxCount(1)));

		// 遥控器（问题③）：每筏一个，拿在手上右键进入/退出移动模式。不是武器、不是方块，纯物品。
		remote = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, REMOTE),
				new Item(new Item.Settings().maxCount(1)));

		// 绳索 / 钩竿（09 §2.3 控制工具）：右键使用，绳索拉落水队友、钩竿拉敌方。
		rope = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, ROPE),
				new ToolItem(false, new Item.Settings().maxCount(1)));
		grapnel = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, GRAPNEL),
				new ToolItem(true, new Item.Settings().maxCount(1)));

		// 钩爪枪 + 绳索箭（2026-12-02，用户定制）：右键打出绳索箭 → 命中玩家 2HP，
		// 然后以 3 格/秒把目标拽向射击者；被拉者连按 10 次潜行可挣脱；射击冷却 40s（原版冷却）。
		// 弹药消耗背包里的绳索箭；创造模式免弹药。
		grappleGun = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, GRAPPLE_GUN),
				new GrappleGunItem(new Item.Settings().maxCount(1)));
		ropeArrow = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, ROPE_ARROW),
				new Item(new Item.Settings()));

		// 淡水（M4-2）：右键喝一口，水分 +40；从补给箱里出。
		freshWater = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, FRESH_WATER),
				new FreshWaterItem(new Item.Settings().maxCount(16)));

		// 绷带（M3 补，02 §3）：右键止血 + 骨折 −30s；医疗箱产出。
		bandage = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, BANDAGE),
				new BandageItem(new Item.Settings().maxCount(16)));

		// 水弹枪（09 §2.3）：右键 4 格内灭火 + 止血，不造成伤害；从补给箱出。
		waterPistol = Registry.register(Registries.ITEM, Identifier.of(NBW.MOD_ID, WATER_PISTOL),
				new WaterPistolItem(new Item.Settings().maxCount(16)));

		raftCoreEntity = Registry.register(Registries.BLOCK_ENTITY_TYPE,
				Identifier.of(NBW.MOD_ID, RAFT_CORE),
				net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder
						.create(RaftCoreBlockEntity::new, raftCore).build());

		// 船帆下面的方块也不许拆（用户 2026-11-25）：
		// 帆自己已经 strength(-1) 不可破坏，但玩家还能从下面把甲板掏掉 —— 帆会浮空、筏体缺角。
		// 这里在"破坏之前"拦一道：正上方是帆就拒绝，并给玩家一句人话提示。
		net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(
				(world, player, pos, state, blockEntity) -> {
					if (world.getBlockState(pos.up()).getBlock() instanceof SailBlock) {
						if (player != null) {
							player.sendMessage(net.minecraft.text.Text.literal(
									"§c[cww] 船帆下面的方块不能拆（先处理上面的船帆）"), true);
						}
						return false;
					}
					return true;
				});

		NBW.LOGGER.info("[content] registered block={} be={} sail={} oar={} remote={}",
				Registries.BLOCK.getId(raftCore), Registries.BLOCK_ENTITY_TYPE.getId(raftCoreEntity),
				Registries.BLOCK.getId(sail), Registries.BLOCK.getId(oar),
				Registries.ITEM.getId(remote));
	}

	/** 给 raft 适配层拿：注册后的方块实例。 */
	public static Block block() {
		return raftCore;
	}
}
