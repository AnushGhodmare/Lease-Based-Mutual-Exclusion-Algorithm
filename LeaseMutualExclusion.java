import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.*;

public class LeaseMutualExclusion extends JFrame {

    // ── Constants ──────────────────────────────────────────────────────────
    static final int NUM_PROCESSES  = 4;
    static final int LEASE_DURATION = 5_000;   // ms
    static final int REQUEST_WAIT   = 1_500;   // ms between requests
    static final int CS_WORK_TIME   = 2_000;   // ms in critical section

    // ── Lease Coordinator (shared server) ─────────────────────────────────
    static class LeaseCoordinator {
        private int      holder       = -1;
        private long     leaseExpiry  = 0;
        private final Queue<Integer> waitQueue = new LinkedList<>();

        synchronized boolean requestLease(int pid) {
            long now = System.currentTimeMillis();
            if (holder == -1 || now >= leaseExpiry) {
                holder      = pid;
                leaseExpiry = now + LEASE_DURATION;
                return true;
            }
            if (!waitQueue.contains(pid)) waitQueue.add(pid);
            return false;
        }

        synchronized void releaseLease(int pid) {
            if (holder == pid) {
                holder = -1;
                if (!waitQueue.isEmpty()) {
                    int next = waitQueue.poll();
                    holder      = next;
                    leaseExpiry = System.currentTimeMillis() + LEASE_DURATION;
                }
            }
        }

        synchronized int  getHolder()      { return holder; }
        synchronized long getLeaseExpiry() { return leaseExpiry; }
        synchronized Queue<Integer> getWaitQueue() { return new LinkedList<>(waitQueue); }
        synchronized boolean isLeaseValid() {
            return holder != -1 && System.currentTimeMillis() < leaseExpiry;
        }
    }

    // ── Process State ──────────────────────────────────────────────────────
    enum PState { IDLE, REQUESTING, IN_CS, WAITING }

    static final LeaseCoordinator coordinator = new LeaseCoordinator();

    // ── GUI Components ─────────────────────────────────────────────────────
    final ProcessPanel[]   processPanels = new ProcessPanel[NUM_PROCESSES];
    final JTextArea        logArea       = new JTextArea();
    final JLabel           leaseInfoLabel= new JLabel("No active lease");
    final JProgressBar     leaseBar      = new JProgressBar(0, LEASE_DURATION);
    final AtomicBoolean    running       = new AtomicBoolean(false);
    final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(NUM_PROCESSES + 2);

    // ── Process Panel ──────────────────────────────────────────────────────
    static class ProcessPanel extends JPanel {
        int    pid;
        JLabel stateLabel;
        JLabel nameLabel;
        JLabel csCountLabel;
        int    csCount = 0;
        PState state   = PState.IDLE;

        static final Color COL_IDLE      = new Color(52, 73, 94);
        static final Color COL_REQUESTING= new Color(243, 156, 18);
        static final Color COL_IN_CS     = new Color(39, 174, 96);
        static final Color COL_WAITING   = new Color(192, 57, 43);

