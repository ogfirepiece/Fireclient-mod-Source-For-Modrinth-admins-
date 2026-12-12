package com.fireclient.mod.client.spotify;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Lyrics {
	public static final Lyrics EMPTY = new Lyrics(List.of(), false, "");

	public record Word(String text, long start, long end) {
		public float fill(long pos) {
			if (pos <= start) {
				return 0F;
			}
			if (pos >= end || end <= start) {
				return 1F;
			}
			return (pos - start) / (float) (end - start);
		}
	}

	public record Line(int index, String text, long start, long end, List<Word> words, boolean exact) {
		public boolean blank() {
			return text.isBlank();
		}

		public float wordsSung(long pos) {
			float n = 0F;
			for (Word w : words) {
				float f = w.fill(pos);
				n += f;
				if (f < 1F) {
					break;
				}
			}
			return n;
		}
	}

	public final List<Line> lines;

	public final boolean wordSynced;
	public final String source;

	public Lyrics(List<Line> lines, boolean wordSynced, String source) {
		this.lines = Collections.unmodifiableList(lines);
		this.wordSynced = wordSynced;
		this.source = source == null ? "" : source;
	}

	public boolean isEmpty() {
		for (Line l : lines) {
			if (!l.blank()) {
				return false;
			}
		}
		return true;
	}

	public int size() {
		int n = 0;
		for (Line l : lines) {
			if (!l.blank()) {
				n++;
			}
		}
		return n;
	}

	public int indexAt(long pos) {
		int lo = 0;
		int hi = lines.size() - 1;
		int best = -1;
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			if (lines.get(mid).start() <= pos) {
				best = mid;
				lo = mid + 1;
			} else {
				hi = mid - 1;
			}
		}
		return best;
	}

	public Line nextText(int index) {
		for (int i = index + 1; i < lines.size(); i++) {
			if (!lines.get(i).blank()) {
				return lines.get(i);
			}
		}
		return null;
	}

	public Lyrics scaled(double factor) {
		List<Line> out = new ArrayList<>(lines.size());
		for (Line l : lines) {
			List<Word> ws = new ArrayList<>(l.words().size());
			for (Word w : l.words()) {
				ws.add(new Word(w.text(), Math.round(w.start() * factor), Math.round(w.end() * factor)));
			}
			out.add(new Line(l.index(), l.text(), Math.round(l.start() * factor), Math.round(l.end() * factor), ws, l.exact()));
		}
		return new Lyrics(out, wordSynced, source);
	}

	private static final Pattern LINE = Pattern.compile("^\\s*((?:\\[\\d+:\\d+(?:[.:]\\d+)?\\]\\s*)+)(.*)$");
	private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?\\]");
	private static final Pattern WORD_TAG = Pattern.compile("<(\\d+):(\\d+)(?:[.:](\\d+))?>");

	private record Raw(long start, String text, List<long[]> tags, List<String> pieces) {
	}

	private static long ms(String min, String sec, String frac) {
		long ms = 0;
		if (frac != null) {
			ms = frac.length() == 1 ? Long.parseLong(frac) * 100 : frac.length() == 2 ? Long.parseLong(frac) * 10 : Long.parseLong(frac.substring(0, 3));
		}
		return Long.parseLong(min) * 60_000L + Long.parseLong(sec) * 1000L + ms;
	}

	public static Lyrics parse(String lrc, long durationMs, String source) {
		if (lrc == null || lrc.isBlank()) {
			return EMPTY;
		}
		List<Raw> raws = new ArrayList<>();
		for (String row : lrc.split("\\r?\\n")) {
			Matcher m = LINE.matcher(row);
			if (!m.matches()) {
				continue;
			}
			String body = m.group(2);

			List<long[]> tags = new ArrayList<>();
			List<String> pieces = new ArrayList<>();
			Matcher t = WORD_TAG.matcher(body);
			int last = 0;
			long pendingTime = -1;
			boolean any = false;
			while (t.find()) {
				any = true;
				String before = body.substring(last, t.start());
				if (pendingTime >= 0 && !before.isEmpty()) {
					tags.add(new long[] {pendingTime});
					pieces.add(before);
				}
				pendingTime = ms(t.group(1), t.group(2), t.group(3));
				last = t.end();
			}
			if (any && pendingTime >= 0 && last < body.length()) {
				tags.add(new long[] {pendingTime});
				pieces.add(body.substring(last));
			}
			String text = body.replaceAll(WORD_TAG.pattern(), "").replaceAll("\\s+", " ").trim();
			Matcher s = STAMP.matcher(m.group(1));
			while (s.find()) {
				raws.add(new Raw(ms(s.group(1), s.group(2), s.group(3)), text, any ? tags : List.of(), any ? pieces : List.of()));
			}
		}
		if (raws.isEmpty()) {
			return EMPTY;
		}
		raws.sort(Comparator.comparingLong(Raw::start));
		return build(raws, durationMs, source);
	}

	private static Lyrics build(List<Raw> raws, long durationMs, String source) {
		List<Double> perSyl = new ArrayList<>();
		for (int i = 0; i + 1 < raws.size(); i++) {
			Raw r = raws.get(i);
			long gap = raws.get(i + 1).start() - r.start();
			int syl = syllables(r.text());
			if (syl >= 3 && gap > 0 && gap <= 6500 && !raws.get(i + 1).text().isBlank()) {
				perSyl.add(gap / (double) syl);
			}
		}
		double msPerSyl = 230.0;
		if (!perSyl.isEmpty()) {
			Collections.sort(perSyl);
			msPerSyl = Math.max(120.0, Math.min(380.0, perSyl.get(perSyl.size() / 2)));
		}

		List<Line> lines = new ArrayList<>(raws.size());
		boolean anyExact = false;
		for (int i = 0; i < raws.size(); i++) {
			Raw r = raws.get(i);
			long nextStart = i + 1 < raws.size() ? raws.get(i + 1).start()
					: (durationMs > r.start() ? durationMs : r.start() + 5000L);
			long gap = Math.max(1L, nextStart - r.start());
			if (r.text().isBlank()) {
				lines.add(new Line(i, "", r.start(), nextStart, List.of(), false));
				continue;
			}
			long span;
			if (gap <= 6500L) {
				span = gap - Math.min(150L, gap / 20L);
			} else {
				span = Math.min(gap, Math.max(1200L, Math.round(syllables(r.text()) * msPerSyl)));
			}
			List<Word> words;
			boolean exact = false;
			if (!r.tags().isEmpty()) {
				words = exactWords(r, r.start() + span);
				exact = words != null;
				if (!exact) {
					words = estimate(r.text(), r.start(), span);
				}
			} else {
				words = estimate(r.text(), r.start(), span);
			}
			anyExact |= exact;
			long end = words.isEmpty() ? r.start() + span : Math.max(words.get(words.size() - 1).end(), r.start() + 1);
			lines.add(new Line(i, r.text(), r.start(), Math.min(end, nextStart), words, exact));
		}
		return new Lyrics(lines, anyExact, source);
	}

	private static List<Word> exactWords(Raw r, long lineEnd) {
		List<Word> out = new ArrayList<>();
		for (int i = 0; i < r.pieces().size(); i++) {
			long start = r.tags().get(i)[0];
			long end = i + 1 < r.pieces().size() ? r.tags().get(i + 1)[0] : Math.min(lineEnd, start + 1800L);
			if (end <= start) {
				end = start + 200L;
			}
			String[] parts = r.pieces().get(i).trim().split("\\s+");
			int n = 0;
			for (String p : parts) {
				if (!p.isEmpty()) {
					n++;
				}
			}
			int k = 0;
			for (String p : parts) {
				if (p.isEmpty()) {
					continue;
				}
				out.add(new Word(p, start + (end - start) * k / n, start + (end - start) * (k + 1) / n));
				k++;
			}
		}
		return out.isEmpty() ? null : out;
	}

	static List<Word> estimate(String text, long start, long span) {
		String[] parts = text.trim().split("\\s+");
		List<String> toks = new ArrayList<>();
		for (String p : parts) {
			if (!p.isEmpty()) {
				toks.add(p);
			}
		}
		List<Word> out = new ArrayList<>(toks.size());
		if (toks.isEmpty()) {
			return out;
		}
		double[] weight = new double[toks.size()];
		double total = 0;
		for (int i = 0; i < weight.length; i++) {
			String w = toks.get(i);
			weight[i] = Math.max(1, syllables(w));
			if (w.endsWith(",") || w.endsWith(";") || w.endsWith(".") || w.endsWith("!") || w.endsWith("?") || w.endsWith("…")) {
				weight[i] += 0.4;
			}
			total += weight[i];
		}
		double at = start;
		for (int i = 0; i < weight.length; i++) {
			double len = span * weight[i] / total;
			out.add(new Word(toks.get(i), Math.round(at), Math.round(at + len)));
			at += len;
		}
		return out;
	}

	private static final String VOWELS = "aeiouyáàâäãåæéèêëíìîïóòôöõøœúùûüıāēīōū";

	static int syllables(String text) {
		int total = 0;
		for (String w : text.trim().split("\\s+")) {
			if (w.isEmpty()) {
				continue;
			}
			int cjk = 0;
			int groups = 0;
			boolean in = false;
			String low = w.toLowerCase(Locale.ROOT);
			for (int i = 0; i < low.length(); i++) {
				char c = low.charAt(i);
				if (c >= 0x3040 && c <= 0x9FFF || c >= 0xAC00 && c <= 0xD7AF) {
					cjk++;
					in = false;
					continue;
				}
				boolean v = VOWELS.indexOf(c) >= 0;
				if (v && !in) {
					groups++;
				}
				in = v;
			}
			if (cjk > 0) {
				total += cjk + groups;
				continue;
			}
			String letters = low.replaceAll("[^\\p{L}]", "");
			if (letters.length() > 2 && groups > 1 && letters.endsWith("e") && !letters.endsWith("le")) {
				groups--;
			}
			if (groups == 0 && !letters.isEmpty()) {
				groups = 1;
			}
			total += groups;
		}
		return total;
	}
}
