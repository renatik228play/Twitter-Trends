package model;

import java.util.List;

public class State {
    private final String postalCode;
    private final List<List<List<double[]>>> polygons;
    private double centerLat;
    private double centerLon;

    public State(String postalCode, List<List<List<double[]>>> polygons) {
        this.postalCode = postalCode;
        this.polygons = polygons;
        computeCenter();
    }

    /** Computes geographic center by averaging all polygon vertices. */
    private void computeCenter() {
        double sumLat = 0, sumLon = 0;
        int count = 0;
        for (List<List<double[]>> polygon : polygons) {
            for (List<double[]> ring : polygon) {
                for (double[] point : ring) {
                    sumLon += point[0];
                    sumLat += point[1];
                    count++;
                }
            }
        }
        if (count > 0) {
            centerLat = sumLat / count;
            centerLon = sumLon / count;
        }
    }

    public String getPostalCode()                   { return postalCode; }
    public List<List<List<double[]>>> getPolygons() { return polygons; }
    public double getCenterLat()                    { return centerLat; }
    public double getCenterLon()                    { return centerLon; }

    @Override
    public String toString() {
        return String.format("State{%s, center=(%.4f, %.4f)}", postalCode, centerLat, centerLon);
    }
}
