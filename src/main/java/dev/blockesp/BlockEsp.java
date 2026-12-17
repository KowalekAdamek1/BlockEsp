package dev.blockesp;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class BlockEsp implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("blockesp", "main"));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.blockesp.toggle", InputConstants.KEY_B, category));
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.blockesp.menu", InputConstants.KEY_RSHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                Config c = Config.get();
                c.enabled = !c.enabled;
                Config.save();
                if (client.player != null) {
                    client.player.sendOverlayMessage(Component.literal("Block ESP: " + (c.enabled ? "WŁ." : "WYŁ.")));
                }
            }
            while (menu.consumeClick()) {
                client.gui.setScreen(new EspScreen());
            }
            Scanner.tick(client);
        });

        LevelRenderEvents.BEFORE_GIZMOS.register(context -> EspRenderer.draw());
    }
}
