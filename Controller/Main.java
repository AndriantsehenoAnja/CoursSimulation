package Controller;

import Model.TableauBord;
import Model.Voiture;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import javax.swing.*;

public class Main {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeLater(() -> {
            try {
                new Main().createAndShow();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private JFrame frame;
    private JLabel positionLabel = new JLabel("Position: 0.0 m");
    private JLabel speedLabel = new JLabel("Vitesse: 0.0 m/s");
    private JLabel chronoLabel = new JLabel("chrono : 00:00:00");
    private JTable table;
    private JComboBox<String> carCombo;
    private Map<String, Voiture> cars = new LinkedHashMap<>();
    private TableauBord board = new TableauBord();
    private boolean accelerating = false;
    private boolean usingNose = false;
    private double routeLength = 100.0; // m
    private javax.swing.Timer simTimer;
    private long lastTime;

    private JPanel centerPanel;
    private AnimationPanel animPanel;
    private DashboardPanel dashboardPanel;
    private JProgressBar noseProgressBar;

    private class DashboardPanel extends JPanel {
        public DashboardPanel() {
            setPreferredSize(new Dimension(800, 200));
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            String sel = (String) carCombo.getSelectedItem();
            double speed = 0.0;
            double vmax = 1.0;
            if (sel != null && cars.containsKey(sel)) {
                Voiture v = cars.get(sel);
                speed = v.getSpeed() * 3.6; // en km/h
                vmax = v.getVmax() * 3.6;
            }

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h - 20;
            int r = Math.min(w / 2, h - 30) - 10;
            
            // Dessiner le fond du compteur (cadran)
            g2.setColor(Color.DARK_GRAY);
            g2.fillArc(cx - r, cy - r, r * 2, r * 2, 0, 180);
            
            // Graduations
            g2.setColor(Color.WHITE);
            for (int i = 0; i <= 10; i++) {
                double angleGrad = Math.PI - (i / 10.0) * Math.PI;
                int x1 = (int) (cx + (r - 10) * Math.cos(angleGrad));
                int y1 = (int) (cy - (r - 10) * Math.sin(angleGrad));
                int x2 = (int) (cx + r * Math.cos(angleGrad));
                int y2 = (int) (cy - r * Math.sin(angleGrad));
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(x1, y1, x2, y2);
            }

            // Aiguille
            double ratio = Math.max(0.0, Math.min(1.0, speed / (vmax > 0 ? vmax : 1)));
            double angle = Math.PI - (ratio * Math.PI); 
            g2.setColor(Color.RED);
            g2.setStroke(new BasicStroke(3f));
            int nx = (int)(cx + (r - 15) * Math.cos(angle));
            int ny = (int)(cy - (r - 15) * Math.sin(angle));
            g2.drawLine(cx, cy, nx, ny);
            
            // Centre de l'aiguille
            g2.fillOval(cx - 5, cy - 5, 10, 10);

            // Texte vitesse
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            String txt = String.format("%.0f km/h", speed);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, cx - fm.stringWidth(txt) / 2, cy + 15);
        }
    }

    private class AnimationPanel extends JPanel {
        public AnimationPanel() {
            setPreferredSize(new Dimension(800, 200));
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int h = getHeight();
            int w = getWidth();

            // Dessiner la route
            g.setColor(Color.DARK_GRAY);
            int roadHeight = 40;
            int roadY = h / 2 - roadHeight / 2;
            g.fillRect(10, roadY, w - 20, roadHeight);

            // Lignes de la route
            g.setColor(Color.WHITE);
            for (int x = 10; x < w - 20; x += 30) {
                g.fillRect(x, h / 2 - 2, 15, 4);
            }

            // Voiture
            String sel = (String) carCombo.getSelectedItem();
            if (sel != null && cars.containsKey(sel)) {
                Voiture v = cars.get(sel);
                double progress = Math.min(1.0, Math.max(0.0, v.getPosition() / (routeLength > 0 ? routeLength : 1)));
                
                g.setColor(Color.RED);
                int carW = 30;
                int carH = 20;
                int carX = 10 + (int)(progress * (w - 20 - carW));
                int carY = h / 2 - carH / 2;
                g.fillRect(carX, carY, carW, carH);
            }
        }
    }

    private void createAndShow() throws Exception {
        loadCarsFromCsv("data/data.csv");

        frame = new JFrame("Simulation voiture");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        JPanel top = new JPanel(new FlowLayout());
        top.add(new JLabel("Longueur route (m):"));
        JTextField routeField = new JTextField("100", 6);
        // routeField.setFocusable(false);
        top.add(routeField);

        top.add(new JLabel("Voiture:"));
        carCombo = new JComboBox<>(cars.keySet().toArray(new String[0]));
        carCombo.setFocusable(false);
        top.add(carCombo);

        top.add(new JLabel("Départ chrono:"));
        JTextField chronoStartField = new JTextField("00:00:00", 6);
        // chronoStartField.setFocusable(false);
        top.add(chronoStartField);

        JButton startChrono = new JButton("Start chrono");
        startChrono.setFocusable(false);
        JButton stopChrono = new JButton("Stop chrono");
        stopChrono.setFocusable(false);
        top.add(startChrono);
        top.add(stopChrono);

        frame.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(3,1));
        center.add(positionLabel);
        center.add(speedLabel);
        center.add(chronoLabel);

        centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(center, BorderLayout.NORTH);
        
        noseProgressBar = new JProgressBar(0, 100);
        noseProgressBar.setStringPainted(true);
        noseProgressBar.setString("NOS: 0%");
        centerPanel.add(noseProgressBar, BorderLayout.SOUTH);

        JPanel graphicsPanel = new JPanel(new BorderLayout());
        
        animPanel = new AnimationPanel();
        graphicsPanel.add(animPanel, BorderLayout.CENTER);

        dashboardPanel = new DashboardPanel();
        graphicsPanel.add(dashboardPanel, BorderLayout.SOUTH);

        centerPanel.add(graphicsPanel, BorderLayout.CENTER);
        
        frame.add(centerPanel, BorderLayout.CENTER);

        JLabel controlsLabel = new JLabel("Contrôles : [ESPACE] pour accélérer | [N] pour NOS", SwingConstants.CENTER);
        controlsLabel.setFont(new Font("Arial", Font.BOLD, 14));
        controlsLabel.setPreferredSize(new Dimension(800, 40));
        frame.add(controlsLabel, BorderLayout.SOUTH);

        // listeners
        startChrono.addActionListener(e -> {
            board.setElapsedFromString(chronoStartField.getText());
            board.startChrono();
        });
        stopChrono.addActionListener(e -> board.stopChrono());

        InputMap im = frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = frame.getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke("pressed SPACE"), "accelDown");
        im.put(KeyStroke.getKeyStroke("released SPACE"), "accelUp");
        im.put(KeyStroke.getKeyStroke("pressed N"), "noseDown");
        im.put(KeyStroke.getKeyStroke("released N"), "noseUp");

        am.put("accelDown", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                accelerating = true;
            }
        });
        am.put("accelUp", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                accelerating = false;
            }
        });
        am.put("noseDown", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                usingNose = true;
            }
        });
        am.put("noseUp", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                usingNose = false;
                Voiture v = cars.get((String) carCombo.getSelectedItem());
                if (v != null) v.releaseNose();
            }
        });

        routeField.addActionListener(e -> {
            try {
                double val = Double.parseDouble(routeField.getText());
                if (val <= 0) {
                    JOptionPane.showMessageDialog(frame, "La longueur doit être supérieure à 0.", "Erreur", JOptionPane.ERROR_MESSAGE);
                    routeField.setText(String.valueOf(routeLength));
                } else {
                    routeLength = val;
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Veuillez entrer un nombre valide.", "Erreur", JOptionPane.ERROR_MESSAGE);
                routeField.setText(String.valueOf(routeLength));
            }
        });

        // simulation timer ~50ms
        simTimer = new javax.swing.Timer(50, e -> tick());
        lastTime = System.nanoTime();
        simTimer.start();

        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastTime) / 1_000_000_000.0;
        lastTime = now;

        // update chrono
        board.updateChrono(dt);

        // get selected voiture
        String sel = (String) carCombo.getSelectedItem();
        Voiture v = cars.get(sel);
        if (v == null) return;

        // apply acceleration if holding and not at vmax
        if (accelerating) {
            v.accelerate(dt);
        }
        if (usingNose) {
            v.useNose(dt);
        }

        // update position
        v.updatePosition(dt);

        // update nose bar
        int nosePercent = v.getMaxNoseCapacity() > 0 
            ? (int)((v.getCurrentNoseCapacity() / v.getMaxNoseCapacity()) * 100) 
            : 0;
        int usedPercent = 100 - nosePercent;
        noseProgressBar.setValue(nosePercent);
        noseProgressBar.setString(String.format("NOS: %.2f kg / %.2f kg (-%d%%)", v.getCurrentNoseCapacity(), v.getMaxNoseCapacity(), usedPercent));

        // clamp at route length
        if (v.getPosition() >= routeLength) {
            v.setPosition(routeLength);
            // stop chrono automatically when finished
            board.stopChrono();
            accelerating = false;
        }

        // update labels
        positionLabel.setText(String.format("Position: %.2f m / %.2f m", v.getPosition(), routeLength));
        speedLabel.setText(String.format("Vitesse: %.2f m/s (%.2f km/h)", v.getSpeed(), v.getSpeed()*3.6));
        chronoLabel.setText(board.getChronoString());
        
        if (animPanel != null) {
            animPanel.repaint();
        }
        if (dashboardPanel != null) {
            dashboardPanel.repaint();
        }
    }

    private void loadCarsFromCsv(String path) throws Exception {
        // simple CSV parser, ignore header and lines starting with //
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            String line = r.readLine(); // header or first line
            if (line == null) return;
            // if header is comment, skip until header
            if (line.trim().startsWith("//")) line = r.readLine();
            // assume header now; read next
            line = r.readLine();
            while (line != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("//")) {
                    String[] parts = line.split(",");
                    if (parts.length >= 6) {
                        String name = parts[0].trim();
                        String accelStr = parts[1].trim();
                        String vmaxStr = parts[2].trim();
                        String noseCap = parts[3].trim();
                        String noseCons = parts[4].trim();
                        String noseJerk = parts[5].trim();
                        Voiture v = Voiture.fromCsv(name, accelStr, vmaxStr, noseCap, noseCons, noseJerk);
                        cars.put(name, v);
                    }
                }
                line = r.readLine();
            }
        }
    }
}