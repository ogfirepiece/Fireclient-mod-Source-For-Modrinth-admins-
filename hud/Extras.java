package com.fireclient.mod.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Extras {
	private static final int ITEM_LIFETIME = 6000;

	private Extras() {
	}

	private static List<Entity> near(Minecraft mc, double radius) {
		if (mc.player == null || mc.level == null) {
			return List.of();
		}
		AABB box = mc.player.getBoundingBox().inflate(radius);
		return mc.level.getEntities(mc.player, box, e -> true);
	}

	public static String mobs(Minecraft mc) {
		int all = 0;
		int hostile = 0;
		for (Entity e : near(mc, 24.0)) {
			if (e instanceof LivingEntity && !(e instanceof Player)) {
				all++;
				if (e.getType().getCategory() == MobCategory.MONSTER) {
					hostile++;
				}
			}
		}
		return all + " (" + hostile + " hostile)";
	}

	public static String totems(Minecraft mc) {
		if (mc.player == null) {
			return "0";
		}
		return String.valueOf(count(mc, Items.TOTEM_OF_UNDYING));
	}

	private static int count(Minecraft mc, net.minecraft.world.item.Item item) {
		int total = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(item)) {
				total += s.getCount();
			}
		}
		return total;
	}

	public static String uhc(Minecraft mc) {
		if (mc.player == null) {
			return "-";
		}
		int gapples = count(mc, Items.GOLDEN_APPLE) + count(mc, Items.ENCHANTED_GOLDEN_APPLE);
		return String.format(Locale.ROOT, "%d gapples | %.1f HP | +%.0f abs", gapples, mc.player.getHealth(), mc.player.getAbsorptionAmount());
	}

	public static String itemInfo(Minecraft mc) {
		if (mc.player == null) {
			return "-";
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held.isEmpty()) {
			return "-";
		}
		String name = held.getHoverName().getString();
		if (held.isDamageableItem()) {
			return name + " " + (held.getMaxDamage() - held.getDamageValue()) + "/" + held.getMaxDamage();
		}
		return held.getCount() > 1 ? name + " x" + held.getCount() : name;
	}

	public static String elytra(Minecraft mc) {
		if (mc.player == null) {
			return "-";
		}
		ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
		String durability = chest.is(Items.ELYTRA) ? (chest.getMaxDamage() - chest.getDamageValue()) + " left" : "no elytra";
		if (mc.player.isFallFlying()) {
			double kmh = mc.player.getDeltaMovement().length() * 20.0 * 3.6;
			return String.format(Locale.ROOT, "%.0f km/h | %s", kmh, durability);
		}
		return durability;
	}

	public static String mount(Minecraft mc) {
		if (mc.player == null || mc.player.getVehicle() == null) {
			return "-";
		}
		Entity v = mc.player.getVehicle();
		double speed = Math.sqrt(v.getDeltaMovement().x * v.getDeltaMovement().x + v.getDeltaMovement().z * v.getDeltaMovement().z) * 20.0;
		if (v instanceof LivingEntity le) {
			return String.format(Locale.ROOT, "%.1f m/s | %.0f/%.0f HP", speed, le.getHealth(), le.getMaxHealth());
		}
		return String.format(Locale.ROOT, "%.1f m/s", speed);
	}

	public static String packs(Minecraft mc) {
		List<String> names = new ArrayList<>();
		try {
			for (var pack : mc.getResourcePackRepository().getSelectedPacks()) {
				String id = pack.getId();
				if (id.equals("vanilla") || id.startsWith("mod/") || id.startsWith("fabric") || id.equals("programmer_art")) {
					continue;
				}
				names.add(pack.getTitle().getString().replace("file/", ""));
			}
		} catch (RuntimeException e) {
			return "?";
		}
		if (names.isEmpty()) {
			return "default";
		}
		String joined = String.join(", ", names);
		return joined.length() > 40 ? joined.substring(0, 38) + ".." : joined;
	}

	public static String despawn(Minecraft mc) {
		int oldest = -1;
		for (Entity e : near(mc, 32.0)) {
			if (e instanceof ItemEntity item) {
				oldest = Math.max(oldest, item.getAge());
			}
		}
		if (oldest < 0) {
			return "-";
		}
		int left = Math.max(0, ITEM_LIFETIME - oldest) / 20;
		return left / 60 + ":" + String.format(Locale.ROOT, "%02d", left % 60);
	}

	public static List<String[]> debug(Minecraft mc, int fps) {
		List<String[]> out = new ArrayList<>();
		out.add(new String[] {"FPS", String.valueOf(fps)});
		if (mc.player == null || mc.level == null) {
			return out;
		}
		out.add(new String[] {"XYZ", String.format(Locale.ROOT, "%.2f / %.2f / %.2f", mc.player.getX(), mc.player.getY(), mc.player.getZ())});
		out.add(new String[] {"Block", mc.player.blockPosition().getX() + " " + mc.player.blockPosition().getY() + " " + mc.player.blockPosition().getZ()});
		out.add(new String[] {"Facing", String.format(Locale.ROOT, "%.1f / %.1f", Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot())});
		var pos = mc.player.blockPosition();
		out.add(new String[] {"Light", mc.level.getBrightness(LightLayer.BLOCK, pos) + " (sky " + mc.level.getBrightness(LightLayer.SKY, pos) + ")"});
		out.add(new String[] {"TPS", String.format(Locale.ROOT, "%.1f", Stats.tps())});
		Runtime rt = Runtime.getRuntime();
		out.add(new String[] {"RAM", (rt.totalMemory() - rt.freeMemory()) / 1_048_576L + " / " + rt.maxMemory() / 1_048_576L + " MB"});
		return out;
	}
}
