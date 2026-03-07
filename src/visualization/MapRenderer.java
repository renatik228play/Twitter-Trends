package visualization;

import model.State;
import java.io.*;
import java.util.*;

/**
 * Problem 6: Renders a US map as an SVG file.
 */
public class MapRenderer {

    private static final double CONT_MIN_LON = -124.8;
    private static final double CONT_MAX_LON =  -66.9;
    private static final double CONT_MIN_LAT =   24.4;
    private static final double CONT_MAX_LAT =   49.4;

    private static final int WIDTH      = 960;
    private static final int MAP_HEIGHT = 540;
    private static final int TITLE_H    = 30;
    private static final int TOTAL_H    = TITLE_H + MAP_HEIGHT + 28;

    private static final Set<String> SKIP = new HashSet<>(Arrays.asList("AK", "HI", "PR"));

    public static void renderToSVG(List<State> states,
                                   Map<String, Double> sentimentMap,
                                   String outputPath,
                                   String term) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append(String.format(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\">\n",
            WIDTH, TOTAL_H));
        sb.append(String.format(
            "  <rect width=\"%d\" height=\"%d\" fill=\"white\"/>\n", WIDTH, TOTAL_H));
        sb.append(String.format(
            "  <text x=\"%d\" y=\"21\" text-anchor=\"middle\" " +
            "font-family=\"Arial\" font-size=\"15\" font-weight=\"bold\" fill=\"#111\">" +
            "Twitter Sentiment: \"%s\"</text>\n", WIDTH / 2, term));

        // Draw state outlines (gray fill for now)
        for (State state : states) {
            if (SKIP.contains(state.getPostalCode())) continue;
            for (List<List<double[]>> polygon : state.getPolygons()) {
                for (List<double[]> ring : polygon) {
                    String path = buildPath(ring);
                    if (path.isEmpty()) continue;
                    sb.append(String.format(
                        "  <path d=\"%s\" fill=\"#CCCCCC\" stroke=\"#666\" stroke-width=\"0.7\"/>\n", path));
                }
            }
        }

        sb.append("</svg>\n");
        new File(outputPath).getParentFile().mkdirs();
        try (PrintWriter pw = new PrintWriter(new FileWriter(outputPath))) { pw.print(sb); }
        System.out.println("Map saved: " + outputPath);
    }

    private static String buildPath(List<double[]> ring) {
        if (ring.size() < 2) return "";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (double[] pt : ring) {
            double x = (pt[0] - CONT_MIN_LON) / (CONT_MAX_LON - CONT_MIN_LON) * WIDTH;
            double y = TITLE_H + (CONT_MAX_LAT - pt[1]) / (CONT_MAX_LAT - CONT_MIN_LAT) * MAP_HEIGHT;
            if (first) { sb.append(String.format(Locale.US, "M%.2f,%.2f", x, y)); first = false; }
            else        { sb.append(String.format(Locale.US, "L%.2f,%.2f", x, y)); }
        }
        return sb.append("Z").toString();
    }
}
