package gg.guide;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

/** Searchable in-game guide: search box + topic list on the left, the selected page on the right. */
public class GuideScreen extends Screen {
  private static final int ROW_H = 12;
  private static final int LINE_H = 10;
  private static final int C_PANEL = 0xE0101016;
  private static final int C_BORDER = 0xFF8C6D3F;
  private static final int C_TEXT = 0xFFE6E0D2;
  private static final int C_DIM = 0xFF9A9486;
  private static final int C_HEAD = 0xFFFFC857;
  private static final int C_LINK = 0xFF66D9EF;

  private static String lastQuery = "";
  private static String lastSelected = "welcome";

  private record Row(GuideData.Entry entry, String header, int color) {}
  private record Line(FormattedCharSequence seq, int color, int indent, String link) {}

  private final Screen parent;
  private GuideData data;
  private EditBox search;
  private final List<Row> rows = new ArrayList<>();
  private final List<Line> lines = new ArrayList<>();
  private GuideData.Entry selected;
  private int listScroll, textScroll;

  private int left, top, bottom, listW, listTop, textX, textW, textTop;

  public GuideScreen(Screen parent) {
    super(Component.literal("Brass & Arcana Guide"));
    this.parent = parent;
  }

  @Override
  protected void init() {
    if (data == null) data = GuideData.load();
    left = 10;
    top = 10;
    bottom = height - 10;
    listW = Math.max(140, Math.min(190, width / 3));
    listTop = top + 26;
    textX = left + listW + 8;
    textW = width - textX - 14;
    textTop = top + 6;

    search = new EditBox(font, left + 5, top + 5, listW - 10, 16, Component.literal("Search"));
    search.setHint(Component.literal("Search the guide...").withColor(0x8A8578));
    search.setValue(lastQuery);
    search.setResponder(q -> {
      lastQuery = q;
      listScroll = 0;
      rebuildRows();
    });
    addRenderableWidget(search);
    setInitialFocus(search);

    rebuildRows();
    GuideData.Entry e = data.byId.get(lastSelected);
    if (e == null && !data.entries.isEmpty()) e = data.entries.get(0);
    select(e);
  }

  private void rebuildRows() {
    rows.clear();
    String q = lastQuery == null ? "" : lastQuery.trim();
    if (q.isEmpty()) {
      for (GuideData.Category c : data.categories) {
        boolean any = false;
        for (GuideData.Entry e : data.entries) {
          if (!e.category().equals(c.id())) continue;
          if (!any) { rows.add(new Row(null, c.name(), 0xFF000000 | c.color())); any = true; }
          rows.add(new Row(e, null, 0));
        }
      }
    } else {
      List<GuideData.Entry> found = data.search(q);
      rows.add(new Row(null, found.isEmpty() ? "No results" : found.size() + " result" + (found.size() == 1 ? "" : "s"), C_HEAD));
      for (GuideData.Entry e : found) rows.add(new Row(e, null, 0));
    }
  }

  private void select(GuideData.Entry e) {
    selected = e;
    if (e != null) lastSelected = e.id();
    textScroll = 0;
    rebuildText();
  }

