package model;

import java.util.List;

public class State {
    private final String postalCode;
    // list of polygons; each polygon is a list of rings; each ring is a list of [lon, lat] points
    private final List<List<List<double[]>>> polygons;

    public State(String postalCode, List<List<List<double[]>>> polygons) {
        this.postalCode = postalCode;
        this.polygons = polygons;
    }

    public String getPostalCode()                        { return postalCode; }
    public List<List<List<double[]>>> getPolygons()      { return polygons; }

    // TODO: add geographic center computation

    @Override
    public String toString() {
        return "State{" + postalCode + "}";
    }
}
