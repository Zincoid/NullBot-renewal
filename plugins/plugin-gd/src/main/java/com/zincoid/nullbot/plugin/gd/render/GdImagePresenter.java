package com.zincoid.nullbot.plugin.gd.render;

import com.zincoid.nullbot.plugin.gd.GdText;
import com.zincoid.nullbot.plugin.gd.model.GddlB20View;
import com.zincoid.nullbot.plugin.gd.model.LevelView;
import com.zincoid.nullbot.plugin.gd.model.LocalB20View;
import com.zincoid.nullbot.plugin.gd.model.SearchView;
import com.zincoid.nullbot.plugin.gd.service.GdScore;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.module.render.PluginRenderer;
import com.zincoid.nullbot.core.module.render.ImageData;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgAlign;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgCell;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgColumn;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgPositionedLine;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgTable;
import com.zincoid.nullbot.core.module.render.svg.layout.SvgText;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * GD 图片呈现器：用 JTE/SVG 模板渲染搜索列表、关卡详情与 B20 卡片。
 * <p>GD image presenter: renders search lists, level details, and B20 cards with JTE/SVG templates.</p>
 */
@Slf4j
public final class GdImagePresenter implements GdPresenter {

    private static final String STAR = "\uF005";
    private static final String ICON_DOWNLOAD = "\uF019";
    private static final String ICON_LIKES = "\uF004";
    private static final String ICON_LENGTH = "\uF017";
    private static final String ICON_OBJECTS = "\uF1B2";
    private static final int TIER_MAX = 40;
    private static final int TIER_GREEN = 0x8FD3A8;
    private static final int TIER_BLUE = 0xA7C6FF;
    private static final int TIER_RED = 0xFF8F8F;
    private static final String COLOR_DOWNLOADS = "#8FD3A8";
    private static final String COLOR_LIKES = "#FF8F8F";
    private static final String COLOR_LENGTH = "#A7C6FF";
    private static final String COLOR_OBJECTS = "#E8D48A";

    private final PluginRenderer renderer;
    private final GdPresenter fallback;

    /**
     * 创建图片呈现器。
     * <p>Creates the image presenter.</p>
     *
     * @param renderer the plugin renderer
     * @param fallback the text presenter used when rendering fails
     */
    public GdImagePresenter(PluginRenderer renderer, GdPresenter fallback) {
        this.renderer = renderer;
        this.fallback = fallback;
    }

    // ════ Present ═════════════════

    @Override
    public MsgContent search(Language language, SearchView view) {
        try {
            List<List<String>> rows = new ArrayList<>();
            for (int i = 0; i < view.levels().size(); i++) {
                SearchView.LevelSummary level = view.levels().get(i);
                rows.add(List.of(
                        String.format(Locale.ROOT, "%02d.", i + 1),
                        level.name(),
                        String.valueOf(level.id()),
                        level.difficulty(),
                        level.author(),
                        STAR + " " + level.stars()));
            }
            List<SvgColumn> columns = List.of(
                    new SvgColumn("#", 40, SvgAlign.START),
                    new SvgColumn(GdText.HEAD_LEVEL.of(language), 230, SvgAlign.START),
                    new SvgColumn("ID", 130, SvgAlign.START),
                    new SvgColumn(GdText.DIFFICULTY.of(language), 150, SvgAlign.START),
                    new SvgColumn(GdText.AUTHOR.of(language), 270, SvgAlign.START),
                    new SvgColumn(GdText.STARS.of(language), 60, SvgAlign.END));
            List<SvgCell> cells = SvgTable.build(
                    40, 158, 192, 34, columns, rows, 14, 16, "#C9CFD8", "#E6E9EE");
            int height = 190 + (rows.size() + 1) * 34 + 60;
            Map<String, Object> model = Map.ofEntries(
                    Map.entry("title", SvgText.escape(GdText.SEARCH_HEADING.of(
                            language, truncate(view.query(), 24)))),
                    Map.entry("page", SvgText.escape(GdText.SEARCH_PAGE.of(
                            language, view.page()))),
                    Map.entry("cells", cells),
                    Map.entry("prompt", SvgText.escape(GdText.SEARCH_PROMPT.of(language, view.waitSeconds()))),
                    Map.entry("height", height)
            );
            return image(renderer.template("search.jte", model));
        } catch (RuntimeException e) {
            log.warn("GD search card render failed; falling back to text", e);
            return fallback.search(language, view);
        }
    }

