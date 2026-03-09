package service;

import model.State;
import model.Tweet;
import java.util.*;

/**
 * Phase 2: Groups tweets by state and computes average sentiments.
 *
 * Problem 3: Find the closest state to a tweet's location
 * Problem 4: Group tweets by closest state
 * Problem 5: Calculate average sentiments per state
 */
public class TweetGrouper {

    private final List<State> states;
    private final SentimentAnalyzer analyzer;

    public TweetGrouper(List<State> states, SentimentAnalyzer analyzer) {
        this.states = states;
        this.analyzer = analyzer;
    }

    public SentimentAnalyzer getAnalyzer() { return analyzer; }

    /**
     * Problem 3: Returns the two-letter postal code of the state whose
     * geographic center is closest to the tweet's location.
     *
     * Uses Euclidean distance on (lat, lon) as an approximation.
     */
    public String closestState(Tweet tweet) {
        double minDist = Double.MAX_VALUE;
        String closest = null;

        for (State state : states) {
            double dLat = tweet.getLatitude() - state.getCenterLat();
            double dLon = tweet.getLongitude() - state.getCenterLon();
            double dist = dLat * dLat + dLon * dLon; // squared distance is sufficient for comparison
            if (dist < minDist) {
                minDist = dist;
                closest = state.getPostalCode();
            }
        }
        return closest;
    }

    /**
     * Problem 4: Groups a list of tweets by their closest state.
     * Returns a Map<stateCode, List<Tweet>>.
     */
    public Map<String, List<Tweet>> groupTweetsByState(List<Tweet> tweets) {
        Map<String, List<Tweet>> grouped = new HashMap<>();
        for (Tweet tweet : tweets) {
            String stateCode = closestState(tweet);
            grouped.computeIfAbsent(stateCode, k -> new ArrayList<>()).add(tweet);
        }
        return grouped;
    }

    /**
     * Problem 5: Calculates average sentiment per state.
     * States with no tweets that carry sentiment are excluded from the result.
     * Returns Map<stateCode, averageSentiment>.
     */
    public Map<String, Double> calculateAverageSentiments(Map<String, List<Tweet>> grouped) {
        Map<String, Double> averages = new HashMap<>();

        for (Map.Entry<String, List<Tweet>> entry : grouped.entrySet()) {
            String stateCode = entry.getKey();
            List<Tweet> tweets = entry.getValue();

            double total = 0.0;
            int count = 0;
            for (Tweet tweet : tweets) {
                Double sentiment = analyzer.tweetSentiment(tweet);
                if (sentiment != null) {
                    total += sentiment;
                    count++;
                }
            }

            // Only include state if at least one tweet had a sentiment score
            if (count > 0) {
                averages.put(stateCode, total / count);
            }
        }
        return averages;
    }
}

