package util;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Loads word sentiment scores from Data/sentiments.csv.
 * Format: word,score  (e.g.  abandon,-0.375)
 */
public class SentimentLoader {

    public static Map<String, Double> loadSentiments(String filePath) throws IOException {
        Map<String, Double> sentiments = new HashMap<>();
        List<String> lines = Files.readAllLines(Paths.get(filePath));

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            int lastComma = line.lastIndexOf(',');
            if (lastComma < 0) continue;
            String word  = line.substring(0, lastComma).trim().toLowerCase();
            String score = line.substring(lastComma + 1).trim();
            try {
                sentiments.put(word, Double.parseDouble(score));
            } catch (NumberFormatException e) {
                // skip header or malformed line
            }
        }
        return sentiments;
    }
}
