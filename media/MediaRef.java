package com.fireclient.mod.client.media;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


public record MediaRef(String id, boolean video, int size, int durMs) {
	public static final String PREFIX = "\u2063\u2063FMEDIA1|";
	private static final Pattern FORMAT = Pattern.compile("^\u2063\u2063FMEDIA1\\|([a-f0-9]{24})\\|(photo|video)\\|(\\d{1,9})\\|(\\d{1,6})$");

	public static boolean isMedia(String text) {
		return text != null && text.startsWith(PREFIX);
	}


	public static MediaRef parse(String text) {
		if (!isMedia(text)) {
			return null;
		}
		Matcher m = FORMAT.matcher(text);
		if (!m.matches()) {
			return null;
		}
		return new MediaRef(m.group(1), m.group(2).equals("video"), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)));
	}

	public String toMessage() {
		return PREFIX + id + "|" + (video ? "video" : "photo") + "|" + size + "|" + durMs;
	}

	public String label() {
		if (!video) {
			return "Photo";
		}
		int s = Math.max(1, Math.round(durMs / 1000.0F));
		return "Video 0:" + (s < 10 ? "0" : "") + s;
	}
}
