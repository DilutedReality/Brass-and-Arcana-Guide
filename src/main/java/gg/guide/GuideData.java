package gg.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.fml.ModList;

import java.io.Reader;
import java.util.*;

/**
 * Guide content, loaded from assets/gg_guide/guide/guide.json.
 * Because it is a normal resource, KubeJS (kubejs/assets/...) or a resource pack can override it.
 */
public final class GuideData {
  public record Category(String id, String name, int color) {}
  public record Entry(String id, String category, String title, List<String> keywords, List<String> text, List<String> see) {}

  public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath("gg_guide", "guide/guide.json");

  public final List<Category> categories = new ArrayList<>();
  public final List<Entry> entries = new ArrayList<>();
  public final Map<String, Entry> byId = new HashMap<>();
  public final Map<String, Category> categoryById = new HashMap<>();
  public String error;

  public static GuideData load() {
    GuideData data = new GuideData();
    try {
      Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(FILE);
      if (res.isEmpty()) {
        data.error = "Guide file not found: " + FILE;
        return data;
      }
      try (Reader reader = res.get().openAsReader()) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        for (JsonElement el : root.getAsJsonArray("categories")) {
          JsonObject o = el.getAsJsonObject();
          int color = 0xFFFFFF;
          if (o.has("color")) color = (int) Long.parseLong(o.get("color").getAsString(), 16);
          Category c = new Category(o.get("id").getAsString(), o.get("name").getAsString(), color);
          data.categories.add(c);
          data.categoryById.put(c.id(), c);
        }
        for (JsonElement el : root.getAsJsonArray("entries")) {
          JsonObject o = el.getAsJsonObject();
          // "mods": a page about mods the game doesn't have is left out, with its search words and see-also links
          if (!allLoaded(strings(o.getAsJsonArray("mods")))) continue;
          List<String> text = new ArrayList<>();
          for (String line : strings(o.getAsJsonArray("text"))) {
            String shown = lineIfLoaded(line);
            if (shown != null) text.add(shown);
          }
          Entry e = new Entry(
              o.get("id").getAsString(),
              o.has("category") ? o.get("category").getAsString() : "misc",
              o.get("title").getAsString(),
              strings(o.getAsJsonArray("keywords")),
              text,
              strings(o.getAsJsonArray("see")));
          data.entries.add(e);
          data.byId.put(e.id(), e);
        }
      }
    } catch (Exception ex) {
      data.error = "Could not read guide: " + ex.getMessage();
    }
    return data;
  }

  private static boolean allLoaded(List<String> mods) {
    for (String m : mods) if (!ModList.get().isLoaded(m.trim())) return false;
    return true;
  }

  /**
   * A line that starts with "?modid " is shown only when that mod is installed, "?!modid " only when it isn't;
   * several mods are separated by commas ("?a,b " = all of them). Returns the line without its condition, or null.
   */
  static String lineIfLoaded(String line) {
    if (!line.startsWith("?")) return line;
    int space = line.indexOf(' ');
    if (space < 2) return line;
    String cond = line.substring(1, space);
    boolean not = cond.startsWith("!");
    if (not) cond = cond.substring(1);
    if (cond.isEmpty()) return line;
    boolean loaded = allLoaded(Arrays.asList(cond.split(",")));
    return loaded != not ? line.substring(space + 1) : null;
  }

  private static List<String> strings(JsonArray arr) {
    List<String> out = new ArrayList<>();
    if (arr != null) for (JsonElement e : arr) out.add(e.getAsString());
    return out;
  }

  /** Entries ordered by category, then as written. */
  public List<Entry> grouped() {
    List<Entry> out = new ArrayList<>();
    for (Category c : categories) for (Entry e : entries) if (e.category().equals(c.id())) out.add(e);
    for (Entry e : entries) if (!categoryById.containsKey(e.category())) out.add(e);
    return out;
  }

  /** Every search word must match somewhere; title hits rank highest, then keywords, then body text. */
  public List<Entry> search(String query) {
    String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
    List<Map.Entry<Entry, Integer>> scored = new ArrayList<>();
    for (Entry e : entries) {
      String title = e.title().toLowerCase(Locale.ROOT);
      String keys = String.join(" ", e.keywords()).toLowerCase(Locale.ROOT);
      String body = String.join(" ", e.text()).toLowerCase(Locale.ROOT);
      String cat = categoryById.containsKey(e.category()) ? categoryById.get(e.category()).name().toLowerCase(Locale.ROOT) : "";
      int score = 0;
      boolean all = true;
      for (String w : words) {
        if (w.isEmpty()) continue;
        int s = 0;
        if (title.contains(w)) s += title.startsWith(w) ? 12 : 8;
        if (keys.contains(w)) s += 5;
        if (cat.contains(w)) s += 2;
        if (body.contains(w)) s += 1;
        if (s == 0) { all = false; break; }
        score += s;
      }
      if (all && score > 0) scored.add(Map.entry(e, score));
    }
    scored.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
    List<Entry> out = new ArrayList<>();
    for (Map.Entry<Entry, Integer> s : scored) out.add(s.getKey());
    return out;
  }
}
