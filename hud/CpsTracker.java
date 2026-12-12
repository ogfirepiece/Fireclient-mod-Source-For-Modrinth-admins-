package com.fireclient.mod.client.hud;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

public final class CpsTracker {
	private final ArrayDeque<Long> left = new ArrayDeque<>();
	private final ArrayDeque<Long> right = new ArrayDeque<>();
	private boolean wasLeftDown;
	private boolean wasRightDown;

	public void poll(Minecraft mc) {
		long now = System.currentTimeMillis();
		boolean leftDown = mc.options.keyAttack.isDown();
		boolean rightDown = mc.options.keyUse.isDown();

		if (leftDown && !wasLeftDown) {
			left.addLast(now);
		}
		if (rightDown && !wasRightDown) {
			right.addLast(now);
		}
		wasLeftDown = leftDown;
		wasRightDown = rightDown;

		prune(left, now);
		prune(right, now);
	}

	private static void prune(ArrayDeque<Long> clicks, long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
			clicks.removeFirst();
		}
	}

	public int left() {
		return left.size();
	}

	public int right() {
		return right.size();
	}
}
