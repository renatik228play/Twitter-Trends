package visualization;

import model.State;
import model.Tweet;
import java.io.*;
import java.util.*;

/**
 * Problem 6: Renders a colored US map as an SVG file with tweet dots.
 *
 * - White background, continental US fills the canvas
 * - Alaska and Hawaii shown as inset boxes (bottom-left area)
 * - Each state colored by average sentiment (blue (negative) <- white (neutral) -> orange (positive))
 * - Each tweet shown as a colored dot (blue=negative, white=no sentiment, orange=positive)
 */
public class MapRenderer {

    // ── Continental US projection bounds ──────────────────────────────────────
    private static final double CONT_MIN_LON = -124.8;
    private static final double CONT_MAX_LON =  -66.9;
    private static final double CONT_MIN_LAT =   24.4;
    private static final double CONT_MAX_LAT =   49.4;

    private static final int WIDTH      = 960;
    private static final int MAP_HEIGHT = 540;
    private static final int TITLE_H    = 30;
    private static final int LEGEND_H   = 28;
    private static final int TOTAL_H    = TITLE_H + MAP_HEIGHT + LEGEND_H;

    // ── Alaska inset ──────────────────────────────────────────────────────────
    private static final double AK_MIN_LON = -168.5;
    private static final double AK_MAX_LON = -130.0;
    private static final double AK_MIN_LAT =   54.0;
    private static final double AK_MAX_LAT =   71.5;
    private static final int AK_X = 10;
    private static final int AK_Y = TITLE_H + MAP_HEIGHT - 160;
    private static final int AK_W = 175;
    private static final int AK_H = 130;

    // ── Hawaii inset ──────────────────────────────────────────────────────────
    private static final double HI_MIN_LON = -160.3;
    private static final double HI_MAX_LON = -154.7;
    private static final double HI_MIN_LAT =   18.9;
    private static final double HI_MAX_LAT =   22.3;
    private static final int HI_X = 240;
    private static final int HI_Y = TITLE_H + MAP_HEIGHT - 95;
    private static final int HI_W = 110;
    private static final int HI_H = 65;