  private void rebuildText() {
    lines.clear();
    if (selected == null) {
      String msg = data.error != null ? data.error : "Nothing here yet.";
      for (FormattedCharSequence s : font.split(FormattedText.of(msg), textW)) lines.add(new Line(s, C_DIM, 0, null));
      return;
    }
    for (String raw : selected.text()) {
      if (raw.isEmpty()) { lines.add(new Line(FormattedCharSequence.EMPTY, C_TEXT, 0, null)); continue; }
      if (raw.startsWith("# ")) {
        lines.add(new Line(FormattedCharSequence.EMPTY, C_TEXT, 0, null));
        for (FormattedCharSequence s : font.split(FormattedText.of(raw.substring(2)), textW)) lines.add(new Line(s, C_HEAD, 0, null));
        continue;
      }
      if (raw.startsWith("> ")) { // web link: "> Label | https://..."
        int bar = raw.indexOf(" | ");
        String label = bar > 0 ? raw.substring(2, bar) : raw.substring(2);
        String url = bar > 0 ? raw.substring(bar + 3).trim() : label.trim();
        for (FormattedCharSequence s : font.split(FormattedText.of("↗ " + label), textW - 6))
          lines.add(new Line(s, C_LINK, 6, url.startsWith("https://") ? "url:" + url : null));
        continue;
      }
      if (raw.startsWith("- ")) {
        List<FormattedCharSequence> parts = font.split(FormattedText.of(raw.substring(2)), textW - 10);
        for (int i = 0; i < parts.size(); i++) {
          lines.add(new Line(parts.get(i), C_TEXT, 10, i == 0 ? "•" : null));
        }
        continue;
      }
      for (FormattedCharSequence s : font.split(FormattedText.of(raw), textW)) lines.add(new Line(s, C_TEXT, 0, null));
    }
    List<GuideData.Entry> see = new ArrayList<>();
    for (String id : selected.see()) if (data.byId.containsKey(id)) see.add(data.byId.get(id));
    if (!see.isEmpty()) {
      lines.add(new Line(FormattedCharSequence.EMPTY, C_TEXT, 0, null));
      for (FormattedCharSequence s : font.split(FormattedText.of("See also:"), textW)) lines.add(new Line(s, C_HEAD, 0, null));
      for (GuideData.Entry e : see) {
        List<FormattedCharSequence> linkLine = font.split(FormattedText.of("→ " + e.title()), textW - 6);
        lines.add(new Line(linkLine.isEmpty() ? FormattedCharSequence.EMPTY : linkLine.get(0), C_LINK, 6, "@" + e.id()));
      }
    }
  }

  // ---------------------------------------------------------------- rendering