    @Override
    public MsgContent level(Language language, LevelView view) {
        try {
            String meta = GdText.AUTHOR.of(language) + ": " + view.author()
                    + " · " + GdText.DIFFICULTY.of(language) + ": " + view.difficulty()
                    + " · " + STAR + " " + view.stars();
            List<StatCard> stats = List.of(
                    new StatCard(464, 170,
                            statLabel(ICON_DOWNLOAD, GdText.DOWNLOADS, language),
                            number(view.downloads()), COLOR_DOWNLOADS),
                    new StatCard(702, 170,
                            statLabel(ICON_LIKES, GdText.LIKES, language),
                            number(view.likes()), COLOR_LIKES),
                    new StatCard(464, 254,
                            statLabel(ICON_LENGTH, GdText.LENGTH, language),
                            SvgText.escape(SvgText.fit(view.length(), 180, 20)),
                            COLOR_LENGTH),
                    new StatCard(702, 254,
                            statLabel(ICON_OBJECTS, GdText.OBJECTS, language),
                            objectCount(view.objects()), COLOR_OBJECTS)
            );
            List<SvgPositionedLine> descriptionLines = description(view);
            Map<String, Object> model = Map.ofEntries(
                    Map.entry("title", SvgText.escape(SvgText.fit(view.name(), 750, 32))),
                    Map.entry("levelId", String.valueOf(view.id())),
                    Map.entry("meta", SvgText.escape(SvgText.fit(meta, 870, 15))),
                    Map.entry("stats", stats),
                    Map.entry("gddl", gddlCard(language, view)),
                    Map.entry("songLabel", label(GdText.SONG, language)),
                    Map.entry("songValue", song(view)),
                    Map.entry("descriptionLabel", label(GdText.DESCRIPTION, language)),
                    Map.entry("descriptionLines", descriptionLines),
                    Map.entry("thumbnail", ImageData.cover(view.thumbnail(), 800, 450)),
                    Map.entry("noThumbnail", SvgText.escape(GdText.NO_THUMBNAIL.of(language))),
                    Map.entry("height", 576)
            );
            return image(renderer.template("level.jte", model));
        } catch (RuntimeException e) {
            log.warn("GD level card render failed; falling back to text", e);
            return fallback.level(language, view);
        }
    }

