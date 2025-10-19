import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.prefs.Preferences;

public class HDMonitor {

	private static String diskPath = "C:\\";
    private static int autoRefreshInterval; // minuti
    private static double warningThreshold; // percentuale
    private static boolean thresholdInMB;
    private static final double CRITICAL_THRESHOLD = 5; // percentuale critica

    private static Preferences prefs;

    public static void main(String[] args) {
        // Carica preferenze
        prefs = Preferences.userRoot().node("HDMonitor");
        autoRefreshInterval = prefs.getInt("autoRefreshInterval", 1);
        warningThreshold = prefs.getDouble("warningThreshold", 90);
        thresholdInMB = prefs.getBoolean("thresholdInMB", false);

        // Avvia monitoraggio in background
        startMonitoring();

        // Crea tray icon
        SwingUtilities.invokeLater(() -> createTrayIcon());
    }

    private static void startMonitoring() {
        Thread monitorThread = new Thread(() -> {
            while (true) {
                checkDiskSpace(diskPath);
                try {
                    Thread.sleep(autoRefreshInterval * 60 * 1000); // minuti in ms
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        monitorThread.setDaemon(true);
        monitorThread.start();
    }

    private static void checkDiskSpace(String diskPath) {
        File disk = new File(diskPath);
        long total = disk.getTotalSpace();
        long used = total - disk.getFreeSpace();

        double thresholdBytes;
        long usedVal;

        if (thresholdInMB) {
            thresholdBytes = warningThreshold * 1024 * 1024;
            usedVal = used;
        } else {
            thresholdBytes = total * warningThreshold / 100.0;
            usedVal = used;
        }

        boolean isCritical = !thresholdInMB && ((total - used) * 100.0 / total) <= CRITICAL_THRESHOLD;

        if (usedVal >= thresholdBytes) {
            showTrayNotification("Spazio insufficiente su disco " + diskPath + "!");
            Toolkit.getDefaultToolkit().beep();

            if (isCritical) {
                // Popup urgente
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(null,
                            "Spazio critico su disco " + diskPath + "!",
                            "HDMonitor - Attenzione Critica",
                            JOptionPane.WARNING_MESSAGE);
                });
            }
        }
    }

    private static void showTrayNotification(String message) {
        if (SystemTray.isSupported()) {
            SystemTray tray = SystemTray.getSystemTray();
            TrayIcon[] icons = tray.getTrayIcons();
            if (icons.length > 0) {
                icons[0].displayMessage("HDMonitor", message, TrayIcon.MessageType.WARNING);
            }
        }
    }

    private static void createTrayIcon() {
        if (!SystemTray.isSupported()) {
            System.out.println("SystemTray non supportato!");
            return;
        }

        PopupMenu popup = new PopupMenu();

        MenuItem settingsItem = new MenuItem("Impostazioni");
        settingsItem.addActionListener(e -> showSettingsWindow());
        popup.add(settingsItem);

        MenuItem exitItem = new MenuItem("Esci");
        exitItem.addActionListener(e -> System.exit(0));
        popup.add(exitItem);

        TrayIcon trayIcon = new TrayIcon(createTrayIconImage(), "HDMonitor", popup);
        trayIcon.setImageAutoSize(true);

        try {
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            e.printStackTrace();
        }
    }

    private static Image createTrayIconImage() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();

        // Sfondo blu
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 64, 64);

        // Lettere HDM bianche
        g.setFont(new Font("Arial", Font.BOLD, 28));
        g.setColor(Color.WHITE);
        g.drawString("HDM", 5, 45);

        g.dispose();
        return image;
    }

    private static void showSettingsWindow() {
        JFrame frame = new JFrame("Impostazioni");
        frame.setSize(300, 200);
        frame.setLayout(new GridLayout(4, 2));
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        

        JLabel labelInterval = new JLabel("  Frequenza (minuti):");
        JTextField fieldInterval = new JTextField(String.valueOf(autoRefreshInterval));

        JLabel labelThreshold = new JLabel("  Valore soglia in %:");
        JTextField fieldThreshold = new JTextField(String.valueOf(warningThreshold));

        JCheckBox checkMB = new JCheckBox("Usa MB invece di %", thresholdInMB);

        JButton btnSave = new JButton("Save");
        JButton btnCancel = new JButton("Cancel");

        frame.add(labelInterval);
        frame.add(fieldInterval);
        frame.add(labelThreshold);
        frame.add(fieldThreshold);
        frame.add(checkMB);
        frame.add(new JLabel());
        frame.add(btnSave);
        frame.add(btnCancel);

        btnSave.addActionListener(e -> {
            try {
                autoRefreshInterval = Integer.parseInt(fieldInterval.getText());
                warningThreshold = Double.parseDouble(fieldThreshold.getText());
                thresholdInMB = checkMB.isSelected();

                prefs.putInt("autoRefreshInterval", autoRefreshInterval);
                prefs.putDouble("warningThreshold", warningThreshold);
                prefs.putBoolean("thresholdInMB", thresholdInMB);

                JOptionPane.showMessageDialog(frame, "Impostazioni salvate!");
                frame.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Valori non validi!", "Errore", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnCancel.addActionListener(e -> frame.dispose());

        frame.setVisible(true);
    }
}
