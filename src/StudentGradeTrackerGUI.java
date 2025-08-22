import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TableModelEvent;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;

class Student {
    String name;
    int grade;
    Student(String name, int grade) { this.name = name; this.grade = grade; }
    String letter() {
        int g = grade;
        if (g >= 90) return "A";
        if (g >= 80) return "B";
        if (g >= 70) return "C";
        if (g >= 60) return "D";
        return "F";
    }
}

public class StudentGradeTrackerGUI extends JFrame {

    // UI fields
    private final JTextField nameField;
    private final JTextField gradeField;
    private final JTextArea logArea;
    private final JLabel avgLabel, highLabel, lowLabel, countLabel;
    private final JTable table;
    private final DefaultTableModel model;
    private final TableRowSorter<TableModel> sorter;
    private final JTextField searchField;

    // Data
    private final ArrayList<Student> students = new ArrayList<>();

    // Pastel palette
    private static final Color BG = Color.decode("#F8EDEB");       // soft peach
    private static final Color PANEL = Color.decode("#E8F0FE");     // pastel blue
    private static final Color ACCENT = Color.decode("#CDEAC0");    // mint
    private static final Color ACCENT2 = Color.decode("#D7E3FC");   // sky
    private static final Color HEADER = Color.decode("#FFDAC1");    // peachy header
    private static final Color BADGE_A = Color.decode("#B8EBC5");
    private static final Color BADGE_B = Color.decode("#D6EAF8");
    private static final Color BADGE_C = Color.decode("#FDE2E4");
    private static final Color BADGE_D = Color.decode("#FFF1BF");
    private static final Color BADGE_F = Color.decode("#F8D7DA");

