package com.fireclient.mod.client.features;

import com.fireclient.mod.client.module.Modules;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class Freelook {
	private static boolean active;
	private static float yaw;
	private static float pitch;
	private static CameraType saved;

	private Freelook() {
	}

	public static boolean active() {
		return active;
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}

	public static void turn(double dx, double dy) {
		yaw += (float) dx * 0.15F;
		pitch = Mth.clamp(pitch + (float) dy * 0.15F, -90.0F, 90.0F);
	}

	public static void tick(Minecraft mc, KeyMapping key) {
		boolean want = Modules.flag("freelook", false) && mc.player != null && key.isDown() && !Features.hasScreen(mc);
		if (want && !active) {
			active = true;
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			saved = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!want && active) {
			active = false;
			if (saved != null) {
				mc.options.setCameraType(saved);
			}
			saved = null;
		} else if (active && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
	}
}
