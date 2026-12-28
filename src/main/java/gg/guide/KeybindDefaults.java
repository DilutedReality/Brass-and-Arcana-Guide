package gg.guide;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Pack-wide key layout so mods do not fight over the same keys.
 * - Every launch: changes each listed mod's DEFAULT key, so "Reset" in Controls gives the pack layout.
 * - Once per key, and again when options.txt was reset: if the player never changed that key, moves it to the new default.
 *   Keys the player already customised are left alone. Applied keys are remembered in
 *   config/gg_compat_fixes-keybinds.txt so a later manual change is never overwritten.
 */
@EventBusSubscriber(modid = "gg_guide", value = Dist.CLIENT)
public final class KeybindDefaults {
  private static final Map<String, String> LAYOUT = new LinkedHashMap<>();
  static {
    // movement / camera
    LAYOUT.put("key.parcool.crawl", "key.keyboard.n");
    LAYOUT.put("key.parcool.hide_in_block", "key.keyboard.unknown");
    LAYOUT.put("key.shouldersurfing.free_look", "key.keyboard.right.alt");
    LAYOUT.put("key.shouldersurfing.swap_shoulder", "key.keyboard.home");
    LAYOUT.put("key.ssrcamerafixes.shoulder_cycle", "key.keyboard.f12");
    // combat / abilities
    LAYOUT.put("key.cataclysm.ability", "key.keyboard.period");
    LAYOUT.put("key.cataclysm.helmet_ability", "key.keyboard.f7");
    LAYOUT.put("key.cataclysm.chestplate_ability", "key.keyboard.f8");
    LAYOUT.put("key.cataclysm.boots_ability", "key.keyboard.f9");
    LAYOUT.put("key.special_ability", "key.keyboard.backslash");
    LAYOUT.put("key.tconstruct.helmet_interact", "key.keyboard.minus");
    // magic
    LAYOUT.put("key.trickster.take_hat", "key.keyboard.semicolon");
    LAYOUT.put("key.ars_nouveau.head_curio_hotkey", "key.keyboard.unknown");
    // backpacks: C opens the Ars spell book, so the backpack's "run inventory interaction" key moves off it
    LAYOUT.put("key.sophisticatedbackpacks.inventory_interaction", "key.keyboard.unknown");
    // maps, ships, building
    LAYOUT.put("gui.xaero_enlarge_map", "key.keyboard.equal");
    LAYOUT.put("gui.xaero_new_waypoint", "key.keyboard.grave.accent");
    // Y belongs to Aeronautics x Curios "remote use" (in game); minimap settings move to Insert
    LAYOUT.put("gui.xaero_minimap_settings", "key.keyboard.insert");
    // C opens the Ars Nouveau book; Loconautics casing picker moves to Comma
    LAYOUT.put("key.loconautics.casing_picker", "key.keyboard.comma");
    LAYOUT.put("simulated.keyinfo.rotate_mode", "key.keyboard.delete");
    LAYOUT.put("key.createbigcannons.pitch_mode", "key.keyboard.end");
    // rarely needed screens / creative-only
    LAYOUT.put("key.saveToolbarActivator", "key.keyboard.unknown");
    LAYOUT.put("key.loadToolbarActivator", "key.keyboard.unknown");
    LAYOUT.put("key.ambicore.open_hub", "key.keyboard.f10");
    LAYOUT.put("key.kubejs.kubedex", "key.keyboard.unknown");
    LAYOUT.put("key.dungeonconfig.open", "key.keyboard.unknown");
    LAYOUT.put("iris.keybind.reload", "key.keyboard.unknown");

    // --- Circuits & Sigils (keys of mods that are not installed are simply never met) ---
    // Guns keep their usual keys (R reload, G fire mode, H inspect, V melee/zoom, Z refit, O interact): while a gun is
    // in hand those keys go to the gun only (gg_compat_fixes HeldItemKeys). Everything below is gear that is worn or
    // always on; it moves to Alt + its usual letter so the plain letters keep opening Curios (G), accessories (H),
    // the backpack (B) and the pouch (J).
    LAYOUT.put("key.mekanism.head_mode", "alt+key.keyboard.v");
    LAYOUT.put("key.mekanism.chest_mode", "alt+key.keyboard.g");
    LAYOUT.put("key.mekanism.legs_mode", "alt+key.keyboard.j");
    LAYOUT.put("key.mekanism.feet_mode", "alt+key.keyboard.b");
    LAYOUT.put("key.mekanism.key_hud", "alt+key.keyboard.k");
    LAYOUT.put("key.mekanism.module_tweaker", "alt+key.keyboard.m");   // backslash is the special ability
    LAYOUT.put("key.jetpack.toggle_active.description", "alt+key.keyboard.g");
    LAYOUT.put("key.jetpack.toggle_hover.description", "alt+key.keyboard.h");
    LAYOUT.put("key.oritech.augment_screen", "alt+key.keyboard.o");
    LAYOUT.put("pneumaticcraft.armor.options", "alt+key.keyboard.u");  // U lists the map waypoints
    LAYOUT.put("pneumaticcraft.helmet.hack", "alt+key.keyboard.y");
    LAYOUT.put("key.tacz.crawl.desc", "alt+key.keyboard.c");           // C opens the spell book; N is ParCool's crawl
    LAYOUT.put("key.integratedterminals.terminal.portable.open", "alt+key.keyboard.i");
    // Create: Seats Third Person zoom sat on the bracket keys of the map settings (both packs)
    LAYOUT.put("key.createseatsthirdperson.zoom_in", "alt+key.keyboard.right.bracket");
    LAYOUT.put("key.createseatsthirdperson.zoom_out", "alt+key.keyboard.left.bracket");
    // its camera toggle sat on V with the Ars selection HUD, and (Circuits & Sigils) with TFMG's gear shift and the
    // Create: Renxin gun sight - both used from a seat. F4 is free in both packs, next to F5 (the game's own view key).
    LAYOUT.put("key.createseatsthirdperson.toggle", "key.keyboard.f4");
    // Circuits & Sigils: TFMG engine controller's custom button sat on B, so driving opened the backpack
    LAYOUT.put("tfmg.keyinfo.custom_button", "alt+key.keyboard.n");
    // PneumaticCraft helmet drone debugging sat on Y with the Aeronautics remote typewriter (set a key in Controls to use it)
    LAYOUT.put("pneumaticcraft.helmet.debugging.drone", "key.keyboard.unknown");
    // Quark: its always-on helpers sat on Z (spell slot), R (dodge), K (shader toggle) and F12 (shoulder view)
    LAYOUT.put("quark.keybind.change_hotbar", "key.keyboard.0");
    LAYOUT.put("quark.keybind.variant_selector", "key.keyboard.minus");
    LAYOUT.put("quark.keybind.lock_rotation", "key.keyboard.unknown");
    LAYOUT.put("quark.keybind.camera_mode", "key.keyboard.unknown");
    // coaster recording and diagnostics sat on the armour ability keys
    LAYOUT.put("key.coasters_immersion.toggle_smooth", "key.keyboard.unknown");
    LAYOUT.put("key.coasters_immersion.toggle_diagnostics", "key.keyboard.unknown");
    LAYOUT.put("key.coasters_immersion.toggle_recording", "key.keyboard.unknown");
    // and these fired other screens during a ride: settings on K (also toggles shaders), the development pose key on G
    // (Curios), hands up on H (Accessories)
    LAYOUT.put("key.coasters_immersion.open_settings", "key.keyboard.unknown");
    LAYOUT.put("key.coasters_immersion.cycle_pose", "key.keyboard.unknown");
    LAYOUT.put("key.coasters_immersion.hands_up", "alt+key.keyboard.l");
  }