    public StudentGradeTrackerGUI() {
        setTitle("Student Grade Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(BG);

        // Global font
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Button.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("TextField.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("Table.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("TableHeader.font", new Font("Segoe UI", Font.BOLD, 13));

        // ---------- Top: Input + Actions ----------
        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setBackground(BG);
        top.setBorder(new EmptyBorder(12, 12, 0, 12));

        JPanel inputPanel = cardPanel();
        inputPanel.setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JLabel nameLbl = new JLabel("Student Name");
        JLabel gradeLbl = new JLabel("Grade (0–100)");
        nameField = new JTextField(18);
        gradeField = new JTextField(6);

        gc.gridx = 0; gc.gridy = 0; inputPanel.add(nameLbl, gc);
        gc.gridx = 1; gc.gridy = 0; inputPanel.add(nameField, gc);
        gc.gridx = 0; gc.gridy = 1; inputPanel.add(gradeLbl, gc);
        gc.gridx = 1; gc.gridy = 1; inputPanel.add(gradeField, gc);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actionPanel.setOpaque(false);
        JButton addBtn = pastelButton("Add Student");
        JButton clearAllBtn = pastelButton("Clear All");
        JButton exportBtn = pastelButton("Export CSV");
        actionPanel.add(addBtn);
        actionPanel.add(clearAllBtn);
        actionPanel.add(exportBtn);

        top.add(inputPanel, BorderLayout.CENTER);
        top.add(actionPanel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ---------- Center: Table + Controls ----------
        model = new DefaultTableModel(new String[]{"#", "Name", "Grade", "Letter"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return col == 1 || col == 2; }
        };
        table = new JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        // Header style
        JTableHeader th = table.getTableHeader();
        th.setBackground(HEADER);
        th.setForeground(Color.BLACK);

        // Center render number columns + colored letter badges
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(center);
        table.getColumnModel().getColumn(2).setCellRenderer(center);
        table.getColumnModel().getColumn(3).setCellRenderer(new BadgeRenderer());

        sorter = new TableRowSorter<>(model);
        sorter.setComparator(0, Comparator.comparingInt(a -> Integer.parseInt(a.toString())));
        sorter.setComparator(2, Comparator.comparingInt(a -> Integer.parseInt(a.toString())));
        table.setRowSorter(sorter);

        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setBorder(BorderFactory.createTitledBorder("Students"));

        // Controls under table
        JPanel controls = new JPanel(new BorderLayout(10, 10));
        controls.setBackground(BG);
        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        leftControls.setOpaque(false);
        JButton removeBtn = pastelButton("Remove Selected");
        JButton summaryBtn = pastelButton("Show Summary");
        leftControls.add(removeBtn);
        leftControls.add(summaryBtn);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        rightControls.setOpaque(false);
        searchField = new JTextField(16);
        searchField.putClientProperty("JTextField.placeholderText", "Search name…");
        JLabel searchLbl = new JLabel("Search:");
        JComboBox<String> sortBox = new JComboBox<>(new String[]{"Sort: Default", "Name ↑", "Name ↓", "Grade ↑", "Grade ↓"});
        rightControls.add(searchLbl);
        rightControls.add(searchField);
        rightControls.add(sortBox);

        controls.add(leftControls, BorderLayout.WEST);
        controls.add(rightControls, BorderLayout.EAST);

        JPanel centerWrap = new JPanel(new BorderLayout(10, 10));
        centerWrap.setBackground(BG);
        centerWrap.setBorder(new EmptyBorder(0, 12, 0, 12));
        centerWrap.add(tablePane, BorderLayout.CENTER);
        centerWrap.add(controls, BorderLayout.SOUTH);
        add(centerWrap, BorderLayout.CENTER);

        // ---------- Right: Live Stats ----------
        JPanel stats = cardPanel();
        stats.setPreferredSize(new Dimension(240, 180));
        stats.setLayout(new GridLayout(4, 1, 10, 10));
        avgLabel = statLabel("Average: —");
        highLabel = statLabel("Highest: —");
        lowLabel  = statLabel("Lowest: —");
        countLabel = statLabel("Students: 0");
        stats.add(avgLabel);
        stats.add(highLabel);
        stats.add(lowLabel);
        stats.add(countLabel);
        add(wrapTitled("Live Statistics", stats), BorderLayout.EAST);

        // ---------- Bottom: Action Log ----------
        logArea = new JTextArea(5, 50);
        logArea.setEditable(false);
        logArea.setMargin(new Insets(8, 8, 8, 8));
        JScrollPane logPane = new JScrollPane(logArea);
        logPane.setBorder(BorderFactory.createTitledBorder("Action Log"));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(BG);
        bottom.setBorder(new EmptyBorder(0, 12, 12, 12));
        bottom.add(logPane, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        // ---------- Actions ----------
        addBtn.addActionListener(this::onAddStudent);
        clearAllBtn.addActionListener(e -> onClearAll());
        removeBtn.addActionListener(e -> onRemoveSelected());
        summaryBtn.addActionListener(this::onShowSummary);
        exportBtn.addActionListener(e -> onExportCSV());
        searchField.getDocument().addDocumentListener(SimpleDocs.onChange(this::applyFilter));
        sortBox.addActionListener(e -> applySort(sortBox.getSelectedIndex()));

        // Update stats when table edits occur
        model.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE) {
                // sync edits back to students list
                int row = e.getFirstRow();
                String name = model.getValueAt(row, 1).toString().trim();
                String gtxt = model.getValueAt(row, 2).toString().trim();
                try {
                    int g = Integer.parseInt(gtxt);
                    if (g < 0 || g > 100) throw new NumberFormatException();
                    students.get(row).name = name;
                    students.get(row).grade = g;
                    model.setValueAt(letterOf(g), row, 3);
                    updateStats();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Grade must be an integer 0–100.");
                    // revert
                    model.setValueAt(students.get(row).grade, row, 6);
                }
            }
        });

        pack();
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ---------- Actions ----------

    private void onAddStudent(ActionEvent e) {
        String name = nameField.getText().trim();
        String gradeText = gradeField.getText().trim();

        if (name.isEmpty() || gradeText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both name and grade.");
            return;
        }
        if (!name.matches(".*[A-Za-z].*")) {
            JOptionPane.showMessageDialog(this, "Enter a valid name.");
            return;
        }

        try {
            int grade = Integer.parseInt(gradeText);
            if (grade < 0 || grade > 100) throw new NumberFormatException();

            Student s = new Student(name, grade);
            students.add(s);
            model.addRow(new Object[]{students.size(), s.name, s.grade, s.letter()});

            nameField.setText("");
            gradeField.setText("");
            nameField.requestFocusInWindow();
            log("Added: %s (%d)", s.name, s.grade);
            updateStats();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Grade must be a whole number between 0 and 100.");
        }
    }

    private void onRemoveSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to remove.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Student s = students.remove(modelRow);
        model.removeRow(modelRow);
        // Re-index first column
        for (int i = 0; i < model.getRowCount(); i++) model.setValueAt(i + 1, i, 0);
        log("Removed: %s (%d)", s.name, s.grade);
        updateStats();
    }

    private void onClearAll() {
        if (students.isEmpty()) return;
        int ok = JOptionPane.showConfirmDialog(this, "Clear all students?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            students.clear();
            model.setRowCount(0);
            log("Cleared all data.");
            updateStats();
        }
    }

    private void onShowSummary(ActionEvent e) {
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No students added yet.");
            return;
        }
        int total = 0, highest = Integer.MIN_VALUE, lowest = Integer.MAX_VALUE;
        String topStudent = "", lowStudent = "";
        StringBuilder report = new StringBuilder("===== Student Grade Summary =====\n");

        for (Student s : students) {
            report.append(String.format("%-18s : %3d  (%s)\n", s.name, s.grade, s.letter()));
            total += s.grade;
            if (s.grade > highest) { highest = s.grade; topStudent = s.name; }
            if (s.grade < lowest)  { lowest  = s.grade; lowStudent = s.name; }
        }

        double average = (double) total / students.size();
        report.append("---------------------------------\n");
        report.append(String.format("Average Score : %.2f%n", average));
        report.append(String.format("Highest Score : %d (%s)%n", highest, topStudent));
        report.append(String.format("Lowest  Score : %d (%s)%n", lowest,  lowStudent));

        JTextArea ta = new JTextArea(report.toString(), 16, 40);
        ta.setEditable(false);
        ta.setFont(new Font("Consolas", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Summary", JOptionPane.INFORMATION_MESSAGE);

        log("Displayed summary. Avg=%.2f, High=%d, Low=%d", average, highest, lowest);
    }

    private void onExportCSV() {
        if (students.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nothing to export.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Export Students to CSV");
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter out = new PrintWriter(new FileWriter(fc.getSelectedFile()))) {
                out.println("S.No,Name,Grade,Letter");
                for (int i = 0; i < students.size(); i++) {
                    Student s = students.get(i);
                    out.printf("%d,%s,%d,%s%n", i + 1, escapeCsv(s.name), s.grade, s.letter());
                }
                log("Exported CSV to: %s", fc.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Export successful!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
            }
        }
    }

    // ---------- Helpers ----------

    private static String letterOf(int g) {
        if (g >= 90) return "A";
        if (g >= 80) return "B";
        if (g >= 70) return "C";
        if (g >= 60) return "D";
        return "F";
    }

    private void updateStats() {
        if (students.isEmpty()) {
            avgLabel.setText("Average: —");
            highLabel.setText("Highest: —");
            lowLabel.setText("Lowest: —");
            countLabel.setText("Students: 0");
            return;
        }
        int sum = 0, hi = Integer.MIN_VALUE, lo = Integer.MAX_VALUE;
        for (Student s : students) {
            sum += s.grade;
            hi = Math.max(hi, s.grade);
            lo = Math.min(lo, s.grade);
        }
        double avg = (double) sum / students.size();
        avgLabel.setText(String.format("Average: %.2f", avg));
        highLabel.setText("Highest: " + hi);
        lowLabel.setText("Lowest: " + lo);
        countLabel.setText("Students: " + students.size());
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase();
        if (q.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + PatternUtil.quote(q), 1));
        }
    }

