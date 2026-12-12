package com.fireclient.mod.client.features;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.Set;


public final class ChatFilter {

	private static final String[] SUBSTR = collapseAll(new String[] {"neekeri","faggot","fuck","bitch","asshole","retard","kusipaa","perkele","saatana","vittu","vitun","huora","mulkku","runkkari","kyrpa","lutka","paskaa","bullshit"});

	private static final String[] PREFIX = collapseAll(new String[] {"tyhm","typer","idiot","aalio","hintti","huor","paska","mamu","ryss","whor","slut","bastard","cunt","narttu","neeker"});

	private static final Set<String> WORDS = new HashSet<>(java.util.Arrays.asList(collapseAll(new String[] {"nigger","niggers","niggas","nigas","nigers","dick","dicks","fag","fags","hintti","homo","homot","kys","negru","niga","niger","perse","pillu","shit","shits","shitty"})));

	private ChatFilter() {
	}


	public static String blockedWord(String text) {
		if (text == null || text.isEmpty()) {
			return null;
		}
		String norm = normalize(text);
		StringBuilder squashed = new StringBuilder();
		for (String token : norm.split("[^a-z]+")) {
			if (token.isEmpty()) {
				continue;
			}
			squashed.append(token);
			String c = collapse(token);
			if (WORDS.contains(c)) {
				return token;
			}
			for (String p : PREFIX) {
				if (c.startsWith(p)) {
					return token;
				}
			}
			for (String s : SUBSTR) {
				if (c.contains(s)) {
					return token;
				}
			}
		}

		String all = collapse(squashed.toString());
		for (String s : SUBSTR) {
			if (s.length() >= 6 && all.contains(s)) {
				return s;
			}
		}
		return null;
	}

	public static boolean isBlocked(String text) {
		return blockedWord(text) != null;
	}

	private static String normalize(String s) {
		String n = Normalizer.normalize(s.toLowerCase(java.util.Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
		StringBuilder out = new StringBuilder(n.length());
		for (int i = 0; i < n.length(); i++) {
			char ch = n.charAt(i);
			out.append(switch (ch) {
				case '0' -> 'o';
				case '1', '!', '|' -> 'i';
				case '3' -> 'e';
				case '4', '@' -> 'a';
				case '5', '$' -> 's';
				case '7', '+' -> 't';
				default -> ch;
			});
		}
		return out.toString();
	}


	private static String collapse(String s) {
		StringBuilder out = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			if (i == 0 || s.charAt(i) != s.charAt(i - 1)) {
				out.append(s.charAt(i));
			}
		}
		return out.toString();
	}

	private static String[] collapseAll(String[] in) {
		String[] out = new String[in.length];
		for (int i = 0; i < in.length; i++) {
			out[i] = collapse(normalize(in[i]));
		}
		return out;
	}
}
