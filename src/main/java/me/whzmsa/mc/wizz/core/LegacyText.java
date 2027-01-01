package me.whzmsa.mc.wizz.core;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Small helper that turns config-friendly strings into chat components.
 *
 * <p>Supported syntax: legacy colour codes ({@code &0}-{@code &f}, {@code &k}-{@code &o},
 * {@code &r}), hex colours ({@code &#RRGGBB}), a literal ampersand via {@code &&},
 * and the same codes with {@code §} instead of {@code &}.
 */
public final class LegacyText {
	private static final int[] LEGACY_COLORS = {
		0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
		0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private LegacyText() {
	}

	public static MutableComponent parse(String input) {
		MutableComponent result = Component.empty();
		Style style = Style.EMPTY;
		StringBuilder buffer = new StringBuilder();
		int length = input.length();
		int i = 0;

		while (i < length) {
			char c = input.charAt(i);
			boolean hasCode = (c == '&' || c == '§') && i + 1 < length;

			if (!hasCode) {
				buffer.append(c);
				i++;
				continue;
			}

			char next = input.charAt(i + 1);

			// "&&" is a literal ampersand
			if (c == '&' && next == '&') {
				buffer.append('&');
				i += 2;
				continue;
			}

			// "&#RRGGBB" is a hex colour
			if (next == '#' && i + 8 <= length) {
				Integer rgb = parseHex(input, i + 2, i + 8);
				if (rgb != null) {
					flush(result, buffer, style);
					style = Style.EMPTY.withColor(TextColor.fromRgb(rgb));
					i += 8;
					continue;
				}
			}

			int digit = Character.digit(next, 16);
			if (digit >= 0 && Character.isLetterOrDigit(next)) {
				flush(result, buffer, style);
				style = Style.EMPTY.withColor(TextColor.fromRgb(LEGACY_COLORS[digit]));
				i += 2;
				continue;
			}

			switch (Character.toLowerCase(next)) {
				case 'k' -> {
					flush(result, buffer, style);
					style = style.withObfuscated(true);
				}
				case 'l' -> {
					flush(result, buffer, style);
					style = style.withBold(true);
				}
				case 'm' -> {
					flush(result, buffer, style);
					style = style.withStrikethrough(true);
				}
				case 'n' -> {
					flush(result, buffer, style);
					style = style.withUnderlined(true);
				}
				case 'o' -> {
					flush(result, buffer, style);
					style = style.withItalic(true);
				}
				case 'r' -> {
					flush(result, buffer, style);
					style = Style.EMPTY;
				}
				default -> {
					// Not a real code, keep the character as-is
					buffer.append(c);
					i++;
					continue;
				}
			}

			i += 2;
		}

		flush(result, buffer, style);
		return result;
	}

	/** Builds a left-to-right gradient by giving every character its own colour. */
	public static MutableComponent gradient(String text, int fromRgb, int toRgb) {
		MutableComponent result = Component.empty();
		int length = text.length();

		for (int i = 0; i < length; i++) {
			float progress = length == 1 ? 0.0F : (float) i / (length - 1);
			result.append(Component.literal(String.valueOf(text.charAt(i))).withColor(lerpColor(fromRgb, toRgb, progress)));
		}

		return result;
	}

	public static int parseColor(String value, int fallback) {
		if (value == null) {
			return fallback;
		}

		String hex = value.trim();

		if (hex.startsWith("#")) {
			hex = hex.substring(1);
		}

		Integer rgb = parseHex(hex);
		return rgb != null ? rgb : fallback;
	}

	private static void flush(MutableComponent result, StringBuilder buffer, Style style) {
		if (buffer.length() == 0) {
			return;
		}

		result.append(Component.literal(buffer.toString()).withStyle(style));
		buffer.setLength(0);
	}

	private static Integer parseHex(String hex) {
		return parseHex(hex, 0, hex.length());
	}

	private static Integer parseHex(String hex, int begin, int end) {
		try {
			return Integer.parseInt(hex, begin, end, 16);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static int lerpColor(int from, int to, float progress) {
		int red = lerpChannel(from, to, progress, 16);
		int green = lerpChannel(from, to, progress, 8);
		int blue = lerpChannel(from, to, progress, 0);
		return (red << 16) | (green << 8) | blue;
	}

	private static int lerpChannel(int from, int to, float progress, int shift) {
		int start = (from >> shift) & 0xFF;
		int end = (to >> shift) & 0xFF;
		return Math.round(start + (end - start) * progress);
	}
}
