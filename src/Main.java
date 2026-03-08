import model.State;
import model.Tweet;
import service.SentimentAnalyzer;
import service.TweetGrouper;
import util.SentimentLoader;
import util.StateLoader;
import util.TweetParser;
import visualization.MapRenderer;

import java.io.*;
import java.util.*;
import java.util.IdentityHashMap;

/**
 * Main entry point for the Twitter Trends sentiment visualization project.
 *
 * Usage:
 *   java Main <tweetFile> [outputSvgPath]
 *
 * Example:
 *   java Main Data/cali_tweets2014.txt output/cali_map.svg
 *
 * If no arguments are provided, runs demo mode on all available tweet files.
 */
public class Main {

    private static final String DATA_DIR = "Data/";
    private static final String SENTIMENTS_FILE = DATA_DIR + "sentiments.csv";
    private static final String STATES_FILE = DATA_DIR + "states.json";
    private static final String OUTPUT_DIR = "output/";

    public static void main(String[] args) throws Exception {
        System.out.println("=== Twitter Trends Sentiment Map ===\n");

        // Load shared resources
        System.out.print("Loading sentiments... ");
        Map<String, Double> sentiments = SentimentLoader.loadSentiments(SENTIMENTS_FILE);
        System.out.println(sentiments.size() + " entries loaded.");

        System.out.print("Loading states... ");
        List<State> states = StateLoader.loadStates(STATES_FILE);
        System.out.println(states.size() + " states loaded.");

        SentimentAnalyzer analyzer = new SentimentAnalyzer(sentiments);
        TweetGrouper grouper = new TweetGrouper(states, analyzer);

        // Create output directory
        new File(OUTPUT_DIR).mkdirs();

        if (args.length >= 1) {
            // Single file mode
            String tweetFile = args[0];
            String outputPath = args.length >= 2 ? args[1] : OUTPUT_DIR + "map.svg";
            processTweetFile(tweetFile, outputPath, grouper, states);
        } else {
            // Demo mode: process all tweet files in Data/
            String[] tweetFiles = {
                "cali_tweets2014.txt",
                "football_tweets2014.txt",
                "family_tweets2014.txt",
                "movie_tweets2014.txt",
                "texas_tweets2014.txt",
                "snow_tweets2014.txt",
                "shopping_tweets2014.txt",
                "high_school_tweets2014.txt",
                "weekend_tweets2014.txt"
            };
            for (String file : tweetFiles) {
                String fullPath = DATA_DIR + file;
                if (!new File(fullPath).exists()) continue;
                String term = file.replace("_tweets2014.txt", "");
                String outputPath = OUTPUT_DIR + term + "_map.svg";
                processTweetFile(fullPath, outputPath, grouper, states);
            }
        }

        System.out.println("\nDone! Open any .svg file in a browser to view the map.");
    }

    private static void processTweetFile(String tweetFile, String outputPath,
                                          TweetGrouper grouper, List<State> states) throws Exception {
        String term = new File(tweetFile).getName()
            .replace("_tweets2014.txt", "")
            .replace(".txt", "");

        System.out.printf("\n--- Processing '%s' ---\n", term);

        // Load tweets
        List<Tweet> tweets = TweetParser.parseTweetFile(tweetFile);
        System.out.printf("  Tweets loaded: %d\n", tweets.size());

        // Problem 4: Group by state
        Map<String, List<Tweet>> grouped = grouper.groupTweetsByState(tweets);
        System.out.printf("  States with tweets: %d\n", grouped.size());

        // Problem 5: Compute average sentiments
        Map<String, Double> sentimentMap = grouper.calculateAverageSentiments(grouped);
        System.out.printf("  States with sentiment data: %d\n", sentimentMap.size());

        // Print top 5 most positive / most negative states
        printTopStates(sentimentMap);

        // Problem 6: Build per-tweet sentiment map and render with dots
        Map<Tweet, Double> tweetSentiments = new IdentityHashMap<>();
        SentimentAnalyzer analyzer = grouper.getAnalyzer();
        for (Tweet t : tweets) {
            tweetSentiments.put(t, analyzer.tweetSentiment(t));
        }
        MapRenderer.renderToSVG(states, sentimentMap, tweetSentiments, tweets, outputPath, term);
    }

    private static void printTopStates(Map<String, Double> sentimentMap) {
        if (sentimentMap.isEmpty()) return;

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(sentimentMap.entrySet());
        sorted.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));

        System.out.print("  Most positive: ");
        int top = Math.min(5, sorted.size());
        for (int i = 0; i < top; i++) {
            System.out.printf("%s(%.3f) ", sorted.get(i).getKey(), sorted.get(i).getValue());
        }
        System.out.println();

        System.out.print("  Most negative: ");
        for (int i = sorted.size() - 1; i >= Math.max(0, sorted.size() - 5); i--) {
            System.out.printf("%s(%.3f) ", sorted.get(i).getKey(), sorted.get(i).getValue());
        }
        System.out.println();
    }
}