  /**
   * The keys the player's options.txt had a line for when the game started; null if that could not be read. The game
   * writes a line for every key it knows, so a key without one was never the player's choice (options.txt was deleted,
   * or a modpack replaced it) and gets the pack's layout, also when it had it before. Read while the mods are being
   * set up, before anything saves the file again.
   */
  private static final Set<String> SAVED = savedKeys();

  private static Set<String> savedKeys() {
    try {
      Path options = FMLPaths.GAMEDIR.get().resolve("options.txt");
      Set<String> keys = new HashSet<>();
      if (Files.exists(options)) for (String line : new String(Files.readAllBytes(options), StandardCharsets.UTF_8).split("\n")) {
        int end = line.indexOf(':');
        if (line.startsWith("key_") && end > 4) keys.add(line.substring(4, end));
      }
      return keys;
    } catch (Exception e) {
      return null;
    }
  }

  private static boolean done;

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    if (done) return;
    Minecraft mc = Minecraft.getInstance();
    if (mc.options == null) return;
    done = true;
    try {
      apply(mc);
    } catch (Throwable t) {
      System.err.println("[gg_compat_fixes] Could not apply pack keybind defaults: " + t);
    }
  }

  private static void apply(Minecraft mc) throws Exception {
    Path marker = FMLPaths.CONFIGDIR.get().resolve("gg_compat_fixes-keybinds.txt");
    Set<String> applied = new LinkedHashSet<>();
    if (Files.exists(marker)) {
      for (String line : Files.readAllLines(marker, StandardCharsets.UTF_8)) {
        String s = line.trim();
        if (!s.isEmpty() && !s.startsWith("#")) applied.add(s);
      }
    }
    Field defaultField = KeyMapping.class.getDeclaredField("defaultKey");
    defaultField.setAccessible(true);
    Field defaultModifierField = KeyMapping.class.getDeclaredField("keyModifierDefault");
    defaultModifierField.setAccessible(true);

    boolean changedKeys = false;
    boolean changedMarker = false;
    for (KeyMapping km : mc.options.keyMappings) {
      String target = LAYOUT.get(km.getName());
      if (target == null) continue;
      // "alt+key.keyboard.g" = hold Alt; a plain name = no modifier
      KeyModifier newModifier = KeyModifier.NONE;
      int plus = target.indexOf('+');
      if (plus > 0) {
        newModifier = KeyModifier.valueOf(target.substring(0, plus).toUpperCase(Locale.ROOT).replace("CTRL", "CONTROL"));
        target = target.substring(plus + 1);
      }
      InputConstants.Key newKey = InputConstants.getKey(target);
      boolean untouched = km.isDefault();
      boolean plainBefore = km.getKeyModifier() == KeyModifier.NONE;
      defaultField.set(km, newKey);
      defaultModifierField.set(km, newModifier);
      if (!applied.contains(km.getName()) || (SAVED != null && !SAVED.contains(km.getName()))) {
        if (untouched && plainBefore) {
          km.setKeyModifierAndCode(newModifier, newKey);
          changedKeys = true;
        }
        applied.add(km.getName());
        changedMarker = true;
      }
    }
    if (changedKeys) {
      KeyMapping.resetMapping();
      mc.options.save();
    }
    if (changedMarker) {
      List<String> out = new ArrayList<>();
      out.add("# Brass & Arcana: pack keybind defaults already applied to these keys.");
      out.add("# Delete a line to have that key moved to the pack default again (if you never changed it).");
      out.addAll(applied);
      Files.write(marker, out, StandardCharsets.UTF_8);
    }
  }
}
