package Model;

public class Voiture {
    private String name;
    // acceleration in m/s^2
    private double accel;
    // vmax in m/s
    private double vmax;

    private double speed = 0.0; // m/s
    private double position = 0.0; // m

    // Attributs NOS
    private double maxNoseCapacity; // kg
    private double currentNoseCapacity; // kg
    private double noseConsumption; // kg/s
    private double noseJerk; // m/s^3
    private double currentNoseAccel = 0.0; // m/s^2

    private boolean usingNose = false;

    public Voiture(String name, double accel, double vmax) {
        this(name, accel, vmax, 0, 0, 0);
    }

    public Voiture(String name, double accel, double vmax, double noseCap, double noseCons, double noseJerk) {
        this.name = name;
        this.accel = accel;
        this.vmax = vmax;
        this.maxNoseCapacity = noseCap;
        this.currentNoseCapacity = noseCap;
        this.noseConsumption = noseCons;
        this.noseJerk = noseJerk;
    }

    public static Voiture fromCsv(String name, String accelStr, String vmaxStr, String noseCapStr, String noseConsStr, String noseJerkStr) {
        double a = parseAccel(accelStr); // m/s^2
        double v = parseSpeed(vmaxStr);  // m/s
        
        double noseCap = Double.parseDouble(noseCapStr.replace("kg", "").trim());
        double noseCons = Double.parseDouble(noseConsStr.replace("kg/minute", "").trim()) / 60.0; // kg/s
        
        String cleanJerk = noseJerkStr.toLowerCase().replace(" ", "");
        double nj = 0;
        if (cleanJerk.endsWith("km/h/s/s")) {
            nj = Double.parseDouble(cleanJerk.replace("km/h/s/s", "")) * (1000.0 / 3600.0);
        } else {
            nj = Double.parseDouble(cleanJerk);
        }
        
        return new Voiture(name, a, v, noseCap, noseCons, nj);
    }

    private static double parseAccel(String s) {
        // support forms like "15km/h/s" => convert to m/s^2
        s = s.toLowerCase().replace(" ", "");
        if (s.endsWith("km/h/s")) {
            double val = Double.parseDouble(s.replace("km/h/s",""));
            // 1 km/h = (1000/3600) m/s, so per second => multiply by 1000/3600
            return val * (1000.0/3600.0);
        }
        // fallback assume m/s^2
        return Double.parseDouble(s);
    }

    private static double parseSpeed(String s) {
        s = s.toLowerCase().replace(" ", "");
        if (s.endsWith("km/h")) {
            double val = Double.parseDouble(s.replace("km/h",""));
            return val * 1000.0 / 3600.0;
        }
        // fallback assume m/s
        return Double.parseDouble(s);
    }

    public void accelerate(double dt) {
        if (usingNose) {
            // L'accélération normale s'ajoute par-dessus la vitesse actuelle qui peut outrepasser vmax
            speed += accel * dt;
        } else {
            // Comportement normal : la vitesse est limitée par vmax
            if (speed < vmax) {
                speed += accel * dt;
                if (speed > vmax) speed = vmax;
            }
        }
    }

    public void useNose(double dt) {
        if (speed <= 0.0) {
            releaseNose();
            return;
        }
        if (currentNoseCapacity > 0) {
            if (!usingNose) {
                usingNose = true;
                currentNoseAccel = 0.0;
            }
            currentNoseCapacity -= noseConsumption * dt;
            if (currentNoseCapacity < 0) currentNoseCapacity = 0;

            currentNoseAccel += noseJerk * dt;
            // Le NOS rajoute uniquement son accélération propre
            speed += currentNoseAccel * dt;
        } else {
            releaseNose();
        }
    }

    public void releaseNose() {
        if (usingNose) {
            usingNose = false;
            // Ne pas réinitialiser la vitesse (speed = preNosSpeed) pour conserver l'élan acquis
            currentNoseAccel = 0.0;
        }
    }

    public void updatePosition(double dt) {
        position += speed * dt;
    }

    public String getName() { return name; }
    public double getSpeed() { return speed; }
    public double getPosition() { return position; }
    public void setPosition(double p) { position = p; }
    public double getVmax() { return vmax; }
    public double getAccel() { return accel; }

    public double getMaxNoseCapacity() { return maxNoseCapacity; }
    public double getCurrentNoseCapacity() { return currentNoseCapacity; }
    public boolean isUsingNose() { return usingNose; }
}