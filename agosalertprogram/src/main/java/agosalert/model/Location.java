package agosalert.model;

/** A named place with coordinates. Change HULONG_DUHAT here to re-point the whole app. */
public class Location {

    /** Brgy. Hulong Duhat, Malabon City. Adjust lat/lon here if you want a more exact pin. */
    public static final Location HULONG_DUHAT =
            new Location("Brgy. Hulong Duhat", "Malabon City", "PH", 14.6686, 120.9573);

    private final String name;
    private final String city;
    private final String country;
    private final double latitude;
    private final double longitude;

    public Location(String name, String city, String country, double latitude, double longitude) {
        this.name = name;
        this.city = city;
        this.country = country;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getName() { return name; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    public String getDisplayName() { return name + ", " + city + ", " + country; }

    @Override
    public String toString() { return getDisplayName(); }
}
