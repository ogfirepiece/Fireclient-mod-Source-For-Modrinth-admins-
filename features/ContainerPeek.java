package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ContainerPeek {
	private record Entry(String block, List<ItemStack> items) {
	}

	private static final Map<String, Entry> CACHE = new HashMap<>();
	private static List<ItemStack> ender = new ArrayList<>();
	private static BlockPos openPos;
	private static String openDim;

	private ContainerPeek() {
	}

	public static List<ItemStack> ender() {
		return ender.isEmpty() ? null : ender;
	}

	private static String dim(Minecraft mc) {
		return mc.level == null ? "" : String.valueOf(mc.level.dimension());
	}

	private static String key(String dim, BlockPos pos) {
		return dim + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	public static void opened(Minecraft mc, Screen screen) {
		openPos = null;
		if (mc.level == null || !(screen instanceof AbstractContainerScreen<?> acs) || acs.getMenu() instanceof InventoryMenu) {
			return;
		}
		if (mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
			openPos = b.getBlockPos();
			openDim = dim(mc);
		}
	}

	public static void closed(Minecraft mc, Screen screen) {
		try {
			if (openPos == null || mc.level == null || !(screen instanceof AbstractContainerScreen<?> acs) || acs.getMenu() instanceof InventoryMenu) {
				return;
			}
			List<Slot> slots = acs.getMenu().slots;
			int n = Math.min(54, slots.size() - 36);
			if (n <= 0) {
				return;
			}
			List<ItemStack> items = new ArrayList<>();
			boolean any = false;
			for (int i = 0; i < n; i++) {
				ItemStack s = slots.get(i).getItem().copy();
				any |= !s.isEmpty();
				items.add(s);
			}
			BlockState state = mc.level.getBlockState(openPos);
			if (state.is(Blocks.ENDER_CHEST)) {
				ender = any ? items : new ArrayList<>();
				return;
			}
			String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
			String k = key(openDim, openPos);
			if (any) {
				CACHE.put(k, new Entry(id, items));
			} else {
				CACHE.remove(k);
			}
			BlockPos other = otherHalf(mc, openPos, state);
			if (other != null) {
				String ok = key(openDim, other);
				if (any) {
					CACHE.put(ok, new Entry(id, items));
				} else {
					CACHE.remove(ok);
				}
			}
		} catch (RuntimeException ignored) {
		}
	}

	private static BlockPos otherHalf(Minecraft mc, BlockPos pos, BlockState state) {
		if (!state.hasProperty(ChestBlock.TYPE) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
			return null;
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos p = pos.relative(d);
			BlockState s = mc.level.getBlockState(p);
			if (s.getBlock() == state.getBlock() && s.hasProperty(ChestBlock.TYPE) && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE
					&& s.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
				return p;
			}
		}
		return null;
	}

	public static void renderWorld(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Modules.flag("containerpeek", false) || mc.level == null || mc.player == null) {
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK) {
			return;
		}
		try {
			BlockPos pos = b.getBlockPos();
			BlockState state = mc.level.getBlockState(pos);
			List<ItemStack> items;
			String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
			if (state.is(Blocks.ENDER_CHEST)) {
				items = ender();
			} else {
				Entry e = CACHE.get(key(dim(mc), pos));
				if (e != null && !e.block.equals(id)) {
					CACHE.remove(key(dim(mc), pos));
					e = null;
				}
				items = e == null ? null : e.items;
			}
			if (items == null || items.isEmpty()) {
				return;
			}
			int[] size = ShulkerPeek.gridSize(items);
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			int x = Math.min(sw - size[0] - 2, sw / 2 + 16);
			int y = Math.max(2, Math.min(sh - size[1] - 2, sh / 2 - size[1] / 2));
			ShulkerPeek.grid(g, state.getBlock().getName().getString(), items, x, y, pos);
		} catch (RuntimeException ignored) {
		}
	}
}
