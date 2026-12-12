package com.fireclient.mod.client;

import com.fireclient.mod.FireClientMod;
import com.fireclient.mod.client.config.ModConfig;
import com.fireclient.mod.client.cosmetics.Cosmetics;
import com.fireclient.mod.client.features.Features;
import com.fireclient.mod.client.features.Overlays;
import com.fireclient.mod.client.features.Reconnect;
import com.fireclient.mod.client.screen.FireScreen;
import com.fireclient.mod.client.hud.Stats;
import com.fireclient.mod.client.module.Modules;
import com.fireclient.mod.client.net.FireNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import com.fireclient.mod.client.hud.HudRenderer;
import com.fireclient.mod.client.hud.TabListAnimator;
import com.fireclient.mod.client.screen.FireClientScreen;
import com.fireclient.mod.client.screen.PartnerServersScreen;
import com.fireclient.mod.client.screen.WelcomeScreen;
import com.fireclient.mod.client.ui.FireUi;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class FireClientModClient implements ClientModInitializer {
	private static KeyMapping openSettingsKey;
	private static KeyMapping zoomKey;
	private static KeyMapping freelookKey;
	private static KeyMapping wpOpenKey;
	private static KeyMapping wpAddKey;
	private static KeyMapping fxKey;
	private static KeyMapping callAcceptKey;
	private static KeyMapping callDeclineKey;
	private static KeyMapping phoneToggleKey;
	private static KeyMapping phoneOpenKey;
	private static KeyMapping callMuteKey;
	private static KeyMapping callCamKey;
	private static KeyMapping callFlipKey;
	private static KeyMapping cameraPhotoKey;
	private static KeyMapping cameraVideoKey;
	private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("HH:mm:ss");

	@Override
	public void onInitializeClient() {
		ModConfig.get();
		FireNet.start();
		com.fireclient.mod.client.pets.Pets.init();
		com.fireclient.mod.client.spotify.Spotify.start();
		com.fireclient.mod.client.features.DiscordRpc.start();
		FireNet.setIncomingListener(msg -> {
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> {
				if (com.fireclient.mod.client.screen.FriendsScreen.isChatOpenWith(msg.from())) {
					return;
				}
				String from = FireNet.friends.stream().filter(f -> f.uuid().equals(msg.from())).map(FireNet.Profile::name).findFirst().orElse("Friend");
				com.fireclient.mod.client.media.MediaRef media = com.fireclient.mod.client.media.MediaRef.parse(msg.text());
				String text = media != null ? (media.video() ? "sent you a video" : "sent you a photo")
						: com.fireclient.mod.client.features.WorldInvite.parse(msg.text()) != null
						? "invited you to their world!"
						: com.fireclient.mod.client.features.ChatFilter.isBlocked(msg.text()) ? "(message hidden by the chat filter)" : msg.text();
				com.fireclient.mod.client.phone.PhoneUi.pushMessage("Messenger", from + ": " + text, from);
			});
		});

		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) ->
				com.fireclient.mod.client.features.TooltipExtras.apply(stack, flag.isAdvanced(), lines));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			com.fireclient.mod.client.phone.VoiceChat.stop();
			Features.shutdown();
			FireNet.goOffline();
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			Stats.resetSession();
			Reconnect.remember(client);
		});
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide()) {
				Stats.onAttack(Minecraft.getInstance(), entity);
				Overlays.onAttack(entity);
			}
			return InteractionResult.PASS;
		});

		com.fireclient.mod.client.ui.Theme.apply();
		KeyMapping.Category category = KeyMapping.Category.register(FireClientMod.id("main"));
		openSettingsKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.open_settings", "KEY_RSHIFT", 344, category));
		zoomKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.zoom", "KEY_C", 67, category));

		freelookKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.freelook", "KEY_X", 88, category));

		wpOpenKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.waypoints", "KEY_B", 66, category));

		callAcceptKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.call_accept", "KEY_Y", 89, category));
		callDeclineKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.call_decline", "KEY_H", 72, category));
		phoneToggleKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.phone_toggle", "KEY_O", 79, category));
		phoneOpenKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.phone_open", "KEY_P", 80, category));
		callMuteKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.call_mute", "KEY_M", 77, category));
		callCamKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.call_camera", "KEY_COMMA", 44, category));
		callFlipKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.call_flip", "KEY_PERIOD", 46, category));
		cameraPhotoKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.camera_photo", "KEY_F8", 297, category));
		cameraVideoKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.camera_video", "KEY_F9", 298, category));
		wpAddKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.waypoint_add", "KEY_N", 78, category));

		fxKey = KeyMappingHelper.registerKeyMapping(com.fireclient.mod.client.Keys.mapping("key.fireclient.fx_menu", "KEY_G", 71, category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, FireClientMod.id("hud"), HudRenderer::render);

		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, TabListAnimator::wrap);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, deltaTracker) -> {
			if (Modules.flag("crosshair", false) && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
				drawCrosshair(graphics);
			} else {
				vanilla.extractRenderState(graphics, deltaTracker);
			}
		});

		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (graphics, deltaTracker) -> {
			if (!Modules.flag("hidebossbar", false)) {
				vanilla.extractRenderState(graphics, deltaTracker);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, vanilla -> (graphics, deltaTracker) -> {
			if (!Modules.flag("titletweaker", false)) {
				vanilla.extractRenderState(graphics, deltaTracker);
				return;
			}
			Minecraft mc = Minecraft.getInstance();
			float scale = 0.6F;
			float w = mc.getWindow().getGuiScaledWidth();
			float h = mc.getWindow().getGuiScaledHeight();
			graphics.pose().pushMatrix();
			graphics.pose().translate(w / 2.0F * (1.0F - scale), h * 0.02F);
			graphics.pose().scale(scale, scale);
			vanilla.extractRenderState(graphics, deltaTracker);
			graphics.pose().popMatrix();
		});

		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
			Component text = overlay ? message : Features.hideNick(message);
			if (overlay || !ModConfig.get().chatTimestamps) {
				return text;
			}
			return Component.literal("[" + LocalTime.now().format(TIMESTAMP) + "] ")
					.withStyle(ChatFormatting.GRAY).append(text);
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				Features.onGameMessage(message);
			}
		});

		ClientTickEvents.START_CLIENT_TICK.register(Features::preTick);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openSettingsKey.consumeClick()) {
				com.fireclient.mod.client.ScreenNav.set(client, new FireClientScreen(null));
			}
			while (callAcceptKey.consumeClick()) {
				com.fireclient.mod.client.phone.CallManager.accept();
			}
			while (callDeclineKey.consumeClick()) {
				com.fireclient.mod.client.phone.CallManager.declineOrHangup();
			}
			while (phoneToggleKey.consumeClick()) {
				com.fireclient.mod.client.phone.PhoneHud.open = !com.fireclient.mod.client.phone.PhoneHud.open;
			}
			while (phoneOpenKey.consumeClick()) {
				if (client.screen == null) {
					com.fireclient.mod.client.ScreenNav.set(client, new com.fireclient.mod.client.screen.FriendsScreen(null));
				}
			}
			while (callMuteKey.consumeClick()) {
				com.fireclient.mod.client.phone.CallManager.toggleMute();
			}
			while (callCamKey.consumeClick()) {
				com.fireclient.mod.client.phone.CallManager.toggleCamera();
			}
			while (callFlipKey.consumeClick()) {
				com.fireclient.mod.client.phone.CallManager.flipCamera();
			}
			while (cameraPhotoKey.consumeClick()) {
				com.fireclient.mod.client.phone.CameraApp.takePhoto();
			}
			while (cameraVideoKey.consumeClick()) {
				com.fireclient.mod.client.phone.CameraApp.toggleRecording();
			}
			com.fireclient.mod.client.phone.CameraApp.tick(client);
			com.fireclient.mod.client.phone.CallManager.tick(client);
			com.fireclient.mod.client.phone.VideoFeed.tick(client);
			ZoomHandler.tick(client, zoomKey);
			while (wpOpenKey.consumeClick()) {
				com.fireclient.mod.client.ScreenNav.set(client, new com.fireclient.mod.client.screen.WaypointScreen(null));
			}
			while (wpAddKey.consumeClick()) {
				addWaypointHere(client);
			}
			while (fxKey.consumeClick()) {
				if (client.player != null) {
					com.fireclient.mod.client.ScreenNav.set(client, new com.fireclient.mod.client.screen.EmoteWheelScreen(fxKey));
				}
			}
			com.fireclient.mod.client.cosmetics.Emotes.tick(client);
			Cosmetics.tick(client);
			Modules.tick(client);
			Features.tick(client, freelookKey);
			Overlays.tick(client);
		});

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			Features.screenOpened(screen);
			ScreenEvents.remove(screen).register(Features::screenClosed);

			if (screen instanceof JoinMultiplayerScreen) {
				FireUi.addWidget(screen, Button.builder(Component.literal("Partner Servers"),
								b -> com.fireclient.mod.client.ScreenNav.set(client, new PartnerServersScreen(screen)))
						.bounds(scaledWidth - 110, 6, 104, 20).build());
			}

			if (screen.getClass() == TitleScreen.class && !ModConfig.get().customTitle) {
				FireUi.addWidget(screen, Button.builder(Component.empty(), b -> {
							ModConfig.get().customTitle = true;
							ModConfig.save();
							com.fireclient.mod.client.ScreenNav.set(client, new com.fireclient.mod.client.screen.FireTitleScreen());
						})
						.bounds(scaledWidth - 28, scaledHeight - 28, 20, 20)
						.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Change to FireClient screen")))
						.build());
			}

			if (screen instanceof DisconnectedScreen && Modules.flag("reconnect", false) && Reconnect.available()) {
				FireUi.addWidget(screen, Button.builder(Component.literal("Reconnect"),
								b -> Reconnect.connect(client, screen))
						.bounds(scaledWidth / 2 - 50, 6, 100, 20).build());
			}

			if (screen instanceof net.minecraft.client.gui.screens.DeathScreen && Modules.flag("deathinfo", false)) {
				com.fireclient.mod.client.waypoint.Waypoints.onDeath(client);
			}

			if (screen instanceof AbstractContainerScreen) {
				com.fireclient.mod.client.features.ContainerPeek.opened(client, screen);
				ScreenEvents.remove(screen).register(closed -> com.fireclient.mod.client.features.ContainerPeek.closed(client, closed));
				ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) ->
						com.fireclient.mod.client.features.ShulkerPeek.render(graphics, s.width, s.height));
			}

			if (!(screen instanceof FireScreen)) {
				ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> {
					if (Modules.flag("darkmode", false)) {
						graphics.fill(0, 0, s.width, s.height, 0x66000000);
					}
				});
			}

			if (screen instanceof PauseScreen && ModConfig.get().confirmDisconnect) {
				hookDisconnect(screen);
			}

			if (screen instanceof TitleScreen || screen instanceof JoinMultiplayerScreen || screen instanceof SelectWorldScreen) {
				ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) ->
						FireUi.menuFlair(graphics, s.width, s.height));
			}

			if (wantsWatermark(screen)) {
				ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> {
							if (client.level != null || s instanceof SelectWorldScreen) {
								FireUi.watermark(graphics, client.font, s.width, s.height, 0);
							}
						});
			}
		});
	}

	private static void drawCrosshair(net.minecraft.client.gui.GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		com.fireclient.mod.client.features.CrosshairDesign.drawHud(g, mc.getWindow().getGuiScaledWidth() / 2, mc.getWindow().getGuiScaledHeight() / 2);
	}

	private static boolean wantsWatermark(Screen screen) {
		return screen instanceof AbstractContainerScreen
				|| screen instanceof PauseScreen
				|| screen instanceof SelectWorldScreen;
	}

	private static void hookDisconnect(Screen screen) {
		String disconnect = Component.translatable("menu.disconnect").getString();
		String toTitle = Component.translatable("menu.returnToMenu").getString();
		try {
			Field field = null;
			for (Field f : Button.class.getDeclaredFields()) {
				if (Button.OnPress.class.isAssignableFrom(f.getType())) {
					field = f;
					break;
				}
			}
			if (field == null) {
				return;
			}
			field.setAccessible(true);
			for (GuiEventListener child : screen.children()) {
				if (!(child instanceof Button button)) {
					continue;
				}
				String label = button.getMessage().getString();
				if (!label.equals(disconnect) && !label.equals(toTitle)) {
					continue;
				}
				Component original = button.getMessage();
				Button.OnPress press = (Button.OnPress) field.get(button);
				long[] armed = {0L};
				field.set(button, (Button.OnPress) b -> {
					long now = System.currentTimeMillis();
					if (now - armed[0] < 3000L) {
						armed[0] = 0L;
						press.onPress(b);
					} else {
						armed[0] = now;
						b.setMessage(Component.literal("Click again to confirm").withStyle(ChatFormatting.RED));
					}
				});
				ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> {
					if (armed[0] != 0L && System.currentTimeMillis() - armed[0] >= 3000L) {
						armed[0] = 0L;
						button.setMessage(original);
					}
				});
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			FireClientMod.LOGGER.warn("Could not hook the disconnect button", e);
		}
	}

	private static void addWaypointHere(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}
		int n = com.fireclient.mod.client.waypoint.Waypoints.all().size() + 1;
		int[] colors = com.fireclient.mod.client.waypoint.Waypoints.COLORS;
		com.fireclient.mod.client.waypoint.Waypoints.add(client, "Waypoint " + n, Double.NaN, Double.NaN, Double.NaN, colors[(n - 1) % colors.length]);
		com.fireclient.mod.client.features.Overlays.notice("Waypoint " + n + " added here");
	}
}
