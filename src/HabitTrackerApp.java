import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.*;

/** A small, self-contained Swing habit tracker with non-blocking toast notifications. */
public class HabitTrackerApp extends JFrame {
    private final DefaultListModel<String> habits = new DefaultListModel<>();
    private final JList<String> habitList = new JList<>(habits);
    private final JTextField habitInput = new JTextField();
    private final Map<String, Set<LocalDate>> history = new HashMap<>();
    private final JLabel completedLabel = new JLabel();
    private final JLabel remainingLabel = new JLabel();
    private final JLabel streakLabel = new JLabel("Current streak: —");
    private final JLabel bestStreakLabel = new JLabel("Best streak: —");
    private final JLabel consistencyLabel = new JLabel("7-day consistency: —");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final HistoryView historyView = new HistoryView();
    private ToastManager toasts;

    private static final Color BACKGROUND = new Color(25, 28, 43);
    private static final Color SURFACE = new Color(43, 47, 68);
    private static final Color SURFACE_2 = new Color(55, 60, 86);
    private static final Color TEXT = new Color(242, 244, 250);

    public HabitTrackerApp() {
        super("Toast Notification & Habit Tracker");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(940, 620);
        setMinimumSize(new Dimension(740, 500));
        setLocationByPlatform(true);
        setContentPane(buildContent());
        configureToastLayer();
        configureListeners();
        refresh();
    }

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("MY DAILY HABIT TRACKER");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        title.setForeground(TEXT);
        root.add(title, BorderLayout.NORTH);

        JPanel listCard = card(new BorderLayout(10, 10));
        JLabel listTitle = label("My Daily Habits", 21, Font.BOLD, TEXT);
        listCard.add(listTitle, BorderLayout.NORTH);
        habitList.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        habitList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        habitList.setBackground(SURFACE_2);
        habitList.setCellRenderer((list, value, index, selected, focus) -> {
            JLabel cell = label((completedToday(value) ? "✓  " + value + "  · completed" : "○  " + value), 16, Font.PLAIN,
                    completedToday(value) ? new Color(116, 222, 146) : TEXT);
            cell.setOpaque(true);
            cell.setBackground(selected ? new Color(76, 82, 119) : SURFACE_2);
            cell.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
            return cell;
        });
        JScrollPane scroller = new JScrollPane(habitList);
        scroller.setBorder(BorderFactory.createEmptyBorder());
        listCard.add(scroller, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(8, 8));
        controls.setOpaque(false);
        habitInput.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        controls.add(habitInput, BorderLayout.CENTER);
        JButton add = button("Add habit");
        controls.add(add, BorderLayout.EAST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        JButton complete = button("Mark complete");
        JButton rename = button("Rename");
        JButton delete = button("Delete");
        actions.add(complete); actions.add(Box.createHorizontalStrut(8)); actions.add(rename); actions.add(Box.createHorizontalStrut(8)); actions.add(delete);
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false); footer.add(controls, BorderLayout.NORTH); footer.add(actions, BorderLayout.SOUTH);
        listCard.add(footer, BorderLayout.SOUTH);
        root.add(listCard, BorderLayout.CENTER);

        JPanel dashboard = card(new FlowLayout());
        dashboard.setLayout(new BoxLayout(dashboard, BoxLayout.Y_AXIS));
        dashboard.setPreferredSize(new Dimension(280, 0));
        dashboard.add(label("Today at a glance", 21, Font.BOLD, TEXT));
        dashboard.add(Box.createVerticalStrut(22));
        dashboard.add(completedLabel); dashboard.add(Box.createVerticalStrut(10));
        dashboard.add(remainingLabel); dashboard.add(Box.createVerticalStrut(18));
        progress.setStringPainted(true); progress.setForeground(new Color(103, 193, 231)); progress.setMaximumSize(new Dimension(260, 22));
        dashboard.add(progress); dashboard.add(Box.createVerticalStrut(25));
        dashboard.add(streakLabel); dashboard.add(Box.createVerticalStrut(9));
        dashboard.add(bestStreakLabel); dashboard.add(Box.createVerticalStrut(9));
        dashboard.add(consistencyLabel); dashboard.add(Box.createVerticalStrut(22));
        dashboard.add(label("Last 14 days", 14, Font.BOLD, new Color(188, 194, 220)));
        dashboard.add(Box.createVerticalStrut(8));
        dashboard.add(historyView);
        root.add(dashboard, BorderLayout.EAST);