    @Override
    public MsgContent gddlB20(Language language, GddlB20View view) {
        try {
            List<List<String>> rows = new ArrayList<>();
            List<List<String>> cellColors = new ArrayList<>();
            int limit = Math.min(view.limit(), view.top().size());
            for (int i = 0; i < limit; i++) {
                GddlB20View.Play play = view.top().get(i);
                rows.add(List.of(
                        String.format(Locale.ROOT, "%02d.", i + 1),
                        play.name(),
                        String.valueOf(play.levelId()),
                        GdText.TIER_VALUE.of(language, play.tier(), play.rating()),
                        play.progress() + "%",
                        format(play.rt())));
                cellColors.add(b20RowColors(play.tier()));
            }
            List<SvgColumn> columns = List.of(
                    new SvgColumn("#", 40, SvgAlign.START),
                    new SvgColumn(GdText.HEAD_LEVEL.of(language), 350, SvgAlign.START),
                    new SvgColumn("ID", 130, SvgAlign.MIDDLE),
                    new SvgColumn(GdText.TIER.of(language), 120, SvgAlign.MIDDLE),
                    new SvgColumn(GdText.PROGRESS.of(language), 120, SvgAlign.MIDDLE),
                    new SvgColumn("rt", 120, SvgAlign.END));
            List<SvgCell> cells = SvgTable.build(
                    40, 310, 346, 32, columns, rows, 14, 16, "#C9CFD8", "#E6E9EE",
                    cellColors);
            String stats1 = GdText.COMPLETED.of(language) + " " + view.beatenTotal()
                    + " · " + GdText.IN_PROGRESS.of(language) + " " + view.beatingTotal();
            String stats2 = GdText.HIGHEST_TIER.of(language) + " " + view.highestTier()
                    + " · " + GdText.SAMPLE.of(language) + " " + view.sample();
            if (view.sample() < GdScore.B20_SIZE)
                stats2 += " (" + GdText.FEWER_THAN_20.of(language) + ")";
            int height = 360 + (rows.size() + 1) * 32 + 50;
            String userId = "#" + view.userId();
            String userName = SvgText.fit(view.userName(),
                    760 - SvgText.width(" " + userId, 20), 32);
            Map<String, Object> model = Map.ofEntries(
                    Map.entry("user", SvgText.escape(userName)),
                    Map.entry("userId", SvgText.escape(userId)),
                    Map.entry("labelB20", SvgText.escape(GdText.GDDL_B20.of(language))),
                    Map.entry("score", format(view.score())),
                    Map.entry("stats1", SvgText.escape(stats1)),
                    Map.entry("stats2", SvgText.escape(stats2)),
                    Map.entry("cells", cells),
                    Map.entry("avatar", ImageData.square(view.avatar(), 160)),
                    Map.entry("note", SvgText.escape(GdText.GDDL_B20_NOTE.of(language))),
                    Map.entry("height", height)
            );
            return image(renderer.template("gddl-b20.jte", model));
        } catch (RuntimeException e) {
            log.warn("GD B20 card render failed; falling back to text", e);
            return fallback.gddlB20(language, view);
        }
    }

    @Override
    public MsgContent localB20(Language language, LocalB20View view) {
        try {
            List<List<String>> rows = new ArrayList<>();
            List<List<String>> cellColors = new ArrayList<>();
            int limit = Math.min(view.limit(), view.top().size());
            for (int i = 0; i < limit; i++) {
                LocalB20View.Play play = view.top().get(i);
                rows.add(List.of(
                        String.format(Locale.ROOT, "%02d.", i + 1),
                        play.name(),
                        String.valueOf(play.levelId()),
                        GdText.TIER_VALUE.of(language, play.tier(), play.rating()),
                        play.progress() + "%",
                        format(play.rt())));
                cellColors.add(b20RowColors(play.tier()));
            }
            List<SvgColumn> columns = List.of(
                    new SvgColumn("#", 40, SvgAlign.START),
                    new SvgColumn(GdText.HEAD_LEVEL.of(language), 350, SvgAlign.START),
                    new SvgColumn("ID", 130, SvgAlign.MIDDLE),
                    new SvgColumn(GdText.TIER.of(language), 120, SvgAlign.MIDDLE),
                    new SvgColumn(GdText.PROGRESS.of(language), 120, SvgAlign.MIDDLE),
                    new SvgColumn("rt", 120, SvgAlign.END));
            List<SvgCell> cells = SvgTable.build(
                    40, 310, 346, 32, columns, rows, 14, 16, "#C9CFD8", "#E6E9EE",
                    cellColors);
            String stats1 = GdText.COMPLETED.of(language) + " " + view.beatenTotal()
                    + " · " + GdText.IN_PROGRESS.of(language) + " " + view.beatingTotal();
            String stats2 = GdText.HIGHEST_TIER.of(language) + " " + view.highestTier()
                    + " · " + GdText.SAMPLE.of(language) + " " + view.sample();
            if (view.sample() < GdScore.B20_SIZE)
                stats2 += " (" + GdText.FEWER_THAN_20.of(language) + ")";
            if (view.unratedTotal() > 0)
                stats2 += " · " + GdText.UNRATED_SKIPPED.of(language, view.unratedTotal());
            int height = 360 + (rows.size() + 1) * 32 + 50;
            String userId = "#" + view.userId();
            String userName = SvgText.fit(view.userName(),
                    760 - SvgText.width(" " + userId, 20), 32);
            Map<String, Object> model = Map.ofEntries(
                    Map.entry("user", SvgText.escape(userName)),
                    Map.entry("userId", SvgText.escape(userId)),
                    Map.entry("labelB20", SvgText.escape(GdText.LOCAL_B20.of(language))),
                    Map.entry("score", format(view.score())),
                    Map.entry("stats1", SvgText.escape(stats1)),
                    Map.entry("stats2", SvgText.escape(stats2)),
                    Map.entry("cells", cells),
                    Map.entry("avatar", ImageData.square(view.avatar(), 160)),
                    Map.entry("note", SvgText.escape(GdText.LOCAL_B20_NOTE.of(language))),
                    Map.entry("height", height)
            );
            return image(renderer.template("local-b20.jte", model));
        } catch (RuntimeException e) {
            log.warn("GD local B20 card render failed; falling back to text", e);
            return fallback.localB20(language, view);
        }
    }