    private static final Set<String> INSET_STATES = new HashSet<>(Arrays.asList("AK", "HI", "PR"));

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Full render: states colored by sentiment + tweet dots.
     */
    public static void renderToSVG(List<State> states,
                                   Map<String, Double> sentimentMap,
                                   Map<Tweet, Double> tweetSentiments,
                                   List<Tweet> allTweets,
                                   String outputPath,
                                   String term) throws IOException {

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append(String.format(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\">\n",
            WIDTH, TOTAL_H));

        // Defs
        sb.append("  <defs>\n");
        sb.append("    <linearGradient id=\"sentGrad\" x1=\"0\" x2=\"1\" y1=\"0\" y2=\"0\">\n");
        sb.append("      <stop offset=\"0%\" stop-color=\"#1565C0\"/>\n");
        sb.append("      <stop offset=\"50%\" stop-color=\"#FFFFFF\"/>\n");
        sb.append("      <stop offset=\"100%\" stop-color=\"#E65100\"/>\n");
        sb.append("    </linearGradient>\n");
        sb.append(String.format(
            "    <clipPath id=\"akClip\"><rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\"/></clipPath>\n",
            AK_X, AK_Y, AK_W, AK_H));
        sb.append(String.format(
            "    <clipPath id=\"hiClip\"><rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\"/></clipPath>\n",
            HI_X, HI_Y, HI_W, HI_H));
        sb.append(String.format(
            "    <clipPath id=\"mainClip\"><rect x=\"0\" y=\"%d\" width=\"%d\" height=\"%d\"/></clipPath>\n",
            TITLE_H, WIDTH, MAP_HEIGHT));
        sb.append("  </defs>\n");

        // White background
        sb.append(String.format(
            "  <rect width=\"%d\" height=\"%d\" fill=\"white\"/>\n", WIDTH, TOTAL_H));
        sb.append(String.format(
            "  <rect x=\"0\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"#E8EEF5\"/>\n",
            TITLE_H, WIDTH, MAP_HEIGHT));

        // Title
        sb.append(String.format(
            "  <text x=\"%d\" y=\"21\" text-anchor=\"middle\" " +
            "font-family=\"Arial,sans-serif\" font-size=\"15\" font-weight=\"bold\" fill=\"#111\">" +
            "Twitter Sentiment: \"%s\"</text>\n",
            WIDTH / 2, escapeXml(term)));

        // Continental states
        for (State state : states) {
            if (INSET_STATES.contains(state.getPostalCode())) continue;
            Double sentiment = sentimentMap.get(state.getPostalCode());
            String fill = stateColor(sentiment);
            for (List<List<double[]>> polygon : state.getPolygons()) {
                for (List<double[]> ring : polygon) {
                    String path = buildPathCont(ring);
                    if (path.isEmpty()) continue;
                    sb.append(String.format(
                        "  <path d=\"%s\" fill=\"%s\" stroke=\"#666\" stroke-width=\"0.7\" clip-path=\"url(#mainClip)\"/>\n",
                        path, fill));
                }
            }
        }

        // Tweet dots — continental
        if (allTweets != null) {
            for (Tweet tweet : allTweets) {
                double lat = tweet.getLatitude();
                double lon = tweet.getLongitude();
                if (lon < -140 || lon > CONT_MAX_LON + 2) continue;
                if (lat < CONT_MIN_LAT - 2 || lat > CONT_MAX_LAT + 2) continue;
                Double sentiment = tweetSentiments != null ? tweetSentiments.get(tweet) : null;
                double[] sc = contProject(lat, lon);
                String dotFill   = tweetDotColor(sentiment);
                String dotStroke = sentiment == null ? "#999999" : "rgba(0,0,0,0.4)";
                sb.append(String.format(Locale.US,
                    "  <circle cx=\"%.2f\" cy=\"%.2f\" r=\"3.5\" fill=\"%s\" " +
                    "stroke=\"%s\" stroke-width=\"0.7\" opacity=\"0.85\" clip-path=\"url(#mainClip)\"/>\n",
                    sc[0], sc[1], dotFill, dotStroke));
            }
        }

        // State labels (drawn last so they sit on top of dots)
        for (State state : states) {
            if (INSET_STATES.contains(state.getPostalCode())) continue;
            double[] sc = contProject(state.getCenterLat(), state.getCenterLon());
            sb.append(String.format(Locale.US,
                "  <text x=\"%.1f\" y=\"%.1f\" text-anchor=\"middle\" dominant-baseline=\"middle\" " +
                "font-family=\"Arial,sans-serif\" font-size=\"9\" fill=\"#111\" font-weight=\"bold\" " +
                "clip-path=\"url(#mainClip)\">%s</text>\n",
                sc[0], sc[1], state.getPostalCode()));
        }

        // AK inset
        sb.append(String.format(
            "  <rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"#E8EEF5\" stroke=\"#aaa\" stroke-width=\"1\"/>\n",
            AK_X, AK_Y, AK_W, AK_H));
        for (State state : states) {
            if (!"AK".equals(state.getPostalCode())) continue;
            String fill = stateColor(sentimentMap.get("AK"));
            for (List<List<double[]>> polygon : state.getPolygons()) {
                for (List<double[]> ring : polygon) {
                    if (!hasPointsInBounds(ring, AK_MIN_LON, AK_MAX_LON, AK_MIN_LAT, AK_MAX_LAT)) continue;
                    String path = buildPathInset(ring, AK_MIN_LON, AK_MAX_LON, AK_MIN_LAT, AK_MAX_LAT, AK_X, AK_Y, AK_W, AK_H);
                    if (path.isEmpty()) continue;
                    sb.append(String.format(
                        "  <path d=\"%s\" fill=\"%s\" stroke=\"#666\" stroke-width=\"0.5\" clip-path=\"url(#akClip)\"/>\n",
                        path, fill));
                }
            }
        }
        if (allTweets != null) {
            for (Tweet tweet : allTweets) {
                double lat = tweet.getLatitude(); double lon = tweet.getLongitude();
                if (lat < AK_MIN_LAT || lat > AK_MAX_LAT || lon < AK_MIN_LON || lon > AK_MAX_LON) continue;
                double[] sc = insetProject(lat, lon, AK_MIN_LON, AK_MAX_LON, AK_MIN_LAT, AK_MAX_LAT, AK_X, AK_Y, AK_W, AK_H);
                Double sentiment = tweetSentiments != null ? tweetSentiments.get(tweet) : null;
                sb.append(String.format(Locale.US,
                    "  <circle cx=\"%.2f\" cy=\"%.2f\" r=\"2.5\" fill=\"%s\" stroke=\"rgba(0,0,0,0.3)\" stroke-width=\"0.5\" clip-path=\"url(#akClip)\"/>\n",
                    sc[0], sc[1], tweetDotColor(sentiment)));
            }
        }
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"9\" font-weight=\"bold\" fill=\"#333\">AK</text>\n",
            AK_X + 5, AK_Y + 13));

        // HI inset
        sb.append(String.format(
            "  <rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"#E8EEF5\" stroke=\"#aaa\" stroke-width=\"1\"/>\n",
            HI_X, HI_Y, HI_W, HI_H));
        for (State state : states) {
            if (!"HI".equals(state.getPostalCode())) continue;
            String fill = stateColor(sentimentMap.get("HI"));
            for (List<List<double[]>> polygon : state.getPolygons()) {
                for (List<double[]> ring : polygon) {
                    if (!hasPointsInBounds(ring, HI_MIN_LON, HI_MAX_LON, HI_MIN_LAT, HI_MAX_LAT)) continue;
                    String path = buildPathInset(ring, HI_MIN_LON, HI_MAX_LON, HI_MIN_LAT, HI_MAX_LAT, HI_X, HI_Y, HI_W, HI_H);
                    if (path.isEmpty()) continue;
                    sb.append(String.format(
                        "  <path d=\"%s\" fill=\"%s\" stroke=\"#666\" stroke-width=\"0.5\" clip-path=\"url(#hiClip)\"/>\n",
                        path, fill));
                }
            }
        }
        if (allTweets != null) {
            for (Tweet tweet : allTweets) {
                double lat = tweet.getLatitude(); double lon = tweet.getLongitude();
                if (lat < HI_MIN_LAT || lat > HI_MAX_LAT || lon < HI_MIN_LON || lon > HI_MAX_LON) continue;
                double[] sc = insetProject(lat, lon, HI_MIN_LON, HI_MAX_LON, HI_MIN_LAT, HI_MAX_LAT, HI_X, HI_Y, HI_W, HI_H);
                Double sentiment = tweetSentiments != null ? tweetSentiments.get(tweet) : null;
                sb.append(String.format(Locale.US,
                    "  <circle cx=\"%.2f\" cy=\"%.2f\" r=\"2.5\" fill=\"%s\" stroke=\"rgba(0,0,0,0.3)\" stroke-width=\"0.5\" clip-path=\"url(#hiClip)\"/>\n",
                    sc[0], sc[1], tweetDotColor(sentiment)));
            }
        }
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"9\" font-weight=\"bold\" fill=\"#333\">HI</text>\n",
            HI_X + 5, HI_Y + 13));

        // Legend
        appendLegend(sb);

        sb.append("</svg>\n");

        new File(outputPath).getParentFile().mkdirs();
        try (PrintWriter pw = new PrintWriter(new FileWriter(outputPath))) {
            pw.print(sb.toString());
        }
        System.out.println("Map saved to: " + outputPath);
    }

    /**
     * Backward-compatible overload (no tweet dots).
     */
    public static void renderToSVG(List<State> states,
                                   Map<String, Double> sentimentMap,
                                   String outputPath,
                                   String term) throws IOException {
        renderToSVG(states, sentimentMap, null, null, outputPath, term);
    }

    // ── Projections ───────────────────────────────────────────────────────────

    private static double[] contProject(double lat, double lon) {
        double x = (lon - CONT_MIN_LON) / (CONT_MAX_LON - CONT_MIN_LON) * WIDTH;
        double y = TITLE_H + (CONT_MAX_LAT - lat) / (CONT_MAX_LAT - CONT_MIN_LAT) * MAP_HEIGHT;
        return new double[]{x, y};
    }

    private static double[] insetProject(double lat, double lon,
                                          double minLon, double maxLon,
                                          double minLat, double maxLat,
                                          int bx, int by, int bw, int bh) {
        double x = bx + (lon - minLon) / (maxLon - minLon) * bw;
        double y = by + (maxLat - lat) / (maxLat - minLat) * bh;
        return new double[]{x, y};
    }

    // ── Path builders ─────────────────────────────────────────────────────────

    private static String buildPathCont(List<double[]> ring) {
        if (ring.size() < 2) return "";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (double[] pt : ring) {
            double[] sc = contProject(pt[1], pt[0]);
            if (first) { sb.append(String.format(Locale.US, "M%.2f,%.2f", sc[0], sc[1])); first = false; }
            else        { sb.append(String.format(Locale.US, "L%.2f,%.2f", sc[0], sc[1])); }
        }
        return sb.append("Z").toString();
    }

    private static String buildPathInset(List<double[]> ring,
                                          double minLon, double maxLon,
                                          double minLat, double maxLat,
                                          int bx, int by, int bw, int bh) {
        if (ring.size() < 2) return "";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (double[] pt : ring) {
            double[] sc = insetProject(pt[1], pt[0], minLon, maxLon, minLat, maxLat, bx, by, bw, bh);
            if (first) { sb.append(String.format(Locale.US, "M%.2f,%.2f", sc[0], sc[1])); first = false; }
            else        { sb.append(String.format(Locale.US, "L%.2f,%.2f", sc[0], sc[1])); }
        }
        return sb.append("Z").toString();
    }

    private static boolean hasPointsInBounds(List<double[]> ring,
                                              double minLon, double maxLon,
                                              double minLat, double maxLat) {
        for (double[] pt : ring)
            if (pt[0] >= minLon && pt[0] <= maxLon && pt[1] >= minLat && pt[1] <= maxLat) return true;
        return false;
    }

    // ── Color helpers ─────────────────────────────────────────────────────────

    /**
     * State fill: blue (negative) ← white (neutral) → orange (positive), gray = no data.
     */
    static String stateColor(Double sentiment) {
        if (sentiment == null) return "#BBBBBB";
        double s = Math.max(-1.0, Math.min(1.0, sentiment));
        if (s >= 0) {
            double t = s;
            int r = 255;
            int g = (int)(255 - t * (255 - 111));
            int b = (int)(255 - t * 255);
            return String.format("#%02X%02X%02X", clamp(r), clamp(g), clamp(b));
        } else {
            double t = -s;
            int r = (int)(255 - t * (255 - 21));
            int g = (int)(255 - t * (255 - 101));
            int b = (int)(255 - t * (255 - 192));
            return String.format("#%02X%02X%02X", clamp(r), clamp(g), clamp(b));
        }
    }

    static String sentimentToColor(Double sentiment) { return stateColor(sentiment); }

    /**
     * Tweet dot: orange = positive, teal/blue = negative, white = no sentiment.
     */
    private static String tweetDotColor(Double sentiment) {
        if (sentiment == null) return "#FFFFFF";
        if (sentiment >= 0) {
            double t = Math.min(1.0, sentiment * 3);
            return String.format("#%02X%02X%02X", clamp((int)(220 + t*35)), clamp((int)(120 - t*80)), clamp((int)(30 - t*30)));
        } else {
            double t = Math.min(1.0, -sentiment * 3);
            return String.format("#%02X%02X%02X", clamp((int)(30 + t*10)), clamp((int)(130 - t*50)), clamp((int)(180 + t*60)));
        }
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static String escapeXml(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace("\"","&quot;");
    }

    // ── Legend ────────────────────────────────────────────────────────────────

    private static void appendLegend(StringBuilder sb) {
        int ly = TITLE_H + MAP_HEIGHT + LEGEND_H / 2 + 5;
        int barX = 115, barY = ly - 10, barW = 160, barH = 12;

        sb.append(String.format(
            "  <text x=\"10\" y=\"%d\" font-family=\"Arial\" font-size=\"11\" fill=\"#222\">State sentiment:</text>\n", ly));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#444\">–</text>\n", barX-12, ly));
        sb.append(String.format(
            "  <rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"url(#sentGrad)\" stroke=\"#aaa\" stroke-width=\"0.5\"/>\n",
            barX, barY, barW, barH));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#444\">+</text>\n", barX+barW+4, ly));

        int swX = barX + barW + 22;
        sb.append(String.format(
            "  <rect x=\"%d\" y=\"%d\" width=\"12\" height=\"12\" fill=\"#BBBBBB\" stroke=\"#aaa\" stroke-width=\"0.5\"/>\n", swX, barY));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#222\">= no data</text>\n", swX+16, ly));

        int dx = swX + 88;
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"11\" fill=\"#222\">Tweets:</text>\n", dx, ly));
        dx += 60;
        sb.append(String.format(Locale.US,
            "  <circle cx=\"%d\" cy=\"%d\" r=\"4\" fill=\"#1565C0\" stroke=\"#333\" stroke-width=\"0.7\"/>\n", dx, ly-4));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#222\">neg</text>\n", dx+8, ly));
        dx += 38;
        sb.append(String.format(Locale.US,
            "  <circle cx=\"%d\" cy=\"%d\" r=\"4\" fill=\"white\" stroke=\"#888\" stroke-width=\"0.9\"/>\n", dx, ly-4));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#222\">neutral</text>\n", dx+8, ly));
        dx += 58;
        sb.append(String.format(Locale.US,
            "  <circle cx=\"%d\" cy=\"%d\" r=\"4\" fill=\"#E65100\" stroke=\"#333\" stroke-width=\"0.7\"/>\n", dx, ly-4));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"%d\" font-family=\"Arial\" font-size=\"10\" fill=\"#222\">pos</text>\n", dx+8, ly));
    }
}
