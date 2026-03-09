# Twitter Trends - Project 2

Visualization of Twitter sentiment across US states.

## How to run

```bash
mkdir bin
javac -d bin -sourcepath src src/Main.java
java -cp bin Main Data/cali_tweets2014.txt output/cali_map.svg
```

## Demo mode (all tweet files)
```bash
java -cp bin Main
```

Open any `.svg` file in a browser to view the map.

## Project structure
- `src/model/`        — Tweet, State
- `src/service/`      — SentimentAnalyzer, TweetGrouper
- `src/util/`         — TweetParser, SentimentLoader, StateLoader
- `src/visualization/`— MapRenderer
- `Data/`             — tweet files + sentiments.csv + states.json
