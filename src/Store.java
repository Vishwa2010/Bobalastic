import java.awt.Color;
/** One Bobablastic location. */
public class Store {
    private String number, name, street, city, state, zip, phone;
    private double latitude, longitude;

    public Store(String[] parts, int index) {
        number = parts[0];
        name = parts[1];
        street = parts[2];
        city = parts[3];
        state = parts[4];
        zip = parts[5];
        latitude = Double.parseDouble(parts[6]);
        longitude = Double.parseDouble(parts[7]);
        // made-up number: 555-0100 to 555-0199 are reserved for fiction, so it can't ring anyone
        phone = String.format("(%s) 555-01%02d", regionInfo()[1], index);
    }

    public String getNumber() { return number; }
    public String getName() { return name; }
    public String getStreet() { return street; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    /** State name, phone area code and the color used for this part of the country. */
    private String[] regionInfo() {
        String[][] regions = {{"OR", "503", "Oregon", "2F6B4F"}, {"WA", "360", "Washington", "17727E"},
                {"CA", "951", "California", "C2591B"}, {"NV", "702", "Nevada", "6D43B5"},
                {"AZ", "602", "Arizona", "A8492F"}, {"TX", "512", "Texas", "1F4E96"},
                {"MO", "417", "Missouri", "4A5A8A"}, {"FL", "863", "Florida", "C2416B"}};
        for (String[] region : regions) {
            if (region[0].equals(state)) return region;
        }
        return new String[]{state, "800", state, "101014"};
    }

    public String getPhone() { return phone; }
    public String getRegion() { return regionInfo()[2]; }
    public Color getAccent() { return new Color(Integer.parseInt(regionInfo()[3], 16)); }

    public String getTitle() {
        return "#" + number + " " + name;
    }

    public String getCityLine() {
        return city + ", " + state + " " + zip;
    }

    /** A maps search for this store, for opening in the web browser. */
    public String directionsUrl() {
        String address = street + ", " + getCityLine();
        return "https://www.google.com/maps/search/?api=1&query=" + address.replace(" ", "+").replace(",", "%2C");
    }
}
