package service;

import model.Tweet;
import java.util.*;
import java.util.regex.*;

/**
 * Phase 1: Sentiment analysis of tweets.
 */
public class SentimentAnalyzer {

    private final Map<String, Double> sentiments;

    public SentimentAnalyzer(Map<String, Double> sentiments) {
        this.sentiments = sentiments;
    }

    /**
     * Problem 1: Extracts all words from text.
     * A word is any consecutive substring of only letters.
     */
    public List<String> extractWords(String text) {
        List<String> words = new ArrayList<>();
        Matcher m = Pattern.compile("[a-zA-Z]+").matcher(text);
        while (m.find()) {
            words.add(m.group().toLowerCase());
        }
        return words;
    }

    /**
     * Problem 2: Returns average sentiment of sentiment-carrying words,
     * or null if no words in the tweet carry a sentiment weight.
     */
    public Double tweetSentiment(Tweet tweet) {
        List<String> words = extractWords(tweet.getText());
        double total = 0.0;
        int count = 0;
        for (String word : words) {
            if (sentiments.containsKey(word)) {
                total += sentiments.get(word);
                count++;
            }
        }
        return count > 0 ? total / count : null;
    }
}

