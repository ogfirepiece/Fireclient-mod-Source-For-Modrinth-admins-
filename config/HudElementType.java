package com.fireclient.mod.client.config;

public enum HudElementType {
	INFO("Info panel", "Info", 0.012F, 0.020F, true, false),
	FPS("FPS", "FPS", 0.012F, 0.020F, true, true),
	CPS("CPS", "CPS", 0.012F, 0.085F, true, true),
	PING("Ping", "Ping", 0.012F, 0.150F, true, true),
	COORDS("Coordinates", "XYZ", 0.012F, 0.215F, true, true),
	DIRECTION("Facing", "Facing", 0.012F, 0.280F, true, true),
	CLOCK("Clock", "Time", 0.012F, 0.345F, false, true),
	MEMORY("Memory", "RAM", 0.012F, 0.410F, false, true),
	COMPASS("Direction HUD", "Dir", 0.380F, 0.020F, false, false),
	ARMOR("Armor status", "Armor", 0.012F, 0.520F, true, false),
	KEYSTROKES("Keystrokes", "Keys", 0.860F, 0.700F, true, false),
	COMBO("Combo Display", "Combo", 0.200F, 0.020F, false, true),
	SPEED("Speed Meter", "Speed", 0.200F, 0.085F, false, true),
	PLAYTIME("Playtime", "Playtime", 0.200F, 0.150F, false, true),
	SATURATION("Saturation", "Sat", 0.200F, 0.215F, false, true),
	HEARTS("Hearts", "HP", 0.200F, 0.280F, false, true),
	REACH("Reach Display", "Reach", 0.200F, 0.345F, false, true),
	ITEMS("Item Counter", "Items", 0.200F, 0.410F, false, true),
	TPS("TPS", "TPS", 0.200F, 0.475F, false, true),
	POTIONS("Potion Effects", "FX", 0.012F, 0.700F, false, false),
	STOPWATCH("Stopwatch", "Watch", 0.200F, 0.605F, false, true),
	SERVER("Server", "IP", 0.200F, 0.670F, false, true),
	MOBS("Mob Overlay", "Mobs", 0.380F, 0.085F, false, false),
	UHC("UHC Overlay", "UHC", 0.380F, 0.280F, false, false),
	ITEMINFO("Item Info", "Item", 0.380F, 0.345F, false, false),
	ELYTRA("Elytra", "Elytra", 0.380F, 0.410F, false, false),
	MOUNT("Mount", "Mount", 0.380F, 0.475F, false, false),
	PACKS("Pack Display", "Packs", 0.380F, 0.540F, false, false),
	DEBUG("Custom F3", "F3", 0.620F, 0.020F, false, false),
	MOUSE("Mousestrokes", "Mouse", 0.860F, 0.600F, false, false),
	INVENTORY("Inventory HUD", "Inv", 0.700F, 0.700F, false, false),
	SPOTIFY("Spotify", "Music", 0.012F, 0.840F, false, false),
	LYRICS("Lyrics", "Lyrics", 0.300F, 0.780F, false, false);

	public final String displayName;
	public final String tag;

	public final float defX;
	public final float defY;
	public final boolean defEnabled;

	public final boolean infoLine;

	HudElementType(String displayName, String tag, float defX, float defY, boolean defEnabled, boolean infoLine) {
		this.displayName = displayName;
		this.tag = tag;
		this.defX = defX;
		this.defY = defY;
		this.defEnabled = defEnabled;
		this.infoLine = infoLine;
	}
}
