package model;

public class Tweet {
    private final double latitude;
    private final double longitude;
    private final String dateTime;
    private final String text;

    public Tweet(double latitude, double longitude, String dateTime, String text) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.dateTime = dateTime;
        this.text = text;
    }

    public double getLatitude()  { return latitude; }
    public double getLongitude() { return longitude; }
    public String getDateTime()  { return dateTime; }
    public String getText()      { return text; }

    @Override
    public String toString() {
        return String.format("[%.6f, %.6f] %s  %s", latitude, longitude, dateTime, text);
    }
}
