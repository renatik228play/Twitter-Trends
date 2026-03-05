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

    // Problem 2: tweetSentiment - TODO
}
