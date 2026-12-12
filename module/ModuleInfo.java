package com.fireclient.mod.client.module;

import java.util.HashMap;
import java.util.Map;

public final class ModuleInfo {
	private static final Map<String, String> TEXT = new HashMap<>();

	private ModuleInfo() {
	}

	private static void d(String id, String text) {
		TEXT.put(id, text);
	}

	public static String of(String id) {
		String s = TEXT.get(id);
		if (id.equals("discordrpc") && s != null) {
			return s + " Status: " + com.fireclient.mod.client.features.DiscordRpc.status + ".";
		}
		return s == null ? "No description yet." : s;
	}

	static {
		d("armor", "Shows the armor you are wearing on screen with its durability, so you know when a piece is about to break.");
		d("hud_spotify", "Shows the song you are playing in Spotify (cover, name, artist and time) in a bar you can move. It can also float the lyrics in the sky and drift the words around you as particles, in colors you pick. Press the gear to sign in with your own free Spotify app. Words light up as they are sung, and you can shift the sync for each song. Lyrics come from LRCLIB and not every song has them.");
		d("hud_lyrics", "Shows the lyrics of the song you are playing on your screen, in a place you choose. The words light up as they are sung and the next line is shown dimmed below. It uses the Spotify settings (press the gear) for the sign in, the color and the sync shift.");
		d("hats", "Draws the hats from the FireClient store on the heads of every FireClient player. New hats come from the server as pictures, so they appear without updating the mod. Buy and equip them in Cosmetics, Hats.");
		d("customsky", "Recolors your real sky with a free built-in sky (Sunset, Aurora, Galaxy, Rainbow and more) that slowly shifts color. Press the gear to choose one and set how strong it is. Nothing is downloaded.");
		d("discordrpc", "Shows on your Discord profile that you are playing with FireClient and where. Discord must be running.");
		d("particlefilter", "Hides particles you do not want to see: explosions, totem, smoke, crits and hit sparks.");
		d("playeroutline", "Draws a colored outline around players, yourself and/or others, using the game's own glow. Others are outlined only within the set range (20-35 blocks) and never through walls.");
		d("glowtargets", "Makes yourself, all players or the entity you are looking at glow in a color you choose.");
		d("handglow", "A soft colored glow around your hands in first person. It pulses and gets brighter when you attack or use an item.");
		d("hud_combo", "Counts how many hits in a row you land on a target without being hit back.");
		d("hud_compass", "A compass strip at the top of the screen showing the direction you are facing (N, E, S, W).");
		d("hud_coords", "Shows your X, Y and Z position in the world.");
		d("hud_cps", "Shows your clicks per second for the left and right mouse buttons.");
		d("hud_debug", "Replaces the vanilla F3 screen with a colored panel. It slides in smoothly when you press F3 and slides out when you close it. Coordinates glow, and every section has its own color.");
		d("hud_direction", "Shows which way you are facing as a compass direction, like N or SE.");
		d("hud_elytra", "Shows the durability and status of the elytra you are wearing.");
		d("hud_fps", "Shows your frames per second.");
		d("hud_hearts", "Shows your exact health as a number.");
		d("hud_mount", "Shows information about the horse or other mount you are riding.");
		d("hud_items", "Shows how many of the item you are holding you have in your inventory.");
		d("hud_iteminfo", "Shows the name and details of the item in your hand.");
		d("hud_keystrokes", "Shows your movement keys (W, A, S, D), the mouse buttons and the space bar, lighting up when you press them.");
		d("hud_memory", "Shows how much memory (RAM) the game is using.");
		d("hud_mobs", "Shows nearby hostile mobs on screen.");
		d("hud_mouse", "Shows a mouse that lights up its buttons when you click.");
		d("hud_packs", "Shows which resource packs you currently have active.");
		d("hud_ping", "Shows your latency to the server in milliseconds.");
		d("hud_playtime", "Shows how long you have been playing this session.");
		d("hud_potions", "Shows your active potion effects as small icons with the time left beside them, so it takes very little space. The time blinks red when an effect is about to run out.");
		d("hud_reach", "Shows the distance of your last hit, so you can see your reach.");
		d("hud_saturation", "Shows your food saturation level, the hidden value that decides how fast your hunger drops.");
		d("hud_server", "Shows the address of the server you are on, or Singleplayer.");
		d("hud_speed", "Shows how fast you are moving in blocks per second.");
		d("hud_stopwatch", "A simple stopwatch that counts up on your screen.");
		d("hud_clock", "Shows your computer's real time of day.");
		d("tnttimer", "Shows a countdown on lit TNT so you know exactly when it will explode.");
		d("hud_tps", "Shows the server's ticks per second. 20 is perfect, lower means the server is lagging.");
		d("hud_uhc", "A UHC overlay showing the health and food info that matters in UHC games.");

		d("crosshair", "Replaces the vanilla crosshair with your own. Open the settings to draw it pixel by pixel, pick a preset, change the size and color.");
		d("damageindicator", "Shows floating damage numbers above entities when you hurt them.");
		d("hitindicator", "Flashes a marker on your screen when you take damage.");
		d("jumpreset", "Shows whether your jump timing resets knockback correctly when you get hit.");
		d("lowfire", "Lowers the fire overlay on your screen so it doesn't block your view while burning. Turning it on also switches on the bundled Low Fire Blocks resource pack, which makes fire blocks on the ground lower (the game reloads once). Turning it off removes the pack again.");
		d("lowshield", "Lowers the shield in your hand so it doesn't cover the center of the screen. Use the slider to choose how low.");
		d("dropprevention", "Stops you from accidentally dropping items by tapping Q. Hold Ctrl to drop on purpose.");
		d("shieldfix", "Fixes other players' shields (and capes, hats and effects) vanishing for a moment. FireClient cosmetics now stay visible when the server misses a player for a second, and a shield can never go invisible because of a cosmetic or a status color problem: it falls back to the normal shield.");
		d("shield", "Shows your shield state, whether it is raised, on cooldown or broken, and works with custom shields.");
		d("togglesprint", "Keeps you sprinting without holding the sprint key.");
		d("zoom", "Hold the zoom key to zoom in smoothly without changing your FOV setting. While holding it, scroll the mouse wheel to zoom further in or back out. The slider sets how far it zooms at first.");

		d("hidebossbar", "Hides the boss bar at the top of the screen.");
		d("brightness", "Makes everything fully bright, also in caves and at night, without touching your Minecraft brightness setting.");
		d("camera", "Turns on cinematic smooth camera so your mouse movement is smoothed out.");
		d("customchat", "Changes the size of the chat window. Pick a preset in the settings.");
		d("deathinfo", "When you die, a Death waypoint is saved at the spot so you can find your items. It shows on screen when the Waypoints module is on.");
		d("darkmode", "Makes the game menus dark.");
		d("fov", "Locks your field of view to a value of your choice, even above the vanilla slider.");
		d("hud_inventory", "Shows your whole inventory on screen: the three storage rows and the hotbar, with item counts.");
		d("freelook", "Hold the Freelook key (X by default) and move the mouse to look around your character in third person. Your character keeps facing the same way. Let go to return to your normal view.");
		d("hitbox", "Draws the hitbox of every entity near you. The one your crosshair points at turns red.");
		d("itemdespawn", "Shows the time left before a dropped item despawns, floating above the item.");
		d("nofog", "Removes the fog under water and in the Nether so you can see far.");
		d("waypoints", "Shows your waypoints on screen with name and distance. Press B to open the waypoint list (add, delete, color), and N to add a waypoint where you stand right now. Both keys can be changed in the Minecraft controls. Death Info also adds a waypoint at your death spot.");
		d("hypixel", "Automatically says gg a moment after a game ends on Hypixel.");
		d("inventory", "Inventory improvements. Middle-click a slot to lock it so you can't move or drop what's in it by accident.");
		d("itemphysics", "Dropped items lie flat on the ground instead of spinning in the air.");
		d("lightoverlay", "Draws the light level as a number on the ground of every block around you. Red means mobs can spawn there right now, yellow means they can spawn at night, green means it is safe.");
		d("lootglow", "Makes dropped items glow so you can spot them from far away.");
		d("nametags", "Shows the FireClient flame icon next to the name of other FireClient players.");
		d("nickhider", "Hides your real name and shows a different one, which is good for streaming. Choose the name in the settings.");
		d("reconnect", "Adds a Reconnect button to the disconnect screen so you can rejoin quickly.");
		d("shulkertooltips", "Hover over a shulker box, a bundle or an ender chest in any inventory and hold Shift. It opens beside the slot and shows everything inside as a grid. The ender chest shows what it held the last time you opened one.");
		d("containerpeek", "Look at a chest, barrel, furnace, hopper, shulker box or ender chest you have opened before and its contents show up beside the crosshair. Minecraft only sends contents when you open a container, so a block appears here after you have opened it once.");
		d("lowitems", "Makes the items and tools in your hand smaller so they cover less of your view. The slider sets the size.");
		d("soundfilters", "Mutes groups of sounds you don't want to hear. Pick which ones in the settings.");
		d("subtitles", "Turns on the game's subtitles so sounds are shown as text.");
		d("tablist", "Adds a smooth animation to the player list when you press Tab.");
		d("timechanger", "Changes the time of day you see, without changing the real server time. Pick the time in the settings.");
		d("titletweaker", "Hides the big title text that servers put in the middle of your screen.");
		d("toastcontrol", "Hides the pop-up toasts, like recipe and advancement notices.");
		d("tooltips", "Adds extra info to item tooltips, such as durability and the item id.");
		d("uiscaling", "Sets the GUI scale for the game. Choose a number in the settings.");
		d("hidehelmet", "Hides the helmet on your own character, so your head stays visible.");
		d("hidechest", "Hides the chestplate on your own character.");
		d("hidelegs", "Hides the leggings on your own character.");
		d("hideboots", "Hides the boots on your own character.");

		d("soon_color_saturation", "Coming soon: change how vivid the colors of the game look.");
	}
}
