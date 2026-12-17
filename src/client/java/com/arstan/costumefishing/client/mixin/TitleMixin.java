package com.arstan.costumefishing.client.mixin;

import com.arstan.costumefishing.client.CostumeFishingAutoClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TAIL: hanya berjalan di thread utama client.
@Mixin(ClientPacketListener.class)
public class TitleMixin {
	@Inject(method = "setTitleText", at = @At("TAIL"))
	private void costumefishing$title(ClientboundSetTitleTextPacket packet, CallbackInfo info) {
		CostumeFishingAutoClient.controller().onText("title", packet.text());
	}

	@Inject(method = "setSubtitleText", at = @At("TAIL"))
	private void costumefishing$subtitle(ClientboundSetSubtitleTextPacket packet, CallbackInfo info) {
		CostumeFishingAutoClient.controller().onText("subtitle", packet.text());
	}

	@Inject(method = "setActionBarText", at = @At("TAIL"))
	private void costumefishing$actionBar(ClientboundSetActionBarTextPacket packet, CallbackInfo info) {
		CostumeFishingAutoClient.controller().onText("actionbar", packet.text());
	}
}