  @Override
  public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    super.renderBackground(g, mouseX, mouseY, partialTick);
    panel(g, left, top, left + listW, bottom);
    panel(g, textX - 4, top, width - 10, bottom);
  }

  private void panel(GuiGraphics g, int x1, int y1, int x2, int y2) {
    g.fill(x1, y1, x2, y2, C_PANEL);
    g.fill(x1, y1, x2, y1 + 1, C_BORDER);
    g.fill(x1, y2 - 1, x2, y2, C_BORDER);
    g.fill(x1, y1, x1 + 1, y2, C_BORDER);
    g.fill(x2 - 1, y1, x2, y2, C_BORDER);
  }

  @Override
  public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    super.render(g, mouseX, mouseY, partialTick);
    renderList(g, mouseX, mouseY);
    renderText(g, mouseX, mouseY);
    String hint = "Esc: close   Scroll: read   Enter: open top result";
    g.drawString(font, hint, textX, bottom - 12, C_DIM, false);
  }

  private void renderList(GuiGraphics g, int mouseX, int mouseY) {
    int y0 = listTop;
    int y1 = bottom - 4;
    listScroll = clamp(listScroll, 0, Math.max(0, rows.size() * ROW_H - (y1 - y0)));
    g.enableScissor(left + 1, y0, left + listW - 1, y1);
    int y = y0 - listScroll;
    for (Row r : rows) {
      if (y + ROW_H >= y0 && y <= y1) {
        if (r.entry() == null) {
          g.drawString(font, r.header(), left + 5, y + 2, r.color(), false);
        } else {
          boolean sel = r.entry() == selected;
          boolean hover = mouseX >= left && mouseX < left + listW && mouseY >= y && mouseY < y + ROW_H && mouseY >= y0 && mouseY < y1;
          if (sel) g.fill(left + 2, y, left + listW - 2, y + ROW_H, 0x66FFC857);
          else if (hover) g.fill(left + 2, y, left + listW - 2, y + ROW_H, 0x22FFFFFF);
          String t = font.plainSubstrByWidth(r.entry().title(), listW - 20);
          g.drawString(font, t, left + 12, y + 2, sel ? 0xFFFFFFFF : C_TEXT, false);
        }
      }
      y += ROW_H;
    }
    g.disableScissor();
  }

  private void renderText(GuiGraphics g, int mouseX, int mouseY) {
    if (selected != null) {
      g.drawString(font, selected.title(), textX, textTop, C_HEAD, true);
      GuideData.Category c = data.categoryById.get(selected.category());
      if (c != null) {
        int w = font.width(selected.title());
        String cat = "  — " + c.name();
        // left out when it would run over the edge; the list on the left shows the category too
        if (w + font.width(cat) <= textW) g.drawString(font, cat, textX + w, textTop, 0xFF000000 | c.color(), false);
      }
      g.fill(textX, textTop + 11, textX + textW, textTop + 12, C_BORDER);
    }
    int y0 = textTop + 16;
    int y1 = bottom - 16;
    textScroll = clamp(textScroll, 0, Math.max(0, lines.size() * LINE_H - (y1 - y0)));
    g.enableScissor(textX - 2, y0, textX + textW + 2, y1);
    int y = y0 - textScroll;
    for (Line l : lines) {
      if (y + LINE_H >= y0 && y <= y1) {
        if ("•".equals(l.link())) g.drawString(font, "•", textX + 2, y, C_HEAD, false);
        int color = l.color();
        if (l.link() != null && (l.link().startsWith("@") || l.link().startsWith("url:"))
            && mouseX >= textX && mouseX < textX + textW && mouseY >= y && mouseY < y + LINE_H) color = 0xFFFFFFFF;
        g.drawString(font, l.seq(), textX + l.indent(), y, color, false);
      }
      y += LINE_H;
    }
    g.disableScissor();
    if (lines.size() * LINE_H > (y1 - y0)) {
      int total = lines.size() * LINE_H;
      int barH = Math.max(12, (y1 - y0) * (y1 - y0) / total);
      int barY = y0 + (int) ((long) (y1 - y0 - barH) * textScroll / Math.max(1, total - (y1 - y0)));
      g.fill(width - 14, barY, width - 12, barY + barH, C_BORDER);
    }
  }

  // ---------------------------------------------------------------- input

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    int step = (int) Math.round(scrollY * 3 * LINE_H);
    if (mouseX < left + listW) listScroll -= step;
    else textScroll -= step;
    return true;
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (super.mouseClicked(mouseX, mouseY, button)) return true;
    if (button != 0) return false;
    // topic list
    if (mouseX >= left && mouseX < left + listW && mouseY >= listTop && mouseY < bottom - 4) {
      int idx = (int) ((mouseY - listTop + listScroll) / ROW_H);
      if (idx >= 0 && idx < rows.size() && rows.get(idx).entry() != null) {
        select(rows.get(idx).entry());
        return true;
      }
    }
    // "see also" links
    int y0 = textTop + 16;
    if (mouseX >= textX && mouseX < textX + textW && mouseY >= y0 && mouseY < bottom - 16) {
      int idx = (int) ((mouseY - y0 + textScroll) / LINE_H);
      if (idx >= 0 && idx < lines.size()) {
        String link = lines.get(idx).link();
        if (link != null && link.startsWith("@") && data.byId.containsKey(link.substring(1))) {
          select(data.byId.get(link.substring(1)));
          return true;
        }
        if (link != null && link.startsWith("url:")) { // vanilla "Open this link?" confirmation
          net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this, link.substring(4));
          return true;
        }
      }
    }
    return false;
  }

  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
      for (Row r : rows) if (r.entry() != null) { select(r.entry()); return true; }
    }
    if (keyCode == InputConstants.KEY_PAGEDOWN) { textScroll += 10 * LINE_H; return true; }
    if (keyCode == InputConstants.KEY_PAGEUP) { textScroll -= 10 * LINE_H; return true; }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }

  @Override
  public void onClose() {
    minecraft.setScreen(parent);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  private static int clamp(int v, int lo, int hi) {
    return Math.max(lo, Math.min(hi, v));
  }
}
