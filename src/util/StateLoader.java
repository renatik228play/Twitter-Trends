package util;

import model.State;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Parses Data/states.json into a list of State objects.
 *
 * The JSON structure is:
 *   { "XX": [ polygon, ... ], ... }
 * where each polygon is a list of rings, each ring is a list of [lon, lat] pairs.
 *
 * Uses a simple hand-rolled parser to avoid requiring external JSON libraries.
 */
public class StateLoader {

    public static List<State> loadStates(String filePath) throws IOException {
        String json = new String(Files.readAllBytes(Paths.get(filePath)));
        List<State> states = new ArrayList<>();

        int pos = 0;
        pos = skipWhitespace(json, pos);
        if (json.charAt(pos) != '{') throw new IOException("Expected '{'");
        pos++;

        while (pos < json.length()) {
            pos = skipWhitespace(json, pos);
            char c = json.charAt(pos);
            if (c == '}') break;
            if (c == ',') { pos++; continue; }

            // Read state code key
            if (json.charAt(pos) != '"') throw new IOException("Expected '\"' at " + pos);
            int[] result = readString(json, pos);
            String stateCode = json.substring(pos + 1, result[0]);
            pos = result[1];

            pos = skipWhitespace(json, pos);
            if (json.charAt(pos) != ':') throw new IOException("Expected ':'");
            pos++;

            // Read the state's polygon array
            pos = skipWhitespace(json, pos);
            int[] arrEnd = new int[1];
            List<List<List<double[]>>> polygons = parseStatePolygons(json, pos, arrEnd);
            pos = arrEnd[0];

            states.add(new State(stateCode, polygons));
        }
        return states;
    }

    /**
     * Parses the top-level array for a state.
     * A state can be:
     *   [ polygon ]                   — single polygon (e.g. Colorado)
     *   [ [ polygon, ... ] ]          — single island group (e.g. Hawaii)
     *
     * The JSON nesting for a state value is always 4 levels deep:
     *   state -> [ multiPolygon -> [ polygon -> [ ring -> [ [lon,lat], ... ] ] ] ]
     *
     * We parse it generically: collect all [lon,lat] leaf arrays grouped by polygon.
     */
    private static List<List<List<double[]>>> parseStatePolygons(
            String json, int start, int[] endPos) {

        // We'll parse the raw nested arrays and collect coordinate pairs.
        // Strategy: find every pair of numbers at depth >= 4 and group by polygon.
        List<List<List<double[]>>> result = new ArrayList<>();

        // Use a depth-aware traversal
        int pos = start;
        if (json.charAt(pos) != '[') throw new RuntimeException("Expected '[' at " + pos);

        // We detect structure by looking at the depth where we find number arrays
        // Depth 0 = state level, 1 = multipolygon/polygon, 2 = polygon/ring, 3 = ring/point, 4 = coordinate
        // The simplest approach: parse recursively and collect leaves

        Object parsed = parseValue(json, pos, endPos);
        pos = endPos[0];

        // Now flatten into List<List<List<double[]>>>
        // parsed is a nested List structure; leaves are Double values
        flattenToPolygons(parsed, result);

        return result;
    }

    @SuppressWarnings("unchecked")
    private static void flattenToPolygons(Object node, List<List<List<double[]>>> result) {
        if (!(node instanceof List)) return;
        List<?> list = (List<?>) node;
        if (list.isEmpty()) return;

        // Detect if this is a coordinate pair: list of Doubles
        if (list.get(0) instanceof Double) {
            // This is a single [lon, lat] point — shouldn't appear at top level
            return;
        }

        // Check if children are coordinate pairs
        List<?> first = (List<?>) list.get(0);
        if (first.isEmpty()) return;

        if (first.get(0) instanceof Double) {
            // list is a ring (list of coordinate pairs)
            // This shouldn't be at the top state level, but handle defensively
            return;
        }

        // Check one more level down
        List<?> second = (List<?>) first.get(0);
        if (second.isEmpty()) return;

        if (second.get(0) instanceof Double) {
            // list = polygon (list of rings, each ring = list of [lon,lat])
            // Treat the whole 'list' as one polygon
            List<List<double[]>> polygon = new ArrayList<>();
            for (Object ringObj : list) {
                List<?> ring = (List<?>) ringObj;
                List<double[]> coords = new ArrayList<>();
                for (Object ptObj : ring) {
                    List<Double> pt = (List<Double>) ptObj;
                    coords.add(new double[]{pt.get(0), pt.get(1)});
                }
                polygon.add(coords);
            }
            result.add(polygon);
            return;
        }

        // Deeper nesting (e.g., Hawaii multi-polygon)
        for (Object child : list) {
            flattenToPolygons(child, result);
        }
    }

    /** Recursive JSON value parser. Returns List<Object> for arrays, Double for numbers. */
    private static Object parseValue(String json, int pos, int[] endPos) {
        pos = skipWhitespace(json, pos);
        char c = json.charAt(pos);
        if (c == '[') {
            return parseArray(json, pos, endPos);
        } else if (c == '"') {
            int[] r = readString(json, pos);
            endPos[0] = r[1];
            return json.substring(pos + 1, r[0]);
        } else if (c == '{') {
            return parseObject(json, pos, endPos);
        } else {
            // number or null/true/false
            int end = pos;
            while (end < json.length() && ",]}".indexOf(json.charAt(end)) < 0
                    && json.charAt(end) != ' ' && json.charAt(end) != '\n') {
                end++;
            }
            String token = json.substring(pos, end).trim();
            endPos[0] = end;
            try { return Double.parseDouble(token); } catch (NumberFormatException e) { return token; }
        }
    }

    private static List<Object> parseArray(String json, int pos, int[] endPos) {
        List<Object> list = new ArrayList<>();
        if (json.charAt(pos) != '[') throw new RuntimeException("Expected '['");
        pos++;
        while (pos < json.length()) {
            pos = skipWhitespace(json, pos);
            char c = json.charAt(pos);
            if (c == ']') { pos++; break; }
            if (c == ',') { pos++; continue; }
            int[] ep = new int[1];
            Object val = parseValue(json, pos, ep);
            list.add(val);
            pos = ep[0];
        }
        endPos[0] = pos;
        return list;
    }

    private static Object parseObject(String json, int pos, int[] endPos) {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++; // skip '{'
        while (pos < json.length()) {
            pos = skipWhitespace(json, pos);
            char c = json.charAt(pos);
            if (c == '}') { pos++; break; }
            if (c == ',') { pos++; continue; }
            int[] r = readString(json, pos);
            String key = json.substring(pos + 1, r[0]);
            pos = r[1];
            pos = skipWhitespace(json, pos);
            pos++; // skip ':'
            int[] ep = new int[1];
            Object val = parseValue(json, pos, ep);
            map.put(key, val);
            pos = ep[0];
        }
        endPos[0] = pos;
        return map;
    }

    /** Returns [endOfStringContent, posAfterClosingQuote] */
    private static int[] readString(String json, int pos) {
        if (json.charAt(pos) != '"') throw new RuntimeException("Expected '\"'");
        int i = pos + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\') { i += 2; continue; }
            if (c == '"') return new int[]{i, i + 1};
            i++;
        }
        throw new RuntimeException("Unterminated string");
    }

    private static int skipWhitespace(String json, int pos) {
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
        return pos;
    }
}
