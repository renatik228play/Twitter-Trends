import model.Tweet;
import service.SentimentAnalyzer;
import util.SentimentLoader;
import util.TweetParser;

import java.util.*;

public class Main {

    private static final String DATA_DIR        = "Data/";
    private static final String SENTIMENTS_FILE = DATA_DIR + "sentiments.csv";

    public static void main(String[] args) throws Exception {
        // Load sentiments
        Map<String, Double> sentiments = SentimentLoader.loadSentiments(SENTIMENTS_FILE);
        System.out.println("Sentiments loaded: " + sentiments.size());

        SentimentAnalyzer analyzer = new SentimentAnalyzer(sentiments);

        // Quick test - Phase 1
        List<Tweet> tweets = TweetParser.parseTweetFile(DATA_DIR + "cali_tweets2014.txt");
        System.out.println("Tweets loaded: " + tweets.size());

        // Test extractWords
        Tweet first = tweets.get(0);
        System.out.println("First tweet: " + first.getText());
        System.out.println("Words: " + analyzer.extractWords(first.getText()));

        // Test tweetSentiment on first 5 tweets
        for (int i = 0; i < 5; i++) {
            Double s = analyzer.tweetSentiment(tweets.get(i));
            System.out.println("Sentiment[" + i + "]: " + s);
        }
    }
}
