package gg.guide;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Client-only wiring for the guide: an "Open Guide" key (default ' apostrophe) and a "Guide" button in the pause menu. */
public final class GuideClient {
  public static final KeyMapping OPEN_GUIDE = new KeyMapping(
      "key.gg_compat_fixes.open_guide", InputConstants.Type.KEYSYM, InputConstants.KEY_APOSTROPHE, "key.categories.gg_compat_fixes");

  public static void open(Screen parent) {
    Minecraft.getInstance().setScreen(new GuideScreen(parent));
  }

  @EventBusSubscriber(modid = "gg_guide", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
  public static final class ModEvents {
    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
      event.register(OPEN_GUIDE);
    }
  }

  @EventBusSubscriber(modid = "gg_guide", value = Dist.CLIENT)
  public static final class GameEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
      Minecraft mc = Minecraft.getInstance();
      while (OPEN_GUIDE.consumeClick()) {
        if (mc.screen == null) open(null);
      }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
      if (event.getScreen() instanceof PauseScreen pause && pause.showsPauseMenu()) {
        event.addListener(Button.builder(Component.literal("✦ Guide"), b -> open(pause))
            .bounds(6, 6, 64, 20)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Gears & Grimoires Guide (default key: ')")))
            .build());
      }
    }
  }
}
