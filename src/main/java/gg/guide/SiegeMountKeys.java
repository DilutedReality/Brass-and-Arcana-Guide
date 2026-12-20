package gg.guide;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Medieval Siege Machines uses F (use) and I (inventory) while you ride a machine. Those keys also belong to
 * vanilla "Swap Item With Offhand" and Tinkers' "Leggings Interaction", which do not check for a machine, so firing
 * or opening a machine also swapped your hands or used your leggings. While riding a siege machine those two other
 * actions are skipped; on foot everything works as before. The siege keys keep their own defaults, so the machine
 * tooltips ("press F ...") stay right.
 */
@EventBusSubscriber(modid = "gg_guide", value = Dist.CLIENT)
public final class SiegeMountKeys {
  private static Class<?> machineClass;
  private static boolean looked;
  private static KeyMapping leggings;
  private static boolean leggingsLooked;

  private SiegeMountKeys() {}

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Pre event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.options == null) return;
    Entity vehicle = mc.player.getVehicle();
    if (vehicle == null || !isSiegeMachine(vehicle)) return;
    // vanilla reads these clicks later in the same tick (Minecraft.handleKeybinds); drop them first
    while (mc.options.keySwapOffhand.consumeClick()) { }
    KeyMapping legs = leggings(mc);
    if (legs != null && legs.isDown()) legs.setDown(false);
  }

  private static boolean isSiegeMachine(Entity e) {
    if (!looked) {
      looked = true;
      try { machineClass = Class.forName("ru.magistu.siegemachines.entity.machine.Machine"); } catch (Throwable ignored) { }
    }
    return machineClass != null && machineClass.isInstance(e);
  }

  private static KeyMapping leggings(Minecraft mc) {
    if (!leggingsLooked) {
      leggingsLooked = true;
      for (KeyMapping km : mc.options.keyMappings) if ("key.tconstruct.leggings_interact".equals(km.getName())) leggings = km;
    }
    return leggings;
  }
}
