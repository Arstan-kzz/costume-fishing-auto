package com.arstan.costumefishing.client;

import java.text.Normalizer;
import java.util.Locale;

/** Menyamakan teks server: tanpa kode warna, font small-caps, dan variasi tanda petik. */
public final class TextNormalizer {
	private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘꞯʀꜱᴛᴜᴠᴡʏᴢ";
	private static final String PLAIN = "ABCDEFGHIJKLMNOPQRSTUVWYZ";

	private TextNormalizer() {
	}

	public static String normalize(String input) {
		if (input == null) return "";
		String s = Normalizer.normalize(input.replaceAll("§.", ""), Normalizer.Form.NFKC);
		StringBuilder out = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			int index = SMALL_CAPS.indexOf(c);
			if (index >= 0) out.append(PLAIN.charAt(index));
			else if (Character.isLetterOrDigit(c)) out.append(c);
			else if (Character.isWhitespace(c)) out.append(' ');
			// tanda baca (termasuk ' dan ’) dibuang
		}
		return out.toString().toUpperCase(Locale.ROOT).replaceAll(" +", " ").trim();
	}
}
