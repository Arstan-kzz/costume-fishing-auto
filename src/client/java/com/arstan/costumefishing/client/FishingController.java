package com.arstan.costumefishing.client;

import com.arstan.costumefishing.client.mixin.BossHealthOverlayAccessor;
import com.arstan.costumefishing.client.mixin.MinecraftInvoker;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

public class FishingController {
	private static final Logger LOGGER = LoggerFactory.getLogger("costume-fishing-auto");
	/** Lama Shift ditahan untuk satu kali tekan. */
	private static final int HOLD_TICKS = 4;
	/** Tali pancing harus hilang selama ini (tick) sebelum dianggap selesai. */
	private static final int GONE_TICKS = 6;
	/** Kalau setelah lempar otomatis tali belum muncul, klik lagi tiap ini (tick), maksimal MAX_CAST_RETRIES kali. */
	private static final int CAST_RETRY_TICKS = 30;
	private static final int MAX_CAST_RETRIES = 8;

	private static final String CONFIG_VERSION = "6";
	/** Subtitle hasil tangkapan, mis. "9324.5cm | COMMON" (sudah dinormalisasi). */
	private static final Pattern CATCH_SIZE = Pattern.compile("\\dCM\\b");

	private enum State { WAIT_PROMPT, AFTER_HOOK, SPAM, PULL, RECAST }

	private boolean enabled;
	private boolean debug;
	private State state = State.WAIT_PROMPT;
	private int stateTicks;
	private int spamTimer;
	private int holdTicks;
	private Boolean savedToggleCrouch;
	private final Map<String, String> lastLogged = new HashMap<>();

	private String waitPrompt = "DON'T REEL IN";
	private List<String> pullKeywords = new ArrayList<>();
	private List<String> catchKeywords = new ArrayList<>();
	private List<String> failKeywords = new ArrayList<>();
	private int spamInterval = 40;
	private int recastDelay = 10;
	private int resultTimeout = 400;
	private int pullHold = 2;
	private int pullGap = 1;
	private int pressCount;
	private int debugSneakLogs;
	private List<String> hookKeywords = new ArrayList<>();
	private int countdownTicks = 0;
	private int hookCooldown;
	private boolean hookRequested;
	private boolean bobberSeen;
	private boolean lastBobber;
	private int goneTicks;
	private boolean autoCast;
	private int castRetries;