    private void applySort(int idx) {
        java.util.List<RowSorter.SortKey> keys = new ArrayList<>();
        switch (idx) {
            case 1 -> keys.add(new RowSorter.SortKey(1, SortOrder.ASCENDING));
            case 2 -> keys.add(new RowSorter.SortKey(1, SortOrder.DESCENDING));
            case 3 -> keys.add(new RowSorter.SortKey(2, SortOrder.ASCENDING));
            case 4 -> keys.add(new RowSorter.SortKey(2, SortOrder.DESCENDING));
            default -> { /* Default order by S.No */ }
        }
        sorter.setSortKeys(keys);
    }

    private void log(String fmt, Object... args) {
        logArea.append(String.format(fmt + "%n", args));
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private static String escapeCsv(String s) {
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    // ---------- UI helpers ----------

    private static JPanel cardPanel() {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
                (Border) new RoundedBorder(18, ACCENT2),
                new EmptyBorder(12, 12, 12, 12)));
        return p;
    }

    private static JPanel wrapTitled(String title, JComponent c) {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(BG);
        outer.setBorder(new EmptyBorder(0, 0, 0, 12));
        JPanel card = cardPanel();
        card.setLayout(new BorderLayout());
        JLabel t = new JLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 14f));
        t.setBorder(new EmptyBorder(6, 8, 6, 8));
        card.add(t, BorderLayout.NORTH);
        card.add(c, BorderLayout.CENTER);
        outer.add(card, BorderLayout.CENTER);
        return outer;
    }

    private static JButton pastelButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT);
        b.setOpaque(true);
        b.setBorder(new RoundedBorder(14, ACCENT));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JLabel statLabel(String text) {
        JLabel l = new JLabel(text);
        l.setOpaque(true);
        l.setBackground(Color.WHITE);
        l.setBorder((Border) new RoundedBorder(12, Color.WHITE));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        return l;
    }

    // Rounded border helper
    static class RoundedBorder extends AbstractBorder {
        private final int radius;
        private final Color line;
        RoundedBorder(int radius, Color line) { this.radius = radius; this.line = line; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(line);
            g2.drawRoundRect(x+1, y+1, w-3, h-3, radius, radius);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(8,8,8,8); }
        @Override public Insets getBorderInsets(Component c, Insets insets) { return getBorderInsets(c); }
    }

    // Colored badge for letter column
    static class BadgeRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                                 boolean hasFocus, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setOpaque(true);
            String v = String.valueOf(value);
            switch (v) {
                case "A" -> l.setBackground(BADGE_A);
                case "B" -> l.setBackground(BADGE_B);
                case "C" -> l.setBackground(BADGE_C);
                case "D" -> l.setBackground(BADGE_D);
                default  -> l.setBackground(BADGE_F);
            }
            if (isSelected) l.setBackground(l.getBackground().darker());
            return l;
        }
    }

    // Small utilities
    static class PatternUtil {
        static String quote(String s) {
            // Escape regex special chars
            return s.replaceAll("([\\\\.\\[\\]\\{\\}\\(\\)\\*\\+\\?\\^\\$\\|])", "\\\\$1");
        }
    }

    // Simple Document listener adapter
    static class SimpleDocs implements javax.swing.event.DocumentListener {
        private final Runnable r;
        private SimpleDocs(Runnable r) { this.r = r; }
        public static SimpleDocs onChange(Runnable r) { return new SimpleDocs(r); }
        @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(StudentGradeTrackerGUI::new);
    }
}
