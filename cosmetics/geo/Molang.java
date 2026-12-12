package com.fireclient.mod.client.cosmetics.geo;

import java.util.ArrayList;
import java.util.List;

public final class Molang {
	public static final class Ctx {
		public double animTime;
		public double lifeTime;
	}

	public interface Expr {
		double eval(Ctx c);
	}

	private static final Expr ZERO = c -> 0.0;

	private final String s;
	private int pos;

	private Molang(String s) {
		this.s = s;
	}

	public static Expr compile(String source) {
		if (source == null) {
			return ZERO;
		}
		String t = source.trim().toLowerCase(java.util.Locale.ROOT).replace(";", "");
		if (t.isEmpty()) {
			return ZERO;
		}
		try {
			double v = Double.parseDouble(t);
			return c -> v;
		} catch (NumberFormatException ignored) {
		}
		try {
			Molang p = new Molang(t);
			Expr e = p.ternary();
			p.ws();
			return p.pos == t.length() ? e : ZERO;
		} catch (RuntimeException e) {
			return ZERO;
		}
	}

	private void ws() {
		while (pos < s.length() && s.charAt(pos) == ' ') {
			pos++;
		}
	}

	private boolean eat(String token) {
		ws();
		if (s.startsWith(token, pos)) {
			pos += token.length();
			return true;
		}
		return false;
	}

	private Expr ternary() {
		Expr cond = compare();
		if (eat("?")) {
			Expr a = ternary();
			if (!eat(":")) {
				throw new IllegalStateException("expected :");
			}
			Expr b = ternary();
			return c -> cond.eval(c) != 0.0 ? a.eval(c) : b.eval(c);
		}
		return cond;
	}

	private Expr compare() {
		Expr left = sum();
		while (true) {
			if (eat("<=")) {
				Expr r = sum();
				Expr l = left;
				left = c -> l.eval(c) <= r.eval(c) ? 1.0 : 0.0;
			} else if (eat(">=")) {
				Expr r = sum();
				Expr l = left;
				left = c -> l.eval(c) >= r.eval(c) ? 1.0 : 0.0;
			} else if (eat("==")) {
				Expr r = sum();
				Expr l = left;
				left = c -> l.eval(c) == r.eval(c) ? 1.0 : 0.0;
			} else if (eat("<")) {
				Expr r = sum();
				Expr l = left;
				left = c -> l.eval(c) < r.eval(c) ? 1.0 : 0.0;
			} else if (eat(">")) {
				Expr r = sum();
				Expr l = left;
				left = c -> l.eval(c) > r.eval(c) ? 1.0 : 0.0;
			} else {
				return left;
			}
		}
	}

	private Expr sum() {
		Expr left = product();
		while (true) {
			Expr l = left;
			if (eat("+")) {
				Expr r = product();
				left = c -> l.eval(c) + r.eval(c);
			} else if (eat("-")) {
				Expr r = product();
				left = c -> l.eval(c) - r.eval(c);
			} else {
				return left;
			}
		}
	}

	private Expr product() {
		Expr left = unary();
		while (true) {
			Expr l = left;
			if (eat("*")) {
				Expr r = unary();
				left = c -> l.eval(c) * r.eval(c);
			} else if (eat("/")) {
				Expr r = unary();
				left = c -> {
					double d = r.eval(c);
					return d == 0.0 ? 0.0 : l.eval(c) / d;
				};
			} else {
				return left;
			}
		}
	}

	private Expr unary() {
		if (eat("-")) {
			Expr e = unary();
			return c -> -e.eval(c);
		}
		if (eat("+")) {
			return unary();
		}
		return primary();
	}

	private Expr primary() {
		ws();
		if (pos >= s.length()) {
			throw new IllegalStateException("end");
		}
		char ch = s.charAt(pos);
		if (ch == '(') {
			pos++;
			Expr e = ternary();
			if (!eat(")")) {
				throw new IllegalStateException("expected )");
			}
			return e;
		}
		if (Character.isDigit(ch) || ch == '.') {
			int start = pos;
			while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
				pos++;
			}
			double v = Double.parseDouble(s.substring(start, pos));
			return c -> v;
		}
		if (Character.isLetter(ch) || ch == '_') {
			int start = pos;
			while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_' || s.charAt(pos) == '.')) {
				pos++;
			}
			String name = s.substring(start, pos);
			ws();
			if (pos < s.length() && s.charAt(pos) == '(') {
				pos++;
				List<Expr> args = new ArrayList<>();
				if (!eat(")")) {
					do {
						args.add(ternary());
					} while (eat(","));
					if (!eat(")")) {
						throw new IllegalStateException("expected )");
					}
				}
				return call(name, args);
			}
			return variable(name);
		}
		throw new IllegalStateException("unexpected " + ch);
	}

	private static Expr variable(String name) {
		return switch (name) {
			case "query.anim_time" -> c -> c.animTime;
			case "query.life_time", "query.time_stamp" -> c -> c.lifeTime;
			case "math.pi" -> c -> Math.PI;
			case "true" -> c -> 1.0;
			default -> ZERO;
		};
	}

	private static Expr call(String name, List<Expr> a) {
		Expr x = a.isEmpty() ? ZERO : a.get(0);
		Expr y = a.size() > 1 ? a.get(1) : ZERO;
		Expr z = a.size() > 2 ? a.get(2) : ZERO;
		return switch (name) {
			case "math.sin" -> c -> Math.sin(Math.toRadians(x.eval(c)));
			case "math.cos" -> c -> Math.cos(Math.toRadians(x.eval(c)));
			case "math.abs" -> c -> Math.abs(x.eval(c));
			case "math.sqrt" -> c -> Math.sqrt(Math.max(0.0, x.eval(c)));
			case "math.floor" -> c -> Math.floor(x.eval(c));
			case "math.ceil" -> c -> Math.ceil(x.eval(c));
			case "math.round" -> c -> (double) Math.round(x.eval(c));
			case "math.min" -> c -> Math.min(x.eval(c), y.eval(c));
			case "math.max" -> c -> Math.max(x.eval(c), y.eval(c));
			case "math.pow" -> c -> Math.pow(x.eval(c), y.eval(c));
			case "math.mod" -> c -> {
				double d = y.eval(c);
				return d == 0.0 ? 0.0 : x.eval(c) % d;
			};
			case "math.clamp" -> c -> Math.max(y.eval(c), Math.min(z.eval(c), x.eval(c)));
			case "math.lerp" -> c -> x.eval(c) + (y.eval(c) - x.eval(c)) * z.eval(c);
			default -> ZERO;
		};
	}
}