        add.addActionListener(e -> addHabit()); habitInput.addActionListener(e -> addHabit());
        complete.addActionListener(e -> markComplete()); rename.addActionListener(e -> renameHabit()); delete.addActionListener(e -> deleteHabit());
        return root;
    }

    private void configureToastLayer() {
        toasts = new ToastManager(getLayeredPane());
        getLayeredPane().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { toasts.relayout(); }
        });
    }

    private void configureListeners() {
        habitList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) refresh(); });
    }

    private JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout); panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16)); return panel;
    }
    private JLabel label(String text, int size, int style, Color color) {
        JLabel result = new JLabel(text); result.setFont(new Font(Font.SANS_SERIF, style, size)); result.setForeground(color); return result;
    }
    private JButton button(String text) { JButton b = new JButton(text); b.setFocusPainted(false); return b; }

    private void addHabit() {
        String name = habitInput.getText().trim();
        if (name.isEmpty()) { toasts.show("warning", "Enter a habit name first.", ToastType.WARNING); return; }
        if (indexOf(name) >= 0) { toasts.show("duplicate habit", "That habit already exists.", ToastType.ERROR); return; }
        habits.addElement(name); habitInput.setText(""); habitList.setSelectedIndex(habits.size() - 1); refresh();
        toasts.show("habit added", "\"" + name + "\" is ready for today.", ToastType.SUCCESS);
    }
    private void markComplete() {
        String name = selectedHabit(); if (name == null) { toasts.show("select a habit", "Choose a habit to mark complete.", ToastType.WARNING); return; }
        Set<LocalDate> dates = history.computeIfAbsent(name, ignored -> new HashSet<>());
        if (!dates.add(LocalDate.now())) { toasts.show("already complete", "\"" + name + "\" is already done today.", ToastType.INFO); return; }
        refresh(); toasts.show("great work!", "You completed \"" + name + "\".", ToastType.SUCCESS);
    }
    private void renameHabit() {
        String old = selectedHabit(); if (old == null) { toasts.show("select a habit", "Choose a habit to rename.", ToastType.WARNING); return; }
        String name = JOptionPane.showInputDialog(this, "New habit name:", old);
        if (name == null) return; name = name.trim();
        if (name.isEmpty()) { toasts.show("name unchanged", "A habit name cannot be empty.", ToastType.WARNING); return; }
        int match = indexOf(name); if (match >= 0 && !old.equalsIgnoreCase(name)) { toasts.show("duplicate habit", "That habit already exists.", ToastType.ERROR); return; }
        if (!old.equals(name)) { Set<LocalDate> dates = history.remove(old); if (dates != null) history.put(name, dates); habits.set(habitList.getSelectedIndex(), name); }
        refresh(); toasts.show("habit renamed", "Your changes were saved.", ToastType.INFO);
    }
    private void deleteHabit() {
        int index = habitList.getSelectedIndex(); if (index < 0) { toasts.show("select a habit", "Choose a habit to delete.", ToastType.WARNING); return; }
        String name = habits.get(index); history.remove(name); habits.remove(index); refresh();
        toasts.show("habit deleted", "\"" + name + "\" and its history were removed.", ToastType.INFO);
    }
    private int indexOf(String name) { for (int i = 0; i < habits.size(); i++) if (habits.get(i).equalsIgnoreCase(name)) return i; return -1; }
    private String selectedHabit() { return habitList.getSelectedValue(); }
    private boolean completedToday(String habit) { Set<LocalDate> dates = history.get(habit); return dates != null && dates.contains(LocalDate.now()); }
    private void refresh() {
        int completed = 0; for (int i = 0; i < habits.size(); i++) if (completedToday(habits.get(i))) completed++;
        int total = habits.size(), percent = total == 0 ? 0 : completed * 100 / total;
        completedLabel.setText("Completed: " + completed); remainingLabel.setText("Remaining: " + (total - completed));
        completedLabel.setForeground(new Color(116, 222, 146)); remainingLabel.setForeground(TEXT); progress.setValue(percent); progress.setString(percent + "%");
        String habit = selectedHabit(); Set<LocalDate> dates = habit == null ? Collections.emptySet() : history.getOrDefault(habit, Collections.emptySet());
        if (habit == null) { streakLabel.setText("Current streak: select a habit"); bestStreakLabel.setText("Best streak: —"); consistencyLabel.setText("7-day consistency: —"); }
        else { streakLabel.setText("Current streak: " + currentStreak(dates) + " day(s)"); bestStreakLabel.setText("Best streak: " + bestStreak(dates) + " day(s)"); consistencyLabel.setText("7-day consistency: " + lastDays(dates, 7) + "%"); }
        for (JLabel l : new JLabel[]{streakLabel, bestStreakLabel, consistencyLabel}) { l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15)); l.setForeground(new Color(255, 190, 100)); }
        historyView.setDates(dates); habitList.repaint();
    }
    private int currentStreak(Set<LocalDate> dates) { int count = 0; for (LocalDate d = LocalDate.now(); dates.contains(d); d = d.minusDays(1)) count++; return count; }
    private int bestStreak(Set<LocalDate> dates) { int best = 0, run = 0; for (LocalDate d = LocalDate.now().minusDays(365); !d.isAfter(LocalDate.now()); d = d.plusDays(1)) { if (dates.contains(d)) best = Math.max(best, ++run); else run = 0; } return best; }
    private int lastDays(Set<LocalDate> dates, int days) { int count = 0; for (int i = 0; i < days; i++) if (dates.contains(LocalDate.now().minusDays(i))) count++; return count * 100 / days; }

    private class HistoryView extends JComponent {
        private Set<LocalDate> dates = Collections.emptySet();
        HistoryView() { setPreferredSize(new Dimension(245, 48)); setMaximumSize(new Dimension(245, 48)); }
        void setDates(Set<LocalDate> dates) { this.dates = dates; repaint(); }
        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); for (int i = 13; i >= 0; i--) { int x = (13 - i) * 17; boolean done = dates.contains(LocalDate.now().minusDays(i)); g2.setColor(done ? new Color(91, 202, 132) : new Color(82, 87, 116)); g2.fillRoundRect(x, 4, 13, 28, 5, 5); } g2.setColor(new Color(188, 194, 220)); g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11)); g2.drawString("14 days ago", 0, 46); g2.drawString("today", 210, 46); g2.dispose(); }
    }

    private enum ToastType { SUCCESS(new Color(52, 160, 93)), ERROR(new Color(211, 78, 78)), WARNING(new Color(207, 151, 42)), INFO(new Color(64, 132, 204)); final Color color; ToastType(Color color) { this.color = color; } }
    /** Cards are placed in the root pane's POPUP_LAYER, so they never block normal layout or interaction. */
    private static class ToastManager {
        private final JLayeredPane layer; private final java.util.List<ToastCard> cards = new ArrayList<>();
        ToastManager(JLayeredPane layer) { this.layer = layer; }
        void show(String title, String message, ToastType type) { ToastCard card = new ToastCard(title, message, type, this); cards.add(card); layer.add(card, JLayeredPane.POPUP_LAYER); relayout(); card.start(); }
        void remove(ToastCard card) { cards.remove(card); layer.remove(card); relayout(); layer.repaint(); }
        void relayout() { int y = 18; for (ToastCard card : cards) { int width = Math.min(330, Math.max(250, layer.getWidth() - 36)); card.setBounds(layer.getWidth() - width - 18, y, width, 76); y += 84; } layer.repaint(); }
    }
    private static class ToastCard extends JComponent {
        private final ToastManager manager; private float opacity = 1f; private int age = 0; private javax.swing.Timer timer;
        ToastCard(String title, String message, ToastType type, ToastManager manager) { this.manager = manager; setOpaque(false); setToolTipText(title + ": " + message); putClientProperty("title", title); putClientProperty("message", message); putClientProperty("type", type); }
        void start() { timer = new javax.swing.Timer(40, e -> { age += 40; if (age > 2900) opacity = Math.max(0, opacity - .08f); repaint(); if (opacity == 0) { timer.stop(); manager.remove(this); } }); timer.start(); }
        @Override protected void paintComponent(Graphics graphics) { Graphics2D g = (Graphics2D) graphics.create(); g.setComposite(AlphaComposite.SrcOver.derive(opacity)); ToastType type = (ToastType) getClientProperty("type"); g.setColor(new Color(35, 38, 55)); g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16); g.setColor(type.color); g.fillRoundRect(0, 0, 7, getHeight(), 16, 16); g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15)); g.drawString((String) getClientProperty("title"), 20, 28); g.setColor(new Color(220, 223, 233)); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13)); String message = (String) getClientProperty("message"); g.drawString(message.length() > 42 ? message.substring(0, 39) + "…" : message, 20, 51); g.dispose(); }
    }
    public static void main(String[] args) { SwingUtilities.invokeLater(() -> { HabitTrackerApp app = new HabitTrackerApp(); app.setVisible(true); }); }
}