        ProcessPanel(int pid) {
            this.pid = pid;
            setLayout(new GridLayout(4, 1, 2, 2));
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189,195,199), 2, true),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
            ));
            setBackground(COL_IDLE);
            setPreferredSize(new Dimension(130, 110));

            nameLabel    = makeLabel("Process " + pid, Font.BOLD, 13, Color.WHITE);
            stateLabel   = makeLabel("IDLE",             Font.BOLD, 11, Color.WHITE);
            csCountLabel = makeLabel("CS entries: 0",    Font.PLAIN, 10, new Color(236,240,241));

            add(nameLabel);
            add(stateLabel);
            add(csCountLabel);
            add(makeLabel("PID: " + pid, Font.PLAIN, 10, new Color(189,195,199)));
        }

        void setState(PState s) {
            this.state = s;
            SwingUtilities.invokeLater(() -> {
                switch (s) {
                    case IDLE:       setBackground(COL_IDLE);       stateLabel.setText("IDLE");       break;
                    case REQUESTING: setBackground(COL_REQUESTING);  stateLabel.setText("REQUESTING"); break;
                    case IN_CS:      setBackground(COL_IN_CS);       stateLabel.setText("IN CRIT. SEC"); csCount++; csCountLabel.setText("CS entries: "+csCount); break;
                    case WAITING:    setBackground(COL_WAITING);     stateLabel.setText("WAITING");    break;
                }
                repaint();
            });
        }

        static JLabel makeLabel(String t, int style, int size, Color c) {
            JLabel l = new JLabel(t, SwingConstants.CENTER);
            l.setFont(new Font("Monospaced", style, size));
            l.setForeground(c);
            return l;
        }
    }

    // ── Constructor / UI ──────────────────────────────────────────────────
    LeaseMutualExclusion() {
        super("Lease-Based Mutual Exclusion Simulator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(30, 39, 46));

        add(buildTopPanel(),    BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(750, 600));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    JPanel buildTopPanel() {
        JPanel p = new JPanel(new BorderLayout(5, 5));
        p.setBackground(new Color(30, 39, 46));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        JLabel title = new JLabel("Lease-Based Mutual Exclusion", SwingConstants.CENTER);
        title.setFont(new Font("Monospaced", Font.BOLD, 18));
        title.setForeground(new Color(52, 152, 219));

        JPanel leasePanel = new JPanel(new BorderLayout(5, 3));
        leasePanel.setBackground(new Color(44, 62, 80));
        leasePanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(52,152,219), 1, true),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        leaseInfoLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
        leaseInfoLabel.setForeground(new Color(46, 204, 113));
        leaseBar.setForeground(new Color(46, 204, 113));
        leaseBar.setBackground(new Color(30, 39, 46));
        leaseBar.setStringPainted(true);
        leaseBar.setString("Lease Remaining");
        leasePanel.add(leaseInfoLabel, BorderLayout.NORTH);
        leasePanel.add(leaseBar, BorderLayout.CENTER);

        p.add(title, BorderLayout.NORTH);
        p.add(leasePanel, BorderLayout.CENTER);
        return p;
    }

    JPanel buildCenterPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(new Color(30, 39, 46));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        // Process grid
        JPanel grid = new JPanel(new GridLayout(1, NUM_PROCESSES, 8, 0));
        grid.setBackground(new Color(30, 39, 46));
        for (int i = 0; i < NUM_PROCESSES; i++) {
            processPanels[i] = new ProcessPanel(i);
            grid.add(processPanels[i]);
        }

        // Log
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logArea.setBackground(new Color(20, 28, 35));
        logArea.setForeground(new Color(200, 210, 220));
        logArea.setCaretColor(Color.WHITE);
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(0, 230));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(52,152,219), 1, true));

        JLabel logTitle = new JLabel("  Event Log", SwingConstants.LEFT);
        logTitle.setFont(new Font("Monospaced", Font.BOLD, 12));
        logTitle.setForeground(new Color(149, 165, 166));

        JPanel logPanel = new JPanel(new BorderLayout(0, 3));
        logPanel.setBackground(new Color(30, 39, 46));
        logPanel.add(logTitle, BorderLayout.NORTH);
        logPanel.add(scroll, BorderLayout.CENTER);

        p.add(grid,     BorderLayout.NORTH);
        p.add(logPanel, BorderLayout.CENTER);
        return p;
    }

    JPanel buildBottomPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        p.setBackground(new Color(30, 39, 46));

        JButton startBtn = makeButton("▶  Start",  new Color(39,174,96));
        JButton stopBtn  = makeButton("■  Stop",   new Color(192,57,43));
        JButton resetBtn = makeButton("↺  Reset",  new Color(52,152,219));
        stopBtn.setEnabled(false);

        startBtn.addActionListener(e -> { startSimulation(); startBtn.setEnabled(false); stopBtn.setEnabled(true); });
        stopBtn .addActionListener(e -> { stopSimulation();  startBtn.setEnabled(true);  stopBtn.setEnabled(false); });
        resetBtn.addActionListener(e -> { stopSimulation();  resetAll(); startBtn.setEnabled(true); stopBtn.setEnabled(false); });

        p.add(startBtn); p.add(stopBtn); p.add(resetBtn);

        // Legend
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        legend.setBackground(new Color(30, 39, 46));
        legend.add(legendDot(ProcessPanel.COL_IDLE,       "Idle"));
        legend.add(legendDot(ProcessPanel.COL_REQUESTING, "Requesting"));
        legend.add(legendDot(ProcessPanel.COL_IN_CS,      "In CS"));
        legend.add(legendDot(ProcessPanel.COL_WAITING,    "Waiting"));

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(new Color(30, 39, 46));
        wrapper.add(p,      BorderLayout.NORTH);
        wrapper.add(legend, BorderLayout.SOUTH);
        return wrapper;
    }

    JButton makeButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Monospaced", Font.BOLD, 12));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker(), 1, true),
            BorderFactory.createEmptyBorder(6, 18, 6, 18)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    JPanel legendDot(Color c, String label) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setBackground(new Color(30, 39, 46));
        JLabel dot = new JLabel("●");
        dot.setForeground(c);
        dot.setFont(new Font("Dialog", Font.PLAIN, 14));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Monospaced", Font.PLAIN, 11));
        lbl.setForeground(new Color(189,195,199));
        p.add(dot); p.add(lbl);
        return p;
    }

    // ── Logging ────────────────────────────────────────────────────────────
    void log(String msg) {
        String ts = String.format("[%tT] %s%n", new java.util.Date(), msg);
        SwingUtilities.invokeLater(() -> {
            logArea.append(ts);
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // ── Simulation ─────────────────────────────────────────────────────────
    void startSimulation() {
        running.set(true);
        log("=== Simulation Started ===");

        // Lease-bar updater
        scheduler.scheduleAtFixedRate(() -> {
            if (!running.get()) return;
            long now    = System.currentTimeMillis();
            long expiry = coordinator.getLeaseExpiry();
            int  holder = coordinator.getHolder();
            long rem    = Math.max(0, expiry - now);

            SwingUtilities.invokeLater(() -> {
                if (holder != -1 && coordinator.isLeaseValid()) {
                    leaseInfoLabel.setText("Lease held by Process " + holder + "  |  Expires in: " + rem + " ms");
                    leaseBar.setValue((int) rem);
                    leaseBar.setString(rem + " ms remaining");
                } else {
                    leaseInfoLabel.setText("No active lease");
                    leaseBar.setValue(0);
                    leaseBar.setString("No Lease");
                }
            });
        }, 0, 200, TimeUnit.MILLISECONDS);

        // Spawn process threads
        for (int i = 0; i < NUM_PROCESSES; i++) {
            final int pid = i;
            scheduler.schedule(() -> runProcess(pid),
                (long)(Math.random() * 1000), TimeUnit.MILLISECONDS);
        }
    }

    void runProcess(int pid) {
        while (running.get()) {
            try {
                // Random idle time before requesting
                Thread.sleep((long)(REQUEST_WAIT + Math.random() * REQUEST_WAIT));
                if (!running.get()) break;

                processPanels[pid].setState(PState.REQUESTING);
                log("P" + pid + " → requesting lease");

                boolean granted = false;
                while (!granted && running.get()) {
                    granted = coordinator.requestLease(pid);
                    if (!granted) {
                        processPanels[pid].setState(PState.WAITING);
                        int qPos = new ArrayList<>(coordinator.getWaitQueue()).indexOf(pid) + 1;
                        log("P" + pid + " → waiting (queue pos: " + qPos + ")");
                        Thread.sleep(500);
                        processPanels[pid].setState(PState.REQUESTING);
                    }
                }

                if (!running.get()) break;

                // Enter Critical Section
                processPanels[pid].setState(PState.IN_CS);
                log("P" + pid + " ★ ENTERED critical section (lease valid for " +
                    Math.max(0, coordinator.getLeaseExpiry() - System.currentTimeMillis()) + " ms)");

                Thread.sleep(CS_WORK_TIME);

                // Exit Critical Section
                coordinator.releaseLease(pid);
                log("P" + pid + " ← released lease");
                processPanels[pid].setState(PState.IDLE);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        processPanels[pid].setState(PState.IDLE);
    }

    void stopSimulation() {
        running.set(false);
        log("=== Simulation Stopped ===");
        scheduler.shutdownNow();
    }

    void resetAll() {
        logArea.setText("");
        leaseInfoLabel.setText("No active lease");
        leaseBar.setValue(0);
        leaseBar.setString("No Lease");
        for (ProcessPanel pp : processPanels) {
            pp.csCount = 0;
            pp.csCountLabel.setText("CS entries: 0");
            pp.setState(PState.IDLE);
        }
        // Clear coordinator state
        coordinator.holder      = -1;
        coordinator.leaseExpiry = 0;
        coordinator.waitQueue.clear();
        log("=== Reset Complete ===");
    }

    // ── Main ───────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        SwingUtilities.invokeLater(LeaseMutualExclusion::new);
    }
}