    // ════ Helpers ═════════════════

    private static MsgContent image(byte[] png) {
        return MsgContent.builder().imageBase64(png).build();
    }

    private static String song(LevelView view) {
        if (view.song() == null || view.song().isBlank()) return "";
        String suffix = view.songId() == null ? "" : " · ID " + view.songId();
        double titleWidth = Math.max(0, 456 - SvgText.width(suffix, 15));
        return SvgText.escape(SvgText.fit(view.song(), titleWidth, 15))
                + SvgText.escape(suffix);
    }

    private static List<SvgPositionedLine> description(LevelView view) {
        List<String> wrapped = wrap(clean(view.description(), 400), 456, 15, 4);
        List<SvgPositionedLine> lines = new ArrayList<>(wrapped.size());
        for (int i = 0; i < wrapped.size(); i++) {
            lines.add(new SvgPositionedLine(
                    SvgText.escape(wrapped.get(i)), 427 + i * 22, 15, "#C9CFD8"));
        }
        return lines;
    }

    private static GddlCard gddlCard(Language language, LevelView view) {
        Integer tier = view.tier();
        if (tier == null) {
            String status = view.gddlFailed()
                    ? GdText.GDDL_QUERY_FAILED.of(language)
                    : GdText.GDDL_NOT_RATED.of(language);
            return new GddlCard("—", "GDDL",
                    List.of(new GddlPart(SvgText.escape(status), 190, false, false, "#8F98A3")),
                    "", "#8F98A3");
        }
        StringBuilder extra = new StringBuilder();
        if (view.ratingCount() != null)
            extra.append(number(view.ratingCount())).append(' ')
                    .append(GdText.RATINGS.of(language));
        if (view.aredlPosition() != null) {
            if (!extra.isEmpty()) extra.append(" · ");
            extra.append("AREDL #").append(view.aredlPosition());
        }
        String enjoyment = decimal(view.enjoyment());
        if (!"-".equals(enjoyment)) enjoyment += "/10";
        List<GddlPart> mainParts = new ArrayList<>();
        double x = 190;
        x = addGddlPart(mainParts, GdText.RATING.of(language), x, true, false, "#8F98A3");
        x = addGddlPart(mainParts, decimal(view.rating()), x + 4, false, true, "#F2F3F5");
        x = addGddlPart(mainParts, "·", x + 10, false, false, "#8F98A3");
        x = addGddlPart(mainParts, GdText.ENJOYMENT.of(language), x + 10, true, false, "#8F98A3");
        addGddlPart(mainParts, enjoyment, x + 4, false, true, "#F2F3F5");
        return new GddlCard(String.valueOf(tier), label(GdText.TIER, language),
                mainParts,
                SvgText.escape(SvgText.fit(extra.toString(), 240, 13)),
                tierAccent(tier));
    }

    private static double addGddlPart(List<GddlPart> parts, String text, double x,
                                      boolean bold, boolean italic, String color) {
        parts.add(new GddlPart(SvgText.escape(text), x, bold, italic, color));
        return x + SvgText.width(text, 15);
    }

    private static String label(GdText text, Language language) {
        return SvgText.escape(text.of(language).toUpperCase(Locale.ROOT));
    }

