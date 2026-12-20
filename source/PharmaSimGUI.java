package pharmasim;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.IntervalMarker;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

// Main window (spec 10). The settings on the screen are turned into a SimulationConfig
// by the same code that reads the input file, so both give the same error messages.
public class PharmaSimGUI extends JFrame {

    private final Color BACKGROUND = new Color(11, 11, 30);
    private final Color TEXT = new Color(230, 245, 255);
    private final Color BUTTON = new Color(124, 58, 237);
    private final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 12);

    // input components. The text fields use the same names as the input file keys.
    private final Map<String, JTextField> fields = new LinkedHashMap<String, JTextField>();
    private JComboBox<ModelType> modelBox;
    private JComboBox<Route> routeBox;
    private JComboBox<SolverType> solverBox;
    private JComboBox<EffectType> effectBox;
    private JCheckBox delayedBox, loadingBox, searchBox;

    // output components
    private JFreeChart concChart, effectChart, errorChart;
    private final XYSeriesCollection concData = new XYSeriesCollection();
    private final XYSeriesCollection effectData = new XYSeriesCollection();
    private final XYSeriesCollection ceData = new XYSeriesCollection();
    private final XYSeriesCollection errorData = new XYSeriesCollection();
    private NumberAxis ceAxis;
    private JTextArea reportArea, comparisonArea;
    private DefaultTableModel patientTable;
    private JComboBox<String> patientBox;
    private JLabel statusLabel;

    private StudyResult study;
    private boolean updatingBox = false;
    private static boolean browserMode;

    public PharmaSimGUI() {
        setTitle("PharmaSim - Virtual Patient Pharmacokinetics and Dosing Simulator");
        setSize(1300, 820);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setContentPane(root);

        root.add(buildInputTabs(), BorderLayout.WEST);
        root.add(buildOutputTabs(), BorderLayout.CENTER);
        root.add(buildButtons(), BorderLayout.SOUTH);
        setLocationRelativeTo(null);
    }

    // input side

    private JTabbedPane buildInputTabs() {
        Properties d = new SimulationConfig().toProperties();   // default values
        JTabbedPane tabs = new JTabbedPane();
        tabs.setPreferredSize(new Dimension(440, 400));

        modelBox = new JComboBox<ModelType>(ModelType.values());
        routeBox = new JComboBox<Route>(Route.values());
        solverBox = new JComboBox<SolverType>(SolverType.values());
        effectBox = new JComboBox<EffectType>(EffectType.values());
        delayedBox = newCheckBox("Delayed effect (use Ce)");
        loadingBox = newCheckBox("Use loading dose");
        searchBox = newCheckBox("Run dose search");

        JPanel model = newPanel();
        addRow(model, "Model:", modelBox);
        addRow(model, "Route:", routeBox);
        addRow(model, "Solver:", solverBox);
        addRow(model, "Effect model:", effectBox);
        model.add(delayedBox);
        model.add(new JLabel());
        addField(model, "Step size h (h):", "stepSizeHours", d);
        addField(model, "RK45 tol:", "tol", d);
        addField(model, "RK45 hmin (h):", "hmin", d);
        addField(model, "RK45 hmax (h):", "hmax", d);
        tabs.addTab("Model and solver", wrap(model));

        JPanel drug = newPanel();
        addField(drug, "CLstd (L/h):", "clStd", d);
        addField(drug, "Vstd (L):", "vStd", d);
        addField(drug, "k12 (1/h):", "k12", d);
        addField(drug, "k21 (1/h):", "k21", d);
        addField(drug, "ka (1/h):", "ka", d);
        addField(drug, "Bioavailability F:", "f", d);
        addField(drug, "Clow (mg/L):", "cLow", d);
        addField(drug, "Chigh (mg/L):", "cHigh", d);
        addField(drug, "Ctarget (mg/L):", "cTarget", d);
        tabs.addTab("Drug", wrap(drug));

        JPanel regimen = newPanel();
        addField(regimen, "Patient weight (kg):", "weightKg", d);
        addField(regimen, "Dose D (mg):", "doseMg", d);
        addField(regimen, "Interval tau (h):", "tauHours", d);
        addField(regimen, "Number of doses n:", "numDoses", d);
        addField(regimen, "Infusion time Tinf (h):", "infusionTimeHours", d);
        addField(regimen, "Follow-up (h):", "followupHours", d);
        regimen.add(loadingBox);
        regimen.add(new JLabel());
        tabs.addTab("Regimen", wrap(regimen));

        JPanel effect = newPanel();
        addField(effect, "E0:", "e0", d);
        addField(effect, "Emax:", "emax", d);
        addField(effect, "EC50 (mg/L):", "ec50", d);
        addField(effect, "Hill gamma:", "gamma", d);
        addField(effect, "SLOPE (linear):", "slope", d);
        addField(effect, "ke0 (1/h):", "ke0", d);
        tabs.addTab("Effect", wrap(effect));

        JPanel population = newPanel();
        addField(population, "Patients N (1 = single):", "populationSize", d);
        addField(population, "Mean weight (kg):", "muWT", d);
        addField(population, "SD weight (kg):", "sigmaWT", d);
        addField(population, "omega CL:", "omegaCL", d);
        addField(population, "omega V:", "omegaV", d);
        addField(population, "Random seed:", "seed", d);
        population.add(searchBox);
        population.add(new JLabel());
        addField(population, "Search min dose (mg):", "searchMinDose", d);
        addField(population, "Search max dose (mg):", "searchMaxDose", d);
        addField(population, "Search steps:", "searchSteps", d);
        tabs.addTab("Population", wrap(population));
        return tabs;
    }

    private JPanel newPanel() {
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 7));
        p.setBackground(BACKGROUND);
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return p;
    }

    private JComponent wrap(JPanel p) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setBackground(BACKGROUND);
        holder.add(p, BorderLayout.NORTH);
        return new JScrollPane(holder);
    }

    private JCheckBox newCheckBox(String text) {
        JCheckBox box = new JCheckBox(text);
        box.setFont(LABEL_FONT);
        box.setForeground(TEXT);
        box.setOpaque(false);
        return box;
    }

    private void addRow(JPanel panel, String text, JComponent component) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        panel.add(label);
        panel.add(component);
    }

    private void addField(JPanel panel, String text, String key, Properties defaults) {
        JTextField field = new JTextField(defaults.getProperty(key, ""));
        fields.put(key, field);
        addRow(panel, text, field);
    }

    // output side

    private JTabbedPane buildOutputTabs() {
        JTabbedPane tabs = new JTabbedPane();

        concChart = ChartFactory.createXYLineChart("Concentration vs Time", "Time (h)",
                "Concentration (mg/L)", concData);
        tabs.addTab("Concentration", new ChartPanel(concChart));

        // effect chart, Ce is drawn on a second axis
        effectChart = ChartFactory.createXYLineChart("Effect vs Time", "Time (h)", "Effect", effectData);
        XYPlot plot = effectChart.getXYPlot();
        ceAxis = new NumberAxis("Effect-site concentration Ce (mg/L)");
        ceAxis.setVisible(false);
        plot.setRangeAxis(1, ceAxis);
        plot.setDataset(1, ceData);
        plot.mapDatasetToRangeAxis(1, 1);
        XYLineAndShapeRenderer ceRenderer = new XYLineAndShapeRenderer(true, false);
        ceRenderer.setSeriesPaint(0, Color.BLUE);
        plot.setRenderer(1, ceRenderer);
        tabs.addTab("Effect", new ChartPanel(effectChart));

        // solver comparison
        errorChart = ChartFactory.createXYLineChart("Solver error compared with the reference", "Time (h)",
                "Absolute error (mg/L)", errorData);
        comparisonArea = new JTextArea(5, 40);
        comparisonArea.setEditable(false);
        JPanel comparison = new JPanel(new BorderLayout());
        comparison.add(new ChartPanel(errorChart), BorderLayout.CENTER);
        comparison.add(new JScrollPane(comparisonArea), BorderLayout.SOUTH);
        tabs.addTab("Solver comparison", comparison);

        // table with the measures of every patient
        patientTable = new DefaultTableModel(new Object[] { "ID", "WT (kg)", "CL (L/h)", "V (L)", "Cmax",
                "Tmax (h)", "AUC", "Half-life (h)", "Racc", "Time in window (h)", "% in window", "% toxic" }, 0);
        tabs.addTab("Patients", new JScrollPane(new JTable(patientTable)));

        reportArea = new JTextArea();
        reportArea.setEditable(false);
        tabs.addTab("Report", new JScrollPane(reportArea));
        return tabs;
    }

    private JPanel buildButtons() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 8));
        bar.setBackground(BACKGROUND);

        JButton run = newButton("Run Simulation");
        JButton load = newButton("Load Config");
        JButton export = newButton("Export Results");
        run.addActionListener(e -> runSimulation());
        load.addActionListener(e -> loadConfig());
        export.addActionListener(e -> exportResults());

        patientBox = new JComboBox<String>();
        patientBox.setPreferredSize(new Dimension(190, 30));
        patientBox.addActionListener(e -> {
            if (!updatingBox && study != null && patientBox.getSelectedIndex() >= 0) {
                showPatient(patientBox.getSelectedIndex());
            }
        });

        JLabel label = new JLabel("Show patient:");
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT);
        statusLabel = new JLabel("Ready");
        statusLabel.setFont(LABEL_FONT);
        statusLabel.setForeground(TEXT);

        bar.add(run);
        bar.add(load);
        bar.add(export);
        bar.add(label);
        bar.add(patientBox);
        bar.add(statusLabel);
        return bar;
    }

    private JButton newButton(String text) {
        JButton b = new JButton(text);
        b.setFont(LABEL_FONT);
        b.setBackground(BUTTON);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    // actions

    // screen values -> Properties -> the same strict reader that is used for files
    private Properties readScreen() {
        Properties p = new Properties();
        for (Map.Entry<String, JTextField> e : fields.entrySet()) {
            p.setProperty(e.getKey(), e.getValue().getText().trim());
        }
        p.setProperty("modelType", String.valueOf(modelBox.getSelectedItem()));
        p.setProperty("route", String.valueOf(routeBox.getSelectedItem()));
        p.setProperty("solverType", String.valueOf(solverBox.getSelectedItem()));
        p.setProperty("effectType", String.valueOf(effectBox.getSelectedItem()));
        p.setProperty("delayedEffect", String.valueOf(delayedBox.isSelected()));
        p.setProperty("useLoadingDose", String.valueOf(loadingBox.isSelected()));
        p.setProperty("doseSearch", String.valueOf(searchBox.isSelected()));
        return p;
    }

    private void showSettings(SimulationConfig cfg) {
        Properties p = cfg.toProperties();
        for (Map.Entry<String, JTextField> e : fields.entrySet()) {
            e.getValue().setText(p.getProperty(e.getKey(), ""));
        }
        modelBox.setSelectedItem(cfg.modelType);
        routeBox.setSelectedItem(cfg.route);
        solverBox.setSelectedItem(cfg.solverType);
        effectBox.setSelectedItem(cfg.effectType);
        delayedBox.setSelected(cfg.delayedEffect);
        loadingBox.setSelected(cfg.useLoadingDose);
        searchBox.setSelected(cfg.doseSearch);
    }

    private void runSimulation() {
        try {
            SimulationConfig cfg = SimulationConfig.fromProperties(readScreen());
            SimulationValidator.validate(cfg);
            study = SimulationRunner.run(cfg);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        showStudy();
        statusLabel.setText("Done: " + study.patients.size() + " patient(s)");
    }

    private void showStudy() {
        updatingBox = true;
        patientBox.removeAllItems();
        patientTable.setRowCount(0);
        for (PatientMetrics m : study.metrics) {
            patientBox.addItem("Patient " + m.patient.id + " (" + f(m.patient.weightKg, 1) + " kg)");
            patientTable.addRow(new Object[] { m.patient.id, f(m.patient.weightKg, 2), f(m.patient.cl, 2),
                    f(m.patient.v, 2), f(m.cmax, 4), f(m.tmax, 2), f(m.auc, 2), f(m.halfLife, 2),
                    f(m.racc, 4), f(m.tWin, 2), f(m.pctWin, 2), f(m.pctTox, 2) });
        }
        patientBox.setSelectedIndex(0);
        updatingBox = false;

        reportArea.setText(ReportBuilder.build(study));
        reportArea.setCaretPosition(0);
        showPatient(0);
    }

    private static String f(double value, int digits) {
        if (Double.isNaN(value)) return "n/a";
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }

    // draws the curves of one patient. Patient 1 is already in memory, the others are simulated again.
    private void showPatient(int index) {
        Patient p = study.patients.get(index);
        SimulationResult r = (index == 0) ? study.shown : SimulationEngine.simulate(study.cfg, p, true);
        SolverComparison cmp = (index == 0) ? study.comparison : SolverComparison.run(study.cfg, p);
        drawConcentration(r);
        drawEffect(r);
        drawComparison(cmp, p);
    }

    // concentration graph with the therapeutic window as a shaded band and the doses as lines (spec 10)
    private void drawConcentration(SimulationResult r) {
        XYSeries series = new XYSeries(r.solverName);
        for (int i = 0; i < r.size(); i++) series.add(r.times[i], r.conc[i]);
        concData.removeAllSeries();
        concData.addSeries(series);

        SimulationConfig cfg = study.cfg;
        XYPlot plot = concChart.getXYPlot();
        plot.clearRangeMarkers();
        plot.clearDomainMarkers();

        IntervalMarker window = new IntervalMarker(cfg.cLow, cfg.cHigh);
        window.setPaint(Color.GREEN);
        window.setAlpha(0.25f);
        plot.addRangeMarker(window);

        BasicStroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] { 4f, 4f }, 0f);
        if (cfg.numDoses <= 200) {
            for (int k = 0; k < cfg.numDoses; k++) {
                plot.addDomainMarker(new ValueMarker(k * cfg.tauHours, Color.ORANGE, dashed));
            }
        }
        concChart.setTitle("Patient " + r.patient.id + ": concentration (green = therapeutic window, dashed = doses)");
    }

    private void drawEffect(SimulationResult r) {
        effectData.removeAllSeries();
        ceData.removeAllSeries();
        ceAxis.setVisible(false);

        if (r.effect == null) {
            effectChart.setTitle("No effect model selected");
            return;
        }
        XYSeries effect = new XYSeries("Effect");
        for (int i = 0; i < r.size(); i++) effect.add(r.times[i], r.effect[i]);
        effectData.addSeries(effect);
        effectChart.setTitle("Patient " + r.patient.id + ": effect");

        // show the effect-site concentration when the delayed response is used
        if (r.ce != null) {
            XYSeries ce = new XYSeries("Effect-site concentration Ce");
            for (int i = 0; i < r.size(); i++) ce.add(r.times[i], r.ce[i]);
            ceData.addSeries(ce);
            ceAxis.setVisible(true);
        }
    }

    private void drawComparison(SolverComparison cmp, Patient p) {
        errorData.removeAllSeries();
        StringBuilder text = new StringBuilder("Patient " + p.id + ", reference: " + cmp.referenceName + "\n");
        for (int i = 0; i < cmp.names.length; i++) {
            XYSeries series = new XYSeries(cmp.names[i]);
            for (int j = 0; j < cmp.times.length; j++) series.add(cmp.times[j], cmp.absErr[i][j]);
            errorData.addSeries(series);
            text.append(String.format(Locale.ROOT, "%s: max error = %.3e mg/L, RMSE = %.3e mg/L\n",
                    cmp.names[i], cmp.maxErr[i], cmp.rmse[i]));
        }
        comparisonArea.setText(text.toString());
    }

    private void loadConfig() {
        if (browserMode) {
            JOptionPane.showMessageDialog(this,
                    "Use the upload arrow in this Java window's title bar to choose a .properties file.");
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            SimulationConfig cfg = SimulationConfig.loadFromFile(chooser.getSelectedFile().getAbsolutePath());
            SimulationValidator.validate(cfg);
            showSettings(cfg);
            statusLabel.setText("Config loaded");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input file", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not read the file: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // saves the numbers and the graphs (spec 10 and 11)
    private void exportResults() {
        if (study == null) {
            JOptionPane.showMessageDialog(this, "Run a simulation first.");
            return;
        }
        String base;
        if (browserMode) {
            base = "/files/downloads/PharmaSim";
        } else {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            base = chooser.getSelectedFile().getAbsolutePath();
        }
        try {
            ResultExporter.exportAll(study, base);
            ImageIO.write(concChart.createBufferedImage(900, 550), "png", new File(base + "_concentration.png"));
            if (study.shown.effect != null) {
                ImageIO.write(effectChart.createBufferedImage(900, 550), "png", new File(base + "_effect.png"));
            }
            ImageIO.write(errorChart.createBufferedImage(900, 550), "png", new File(base + "_solver_error.png"));
            JOptionPane.showMessageDialog(this, browserMode
                    ? "Results exported to your browser's Downloads folder."
                    : "Results saved. File names start with:\n" + base);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Export error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        browserMode = args.length > 0 && "--browser".equals(args[0]);
        Color panelColor = new Color(11, 11, 30);
        Color surfaceColor = new Color(24, 24, 48);
        Color textColor = new Color(230, 245, 255);
        Color accentColor = new Color(124, 58, 237);
        UIManager.getDefaults().putDefaults(new Object[] {
                "Panel.background", panelColor, "Button.background", accentColor, "Button.foreground", Color.WHITE,
                "TextField.background", surfaceColor, "TextField.foreground", textColor,
                "TextArea.background", surfaceColor, "TextArea.foreground", new Color(182, 255, 59),
                "ComboBox.background", surfaceColor, "ComboBox.foreground", textColor,
                "Table.background", surfaceColor, "Table.foreground", textColor,
                "Table.selectionBackground", accentColor, "TabbedPane.selected", accentColor,
                "TabbedPane.foreground", textColor
        });
        StandardChartTheme chartTheme = new StandardChartTheme("PharmaSim");
        chartTheme.setChartBackgroundPaint(panelColor);
        chartTheme.setPlotBackgroundPaint(new Color(20, 20, 42));
        chartTheme.setAxisLabelPaint(textColor);
        chartTheme.setTickLabelPaint(new Color(180, 195, 220));
        chartTheme.setTitlePaint(new Color(0, 229, 255));
        ChartFactory.setChartTheme(chartTheme);
        javax.swing.SwingUtilities.invokeLater(() -> new PharmaSimGUI().setVisible(true));
    }
}
