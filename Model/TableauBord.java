// ...existing code...
package Model;

public class TableauBord {
    private boolean running = false;
    private double elapsed = 0.0; // seconds

    public void startChrono() {
        running = true;
    }

    public void stopChrono() {
        running = false;
    }

    public void resetChrono() {
        elapsed = 0.0;
    }

    public void setElapsed(double e) {
        this.elapsed = e;
    }

    public void setElapsedFromString(String timeStr) {
        try {
            String[] parts = timeStr.split(":");
            if (parts.length == 3) {
                int h = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]);
                int s = Integer.parseInt(parts[2]);
                elapsed = h * 3600 + m * 60 + s;
            } else if (parts.length == 1) {
                elapsed = Double.parseDouble(parts[0]);
            }
        } catch (Exception ex) {
            // keep previous elapsed if invalid
        }
    }

    public void updateChrono(double dt) {
        if (running) elapsed += dt;
    }

    public String getChronoString() {
        int total = (int) Math.floor(elapsed);
        int hh = total / 3600;
        int mm = (total % 3600) / 60;
        int ss = total % 60;
        return String.format("chrono : %02d:%02d:%02d", hh, mm, ss);
    }
}