    private static String statLabel(String icon, GdText text, Language language) {
        return SvgText.escape(icon + " " + text.of(language).toUpperCase(Locale.ROOT));
    }

    private static List<String> b20RowColors(int tier) {
        String color = tierAccent(tier);
        return List.of(color, color, color, color, color, color);
    }

    private static String tierAccent(int tier) {
        double ratio = Math.max(0, Math.min(TIER_MAX, tier)) / (double) TIER_MAX;
        int from = ratio <= 0.5 ? TIER_GREEN : TIER_BLUE;
        int to = ratio <= 0.5 ? TIER_BLUE : TIER_RED;
        double progress = ratio <= 0.5 ? ratio * 2 : (ratio - 0.5) * 2;
        int red = mix((from >> 16) & 0xFF, (to >> 16) & 0xFF, progress);
        int green = mix((from >> 8) & 0xFF, (to >> 8) & 0xFF, progress);
        int blue = mix(from & 0xFF, to & 0xFF, progress);
        return String.format(Locale.ROOT, "#%02X%02X%02X", red, green, blue);
    }

    private static int mix(int from, int to, double ratio) {
        return (int) Math.round(from + (to - from) * ratio);
    }

    private static List<String> wrap(String value, double maxWidth, float size, int maxLines) {
        List<String> lines = new ArrayList<>();
        if (value == null || value.isBlank() || maxLines <= 0) return lines;
        String text = value.strip();
        int start = 0;
        while (start < text.length() && lines.size() < maxLines) {
            if (lines.size() == maxLines - 1) {
                lines.add(SvgText.fit(text.substring(start), maxWidth, size));
                break;
            }
            int end = start;
            int lastSpace = -1;
            while (end < text.length()) {
                int next = text.offsetByCodePoints(end, 1);
                if (SvgText.width(text.substring(start, next), size) > maxWidth) break;
                end = next;
                if (text.charAt(end - 1) == ' ') lastSpace = end;
            }
            if (end == start) end = text.offsetByCodePoints(start, 1);
            if (end >= text.length()) {
                lines.add(text.substring(start));
                break;
            }
            int cut = lastSpace > start ? lastSpace : end;
            String line = text.substring(start, cut).strip();
            if (!line.isEmpty()) lines.add(line);
            start = cut;
            while (start < text.length() && text.charAt(start) == ' ') start++;
        }
        return lines;
    }

    /**
     * 关卡统计卡片。
     * <p>A level stat card.</p>
     *
     * @param x     the x coordinate
     * @param y     the y coordinate
     * @param label the stat label
     * @param value the stat value
     * @param color the stat value color
     */
    public record StatCard(int x, int y, String label, String value, String color) {
    }

    /**
     * GDDL 面板数据。
     * <p>GDDL panel data.</p>
     *
     * @param tier      the tier value, or an em dash when unrated
     * @param label     the tier label
     * @param mainParts the rating line segments
     * @param extra     the secondary rating details
     * @param accent    the accent color
     */
    public record GddlCard(String tier, String label, List<GddlPart> mainParts,
                           String extra, String accent) {
    }

    /**
     * GDDL 评分行的一个文本片段。
     * <p>A text segment on the GDDL rating line.</p>
     *
     * @param text   the escaped text
     * @param x      the x coordinate
     * @param bold   whether the segment is bold
     * @param italic whether the segment is italic
     * @param color  the text color
     */
    public record GddlPart(String text, double x, boolean bold, boolean italic, String color) {
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static String objectCount(int value) {
        return number(value) + (value == LevelView.OBJECT_COUNT_CAP ? "+" : "");
    }

    private static String decimal(Double value) {
        return value == null || value.isNaN() ? "-" : format(value);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String clean(String value, int max) {
        if (value == null) return "";
        return truncate(value.replaceAll("\\s+", " ").strip(), max);
    }

    private static String truncate(String value, int max) {
        if (value == null) return "";
        if (value.codePointCount(0, value.length()) <= max) return value;
        return value.substring(0, value.offsetByCodePoints(0, max)) + "…";
    }
}
