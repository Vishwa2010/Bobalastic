import java.awt.geom.Path2D;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.zip.GZIPInputStream;

/**
 * Reads one Mapbox Vector Tile: layers of points, lines and areas, each with its tags.
 * The file is in Google's protocol buffer format, a list of numbered fields.
 */
public class VectorData {
    /** One thing on the map. */
    public static class Feature {
        private HashMap<String, Object> tags = new HashMap<String, Object>();
        private int type;                        // 1 point, 2 line, 3 area
        private Path2D path = new Path2D.Float(Path2D.WIND_NON_ZERO);
        private double[] points;                 // x, y, x, y ... in the order drawn

        public int getType() { return type; }
        public Path2D getPath() { return path; }
        public double[] getPoints() { return points; }
        public String text(String key) { return tags.containsKey(key) ? String.valueOf(tags.get(key)) : ""; }

        public double number(String key, double fallback) {
            Object value = tags.get(key);
            return value instanceof Number ? ((Number) value).doubleValue() : fallback;
        }
    }

    private HashMap<String, ArrayList<Feature>> layers = new HashMap<String, ArrayList<Feature>>();
    private double extent = 4096;

    private byte[] data;
    private int at;

    public VectorData(byte[] bytes) throws IOException {
        if (bytes.length > 2 && bytes[0] == 0x1f && bytes[1] == (byte) 0x8b) {
            bytes = new GZIPInputStream(new ByteArrayInputStream(bytes)).readAllBytes();
        }
        data = bytes;
        while (at < data.length) {
            long key = varint();
            if (key >> 3 == 3) readLayer(end());
            else skip(key);
        }
    }

    public double getExtent() { return extent; }

    public ArrayList<Feature> layer(String name) {
        ArrayList<Feature> found = layers.get(name);
        return found == null ? new ArrayList<Feature>() : found;
    }

    private long varint() {
        long value = 0;
        for (int shift = 0; ; shift += 7) {
            byte next = data[at++];
            value |= (long) (next & 0x7f) << shift;
            if (next >= 0) return value;
        }
    }

    /** Reads a length and gives back where that block stops. */
    private int end() {
        int length = (int) varint();
        return at + length;
    }

    private void skip(long key) {
        int wire = (int) (key & 7);
        if (wire == 0) varint();
        else if (wire == 1) at += 8;
        else if (wire == 2) at = end();
        else at += 4;
    }

    private String string() {
        int stop = end();
        String text = new String(data, at, stop - at, java.nio.charset.StandardCharsets.UTF_8);
        at = stop;
        return text;
    }

    private void readLayer(int stop) {
        String name = "";
        ArrayList<String> keys = new ArrayList<String>();
        ArrayList<Object> values = new ArrayList<Object>();
        ArrayList<int[]> features = new ArrayList<int[]>();      // read after the keys are known
        while (at < stop) {
            long key = varint();
            int field = (int) (key >> 3);
            if (field == 1) name = string();
            else if (field == 2) {
                int end = end();
                features.add(new int[]{at, end});
                at = end;
            } else if (field == 3) keys.add(string());
            else if (field == 4) values.add(readValue(end()));
            else if (field == 5) extent = varint();
            else skip(key);
        }
        ArrayList<Feature> list = new ArrayList<Feature>();
        for (int[] span : features) {
            at = span[0];
            list.add(readFeature(span[1], keys, values));
        }
        layers.put(name, list);
        at = stop;
    }

    private Object readValue(int stop) {
        Object value = "";
        while (at < stop) {
            long key = varint();
            int field = (int) (key >> 3);
            if (field == 1) value = string();
            else if (field == 2 || field == 3) {
                int size = field == 2 ? 4 : 8;
                long bits = 0;
                for (int i = 0; i < size; i++) bits |= (data[at++] & 0xffL) << (8 * i);
                value = field == 2 ? (double) Float.intBitsToFloat((int) bits) : Double.longBitsToDouble(bits);
            } else if (field == 4 || field == 5) value = varint();
            else if (field == 6) value = unzig(varint());
            else if (field == 7) value = varint() != 0;
            else skip(key);
        }
        return value;
    }

    private static long unzig(long n) {
        return (n >>> 1) ^ -(n & 1);
    }

    private Feature readFeature(int stop, ArrayList<String> keys, ArrayList<Object> values) {
        Feature feature = new Feature();
        ArrayList<Double> points = new ArrayList<Double>();
        while (at < stop) {
            long key = varint();
            int field = (int) (key >> 3);
            if (field == 2) {
                int end = end();
                while (at < end) feature.tags.put(keys.get((int) varint()), values.get((int) varint()));
            } else if (field == 3) {
                feature.type = (int) varint();
            } else if (field == 4) {
                int end = end();
                long x = 0, y = 0;
                while (at < end) {
                    long command = varint();
                    int id = (int) (command & 7);
                    if (id == 7) {
                        feature.path.closePath();
                        continue;
                    }
                    for (long i = command >> 3; i > 0; i--) {
                        x += unzig(varint());
                        y += unzig(varint());
                        if (id == 1) feature.path.moveTo(x, y);
                        else feature.path.lineTo(x, y);
                        points.add((double) x);
                        points.add((double) y);
                    }
                }
            } else skip(key);
        }
        feature.points = new double[points.size()];
        for (int i = 0; i < points.size(); i++) feature.points[i] = points.get(i);
        return feature;
    }
}