	public void loadConfig() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("costume-fishing-auto.properties");
		Properties p = new Properties();
		p.setProperty("versi_config", CONFIG_VERSION);
		p.setProperty("prompt_tunggu", "DON'T REEL IN");
		p.setProperty("prompt_tarik", "REEL IT IN|REPEATEDLY SNEAK|SNEAK NOW");
		p.setProperty("prompt_hook", "RIGHT CLICK NOW");
		p.setProperty("kata_hasil_tangkapan", "just another catch|not too bad|you caught|you have caught");
		p.setProperty("kata_ikan_lepas", "it got away|line snapped");
		p.setProperty("tunda_shift_tick", "0");
		p.setProperty("tahan_shift_tick", "2");
		p.setProperty("jeda_shift_tick", "1");
		p.setProperty("jeda_lempar_ulang_tick", "10");
		p.setProperty("batas_tunggu_hasil_tick", "400");
		p.setProperty("interval_shift_tick", "40");
		try {
			boolean write = true;
			if (Files.exists(file)) {
				Properties saved = new Properties();
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					saved.load(reader);
				}
				// Config dari versi mod lama ditimpa dengan nilai bawaan yang baru.
				if (CONFIG_VERSION.equals(saved.getProperty("versi_config"))) {
					p.putAll(saved);
					write = false;
				}
			}
			if (write) {
				try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
					p.store(writer, "Costume Fishing Auto (20 tick = 1 detik)");
				}
			}
		} catch (IOException e) {
			LOGGER.warn("Gagal membaca/menulis config", e);
		}
		waitPrompt = TextNormalizer.normalize(p.getProperty("prompt_tunggu"));
		pullKeywords = new ArrayList<>();
		for (String keyword : p.getProperty("prompt_tarik").split("\\|")) {
			String normalized = TextNormalizer.normalize(keyword);
			if (!normalized.isEmpty()) pullKeywords.add(normalized);
		}
		catchKeywords = new ArrayList<>();
		for (String keyword : p.getProperty("kata_hasil_tangkapan").split("\\|")) {
			String normalized = TextNormalizer.normalize(keyword);
			if (!normalized.isEmpty()) catchKeywords.add(normalized);
		}
		failKeywords = new ArrayList<>();
		for (String keyword : p.getProperty("kata_ikan_lepas").split("\\|")) {
			String normalized = TextNormalizer.normalize(keyword);
			if (!normalized.isEmpty()) failKeywords.add(normalized);
		}
		hookKeywords = new ArrayList<>();
		for (String keyword : p.getProperty("prompt_hook").split("\\|")) {
			String normalized = TextNormalizer.normalize(keyword);
			if (!normalized.isEmpty()) hookKeywords.add(normalized);
		}
		countdownTicks = Math.max(0, number(p, "tunda_shift_tick", 0));
		spamInterval = Math.max(HOLD_TICKS + 1, number(p, "interval_shift_tick", 40));
		pullHold = Math.max(1, number(p, "tahan_shift_tick", 2));
		pullGap = Math.max(1, number(p, "jeda_shift_tick", 1));
		recastDelay = Math.max(1, number(p, "jeda_lempar_ulang_tick", 10));
		resultTimeout = Math.max(20, number(p, "batas_tunggu_hasil_tick", 400));
	}

	private static int number(Properties p, String key, int fallback) {
		try {
			return Integer.parseInt(p.getProperty(key).trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public void toggle(Minecraft client) {
		if (enabled) {
			stop(client);
			say(client, "Auto Fishing: OFF");
			return;
		}
		loadConfig();
		enabled = true;
		setState(State.WAIT_PROMPT);
		hookCooldown = 0;
		hookRequested = false;
		bobberSeen = false;
		goneTicks = 0;
		autoCast = false;
		// Mode "Sneak: Toggle" membuat tekan/lepas tidak bekerja, jadi dipaksa Hold selama mod aktif.
		savedToggleCrouch = client.options.toggleCrouch().get();
		client.options.toggleCrouch().set(false);
		say(client, "Auto Fishing: ON - klik kanan sekali untuk mulai");
	}

	public void stop(Minecraft client) {
		if (!enabled) return;
		enabled = false;
		release(client);
		if (savedToggleCrouch != null) client.options.toggleCrouch().set(savedToggleCrouch);
		savedToggleCrouch = null;
	}

	public void toggleDebug(Minecraft client) {
		debug = !debug;
		lastLogged.clear();
		say(client, "Debug teks server: " + (debug ? "ON (lihat logs/latest.log)" : "OFF"));
	}

	/** Dipanggil untuk semua teks dari server (chat, actionbar, title, subtitle, bossbar). */
	public void onText(String source, Component message) {
		String text = TextNormalizer.normalize(message.getString());
		if (text.isEmpty()) return;

		if (debug) {
			// Chat sudah tercatat oleh Minecraft sendiri; status bar (SF:) hanya noise.
			if (!source.equals("chat") && !text.contains("SF ")) {
				String line = message.getString();
				if (!line.equals(lastLogged.put(source, line))) {
					LOGGER.info("DEBUG [{}] {}", source, line);
				}
			}
		}
		if (!enabled || state == State.RECAST) return;
		// Chat pemain lain (berformat "Nama » pesan") diabaikan.
		if (source.equals("chat") && message.getString().contains("»")) return;

		// "IT GOT AWAY!" -> langsung lempar ulang, tidak perlu menunggu timeout.
		boolean banner = !source.equals("chat") && !source.equals("bossbar");
		// Subtitle hasil tangkapan ("9324.5cm | COMMON") = ikan selesai, apa pun nama/rarity-nya.
		if (banner && (failKeywords.stream().anyMatch(text::contains) || CATCH_SIZE.matcher(text).find())) {
			release(Minecraft.getInstance());
			setState(State.RECAST);
			return;
		}

		if (pullKeywords.stream().anyMatch(text::contains)) {
			if (state != State.PULL) {
				setState(State.PULL);
				// Lepas dulu kalau Shift sedang ditahan, lalu tekan lagi di tick berikutnya.
				spamTimer = holdTicks > 0 ? 2 : 0;
				release(Minecraft.getInstance());
			}
		} else if (text.contains(waitPrompt) && state != State.AFTER_HOOK) {
			if (state != State.SPAM) {
				setState(State.SPAM);
				spamTimer = 0;
			}
		} else if (state == State.WAIT_PROMPT && hookCooldown <= 0 && !source.equals("chat")
				&& hookKeywords.stream().anyMatch(text::contains)) {
			// "STRIKE! Press RIGHT-CLICK to Hook!" -> klik kanan dilakukan di tick berikutnya.
			hookRequested = true;
		} else if (state != State.WAIT_PROMPT && !source.equals("bossbar")
				&& catchKeywords.stream().anyMatch(text::contains)) {
			release(Minecraft.getInstance());
			setState(State.RECAST);
		}
	}

	public void tick(Minecraft client) {
		if (client.player == null || client.level == null) return;

		if (enabled || debug) {
			for (BossEvent boss : ((BossHealthOverlayAccessor) client.gui.getBossOverlay()).costumefishing$getEvents().values()) {
				onText("bossbar", boss.getName());
			}
		}
		if (!enabled) return;

		stateTicks++;
		if (hookCooldown > 0) hookCooldown--;
		if (hookRequested) {
			hookRequested = false;
			if (state == State.WAIT_PROMPT && client.screen == null) {
				((MinecraftInvoker) client).costumefishing$startUseItem();
				hookCooldown = 40;
				bobberSeen = false;
				goneTicks = 0;
				setState(State.AFTER_HOOK);
			}
		}
		if (debug && debugSneakLogs > 0 && client.options.keyShift.isDown()) {
			debugSneakLogs--;
			LOGGER.info("DEBUG [mod] shift: tombol={} pemain-jongkok={}", client.options.keyShift.isDown(), client.player.isShiftKeyDown());
		}
		if (holdTicks > 0 && --holdTicks == 0) client.options.keyShift.setDown(false);

		// Sinyal utama "selesai": tali pancing hilang (ikan tertangkap atau lepas), apa pun rarity/costume-nya.
		if (state != State.RECAST) {
			boolean hasBobber = client.player.fishing != null;
			if (debug && hasBobber != lastBobber) {
				LOGGER.info("DEBUG [mod] tali pancing {} (state={})", hasBobber ? "ADA" : "HILANG", state);
			}
			lastBobber = hasBobber;
			if (hasBobber) {
				bobberSeen = true;
				goneTicks = 0;
			} else if (bobberSeen && ++goneTicks >= GONE_TICKS) {
				release(client);
				setState(State.RECAST);
				return;
			}
		}

		switch (state) {
			case SPAM -> {
				if (spamTimer-- <= 0) {
					press(client, HOLD_TICKS);
					spamTimer = spamInterval - 1;
				}
				// Pengaman: prompt berikutnya tidak pernah datang (ikan lepas).
				if (stateTicks > 20 * 120) setState(State.WAIT_PROMPT);
			}
			case PULL -> {
				if (spamTimer-- <= 0) {
					press(client, pullHold);
					spamTimer = pullHold + pullGap - 1;
				}
				if (stateTicks > resultTimeout) {
					release(client);
					setState(State.RECAST);
				}
			}
			case RECAST -> {
				// Tunggu kalau ada menu/chat yang terbuka.
				if (stateTicks >= recastDelay && client.screen == null) {
					((MinecraftInvoker) client).costumefishing$startUseItem();
					hookCooldown = 40;
					bobberSeen = false;
					goneTicks = 0;
					autoCast = true;
					castRetries = 0;
					setState(State.WAIT_PROMPT);
				}
			}
			case AFTER_HOOK -> {
				// Setelah klik kanan langsung spam Shift (jeda bisa diatur lewat tunda_shift_tick).
				if (stateTicks >= countdownTicks) {
					setState(State.PULL);
					spamTimer = 0;
				}
			}
			case WAIT_PROMPT -> {
				// Lempar otomatis tapi tali tidak muncul (klik diabaikan server) -> coba lagi.
				if (autoCast) {
					if (bobberSeen) {
						autoCast = false;
					} else if (stateTicks >= CAST_RETRY_TICKS && client.screen == null) {
						if (++castRetries > MAX_CAST_RETRIES) {
							stop(client);
							say(client, "Auto Fishing: OFF - kail gagal dilempar");
							return;
						}
						if (debug) LOGGER.info("DEBUG [mod] tali belum muncul, lempar ulang (percobaan {})", castRetries);
						((MinecraftInvoker) client).costumefishing$startUseItem();
						stateTicks = 0;
					}
				}
			}
		}
	}

	private void press(Minecraft client, int ticks) {
		client.options.keyShift.setDown(true);
		holdTicks = ticks;
		pressCount++;
	}

	private void release(Minecraft client) {
		client.options.keyShift.setDown(false);
		holdTicks = 0;
	}

	private void setState(State next) {
		if (debug) LOGGER.info("DEBUG [mod] {} -> {} (shift ditekan {}x)", state, next, pressCount);
		if (next == State.PULL) {
			pressCount = 0;
			debugSneakLogs = 6;
		}
		state = next;
		stateTicks = 0;
	}

	private static void say(Minecraft client, String message) {
		if (client.player != null) client.player.displayClientMessage(Component.literal(message), true);
	}
}
