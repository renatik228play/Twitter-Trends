package util;

import model.Tweet;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Parses tweet files into Tweet objects.
 * Format per line: [lat, lon]  _  YYYY-MM-DD HH:MM:SS  text
 */
public class TweetParser {

    private static final Pattern LINE_PATTERN = Pattern.compile(
        "\\[([\\-\\d.]+),\\s*([\\-\\d.]+)\\]\\s+_\\s+(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})\\s+(.*)"
    );

    public static List<Tweet> parseTweetFile(String filePath) throws IOException {
        List<Tweet> tweets = new ArrayList<>();
        List<String> lines = Files.readAllLines(Paths.get(filePath));

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            // TODO: handle malformed lines more gracefully
            Matcher m = LINE_PATTERN.matcher(line);
            if (m.matches()) {
                try {
                    double lat = Double.parseDouble(m.group(1));
                    double lon = Double.parseDouble(m.group(2));
                    String dateTime = m.group(3);
                    String text = m.group(4);
                    tweets.add(new Tweet(lat, lon, dateTime, text));
                } catch (NumberFormatException e) {
                    // skip malformed line
                }
            }
        }
        return tweets;
    }
}
