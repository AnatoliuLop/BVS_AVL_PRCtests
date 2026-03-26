package aus.sem_proj_1.app;

import aus.sem_proj_1.domain.Person;
import aus.sem_proj_1.domain.PCRTest;
import aus.sem_proj_1.index.PCRIndexFacade;
import aus.sem_proj_1.io.GeneratePersonsCsv;
import aus.sem_proj_1.io.GeneratePcrTestsCsv;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

/** Swing GUI for WHO PCR system (ALL calls go strictly via PCRIndexFacade) */
public class PCRTestSwingGUI extends JFrame {

    private PCRIndexFacade facade;

    private static final long SEED = 42L;
    private static final int DEF_OSOB = 10000;
    private static final int DEF_TEST = 50000;

    private static final String CSV_DIR = "aus.sem_proj_1.csv";
    private static final String PERSONS_CSV = CSV_DIR + File.separator + "persons.csv";
    private static final String TESTS_CSV   = CSV_DIR + File.separator + "pcr_tests.csv";

    private JTabbedPane tabs;
    private JTextArea logArea;
    private JTextArea outArea;    
    private JLabel status;
    private JLabel created;
    
    private PrintStream originalOut;
    private PrintStream originalErr;

    // --- Tables tab widgets ---
    private PatientsTableModel patientsModel;
    private JTable patientsTable;
    private JTextField pfFilter;

    private TestsTableModel testsModel;
    private JTable testsTable;
    private JTextField tfPidFilter, tfOkresFilter, tfKrajFilter;
    private JCheckBox tfPosFilter;

    public PCRTestSwingGUI() {
        this.facade = new PCRIndexFacade();
        ensureCsvDir();
        initUI();
        hookConsoleToArea(); 
    }

    private void ensureCsvDir() {
        try { Files.createDirectories(Path.of(CSV_DIR)); } catch (IOException ignored) {}
    }

    private void initUI() {
        setTitle("WHO PCR TEST EVIDENCE SYSTEM");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 930);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10,10));

        add(createHeader(), BorderLayout.NORTH);

        tabs = new JTabbedPane();
        tabs.addTab(" Data", createDataPanel());
        tabs.addTab(" Tests & Persons", createTestsPanel());
        tabs.addTab(" Operations (1–21)", createOpsPanel());
        tabs.addTab(" Tables", createTablesPanel());     
        tabs.addTab(" Output", createOutputPanel());
        add(tabs, BorderLayout.CENTER);

        add(createFooter(), BorderLayout.SOUTH);

        log("GUI ready. Load or generate data.");
        printBanner();
        refreshTables(); 
    }

    private void printBanner() {
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║    WHO PCR TEST EVIDENCE SYSTEM — SWING GUI          ║");
        System.out.println("╚══════════════════════════════════════════════════════╝\n");
    }

    private JPanel createHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(44,62,80));
        p.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));

        JLabel title = new JLabel("WHO PCR TEST EVIDENCE SYSTEM ");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        status = new JLabel("Status: Ready");
        status.setFont(new Font("Arial", Font.PLAIN, 14));
        status.setForeground(new Color(236,240,241));

        created = new JLabel("Created by : Anatolii Lopatiuk");
        created.setFont(new Font("Arial", Font.PLAIN, 12));
        created.setForeground(new Color(236,240,241));
                
        p.add(title, BorderLayout.NORTH);
        p.add(status, BorderLayout.SOUTH);
        p.add(created, BorderLayout.LINE_END);
        return p;
    }

    // ==================== DATA TAB ====================
    private JScrollPane createDataPanel() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));

        // Generate
        JPanel gen = section("Generate demo CSV");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField fOs = new JTextField(String.valueOf(DEF_OSOB), 8);
        JTextField fTe = new JTextField(String.valueOf(DEF_TEST), 8);
        JButton bGen = new JButton("🔄 Generate");
        bGen.addActionListener(e -> {
            try {
                int os = Integer.parseInt(fOs.getText());
                int te = Integer.parseInt(fTe.getText());
                generateData(os, te);
            } catch (NumberFormatException ex) {
                error("Invalid number.");
            }
        });
        row.add(new JLabel("persons:")); row.add(fOs);
        row.add(new JLabel("tests:"));   row.add(fTe);
        row.add(bGen);
        gen.add(row);

        // Load
        JPanel load = section("Load from CSV");
        JButton bLoad = new JButton("Load CSV");
        bLoad.addActionListener(e -> loadData());
        load.add(bLoad);

        // Stats
        JPanel stats = section("Stats");
        JTextArea tStats = new JTextArea(8, 50);
        tStats.setEditable(false);
        JScrollPane spStats = new JScrollPane(tStats);
        JButton bStats = new JButton("Show stats");
        bStats.addActionListener(e ->
            tStats.setText("Persons: " + facade.getOsoby().getPocet() + "\n" +
                           "Tests:   " + facade.getTestyByCode().getPocet() + "\n" +
                           "AVL height (persons): " + facade.getOsoby().getVyska() + "\n" +
                           "AVL height (tests):   " + facade.getTestyByCode().getVyska() + "\n")
        );
        stats.add(bStats); stats.add(spStats);

        root.add(gen);
        root.add(Box.createRigidArea(new Dimension(0,10)));
        root.add(load);
        root.add(Box.createRigidArea(new Dimension(0,10)));
        root.add(stats);
        root.add(Box.createVerticalGlue());

        JScrollPane sp = new JScrollPane(root);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    // ==================== TESTS/PERSONS TAB (OP1/OP18/OP19/OP20/OP21) ====================
    private JScrollPane createTestsPanel() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));

        // OP1 insert test
        JPanel op1 = section("OP1: Insert PCR test");
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4,4,4,4);
        g.anchor = GridBagConstraints.WEST;

        JTextField fPac = new JTextField(18);
        JTextField fCode= new JTextField(12);
        JTextField fWork= new JTextField(10);
        JTextField fOk  = new JTextField(10);
        JTextField fKr  = new JTextField(10);
        JCheckBox chPos = new JCheckBox("Positive");
        JTextField fVal = new JTextField(10);
        JTextField fNote= new JTextField(18);

        addRow(form, g, 0, "Patient ID:", fPac);
        addRow(form, g, 1, "Test code:",  fCode);
        addRow(form, g, 2, "Workplace:",  fWork);
        addRow(form, g, 3, "District:",   fOk);
        addRow(form, g, 4, "Region:",     fKr);
        g.gridx=0; g.gridy=5; g.gridwidth=2; form.add(chPos, g); g.gridwidth=1;
        addRow(form, g, 6, "Value:",      fVal);
        addRow(form, g, 7, "Note:",       fNote);

        JButton bIns = new JButton("➕ Insert");
        bIns.addActionListener(e -> {
            try {
                PCRTest t = new PCRTest(
                        LocalDateTime.now(),
                        fPac.getText().trim(),
                        Integer.parseInt(fCode.getText().trim()),
                        Integer.parseInt(fWork.getText().trim()),
                        Integer.parseInt(fOk.getText().trim()),
                        Integer.parseInt(fKr.getText().trim()),
                        chPos.isSelected(),
                        Double.parseDouble(fVal.getText().trim()),
                        fNote.getText().trim()
                );
                facade.op1_vlozTest(t);
                info("Test inserted: " + t.getTestCode());
                log("Inserted test " + t.getTestCode());
                tabs.setSelectedIndex(4); // Output
                clear(op1, fPac,fCode,fWork,fOk,fKr,fVal,fNote); chPos.setSelected(false);
                refreshTables(); 
            } catch (Exception ex) {
                error("Insert failed: " + ex.getMessage());
            }
        });
        op1.add(form); op1.add(bIns);

        // OP18 find by code
        JPanel op18 = section("OP18: Find test by code");
        JPanel sr = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField fSearch = new JTextField(14);
        JButton bFind = new JButton("🔍 Find");
        JTextArea result = new JTextArea(8, 60);
        result.setEditable(false);
        JScrollPane rsp = new JScrollPane(result);
        bFind.addActionListener(e -> {
            try {
                int code = Integer.parseInt(fSearch.getText().trim());
                PCRTest t = facade.op18_najdiTestPodlaKodu(code);
                result.setText(t != null ? t.toDetailString() : "Not found.");
                log("OP18 find code=" + code + " -> " + (t != null ? "FOUND" : "NOT FOUND"));
                if (t != null) {
                    System.out.println("\n[GUI] OP18 immediate details:");
                    System.out.println(t.toDetailString());
                    tabs.setSelectedIndex(4);
                }
            } catch (NumberFormatException ex) {
                error("Enter numeric test code.");
            }
        });
        sr.add(new JLabel("code:")); sr.add(fSearch); sr.add(bFind);
        op18.add(sr); op18.add(rsp);

        // OP19 insert person
        JPanel op19 = section("OP19: Insert person");
        JTextField pName = new JTextField(10);
        JTextField pSur  = new JTextField(12);
        JTextField pDob  = new JTextField(10);
        JTextField pId   = new JTextField(14);
        JButton bP = new JButton("+ Insert person");
        bP.addActionListener(e -> {
            try {
                Person ps = new Person(pName.getText().trim(), pSur.getText().trim(),
                        LocalDate.parse(pDob.getText().trim()), pId.getText().trim());
                boolean ok = facade.op19_vlozOsobu(ps);
                info(ok ? "Person inserted." : "Person already exists.");
                log("OP19 -> " + (ok ? "inserted" : "already exists"));
                tabs.setSelectedIndex(4);
                refreshTables(); 
            } catch (Exception ex) {
                error("Bad date or data: " + ex.getMessage());
            }
        });
        op19.add(row(pName, "Name:" , pSur, "Surname:", pDob, "DOB yyyy-MM-dd:", pId, "ID:"));
        op19.add(bP);

        // OP20 delete test
        JPanel op20 = section("OP20: Delete test by code");
        JTextField dCode = new JTextField(12);
        JButton bDelT = new JButton("- Delete test");
        bDelT.addActionListener(e -> {
            try {
                int code = Integer.parseInt(dCode.getText().trim());
                boolean ok = facade.op20_vymazTest(code);
                info(ok ? "Test deleted." : "Test not found.");
                log("OP20 -> " + (ok ? "deleted" : "not found"));
                tabs.setSelectedIndex(4);
                refreshTables();
            } catch (NumberFormatException ex) {
                error("Enter numeric test code.");
            }
        });
        op20.add(row(dCode, "code:"));
        op20.add(bDelT);

        // OP21 delete person
        JPanel op21 = section("OP21: Delete person (with all tests)");
        JTextField dPid = new JTextField(14);
        JButton bDelP = new JButton("🗑 Delete person");
        bDelP.addActionListener(e -> {
            boolean ok = facade.op21_vymazOsobu(dPid.getText().trim());
            info(ok ? "Person deleted." : "Person not found.");
            log("OP21 -> " + (ok ? "deleted" : "not found"));
            tabs.setSelectedIndex(4);
            refreshTables(); 
        });
        op21.add(row(dPid, "patient ID:"));
        op21.add(bDelP);

        root.add(op1);
        root.add(Box.createRigidArea(new Dimension(0,8)));
        root.add(op18);
        root.add(Box.createRigidArea(new Dimension(0,8)));
        root.add(op19);
        root.add(Box.createRigidArea(new Dimension(0,8)));
        root.add(op20);
        root.add(Box.createRigidArea(new Dimension(0,8)));
        root.add(op21);
        root.add(Box.createVerticalGlue());

        JScrollPane sp = new JScrollPane(root);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    // ==================== OPERATIONS TAB (buttons for 1–21) ====================
    private JScrollPane createOpsPanel() {
        JPanel root = new JPanel(new GridLayout(0, 2, 10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));

        root.add(opButton("1) Insert test", this::insertTestDialog));
        root.add(opButton("2) Find test for patient", () -> {
            int code = askInt("Test code:");
            String pid = askStr("Patient ID:");
            facade.op2_najdiTestPrePacienta(code, pid);
            log("OP2 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("3) All tests of patient", () -> {
            String pid = askStr("Patient ID:");
            facade.op3_vypisVsetkyTestyPacienta(pid);
            log("OP3 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("4) Positive tests in district", () -> {
            int okres = askInt("District code:");
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op4_pozitivneTestyVOkrese(okres, od, do_);
            log("OP4 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("5) All tests in district", () -> {
            int okres = askInt("District code:");
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op5_vsetkyTestyVOkrese(okres, od, do_);
            log("OP5 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("6) Positive tests in region", () -> {
            int kraj = askInt("Region code:");
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op6_pozitivneTestyVKraji(kraj, od, do_);
            log("OP6 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("7) All tests in region", () -> {
            int kraj = askInt("Region code:");
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op7_vsetkyTestyVKraji(kraj, od, do_);
            log("OP7 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("8) Positive tests (country)", () -> {
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op8_pozitivneTesty(od, do_);
            log("OP8 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("9) All tests (country)", () -> {
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op9_vsetkyTesty(od, do_);
            log("OP9 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("10) Sick in district (at date)", () -> {
            int okres = askInt("District code:");
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op10_choreOsobyVOkrese(okres, d, x);
            log("OP10 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("11) Sick in district (by value)", () -> {
            int okres = askInt("District code:");
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op11_choreOsobyVOkresePoHodnote(okres, d, x);
            log("OP11 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("12) Sick in region (at date)", () -> {
            int kraj = askInt("Region code:");
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op12_choreOsobyVKraji(kraj, d, x);
            log("OP12 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("13) Sick (country, at date)", () -> {
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op13_choreOsoby(d, x);
            log("OP13 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("14) One sick per district (max value)", () -> {
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op14_naChorejaOsobaZKazdehoOkresu(d, x);
            log("OP14 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("15) District ranking by sick", () -> {
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op15_okresyPodlaPoctuChorych(d, x);
            log("OP15 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("16) Region ranking by sick", () -> {
            LocalDate d = askDate("Date (yyyy-MM-dd):");
            int x = askInt("X days:");
            facade.op16_krajePodlaPoctuChorych(d, x);
            log("OP16 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("17) Tests at workplace", () -> {
            int wp = askInt("Workplace ID:");
            LocalDateTime od = askDt("From (yyyy-MM-ddTHH:mm:ss):");
            LocalDateTime do_ = askDt("To   (yyyy-MM-ddTHH:mm:ss):");
            facade.op17_testyNaPracovisku(wp, od, do_);
            log("OP17 done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("18) Find test by code (print)", () -> {
            int code = askInt("Test code:");
            facade.op18_vypisTest(code);
            log("OP18 print variant done.");
            tabs.setSelectedIndex(4);
        }));
        root.add(opButton("19) Insert person", () -> {
            String id = askStr("Patient ID:");
            String nm = askStr("Name:");
            String sn = askStr("Surname:");
            LocalDate dob = askDate("DOB (yyyy-MM-dd):");
            boolean ok = facade.op19_vlozOsobu(new Person(nm, sn, dob, id));
            log("OP19 -> " + (ok ? "inserted" : "already exists"));
            tabs.setSelectedIndex(4);
            refreshTables();
        }));
        root.add(opButton("20) Delete test", () -> {
            int code = askInt("Test code:");
            boolean ok = facade.op20_vymazTest(code);
            log("OP20 -> " + (ok ? "deleted" : "not found"));
            tabs.setSelectedIndex(4);
            refreshTables();
        }));
        root.add(opButton("21) Delete person (+tests)", () -> {
            String id = askStr("Patient ID:");
            boolean ok = facade.op21_vymazOsobu(id);
            log("OP21 -> " + (ok ? "deleted" : "not found"));
            tabs.setSelectedIndex(4);
            refreshTables();
        }));

        JScrollPane sp = new JScrollPane(root);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    // ==================== TABLES TAB (новая) ====================
    private JScrollPane createTablesPanel() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));

        // --- Patients panel ---
        JPanel pPanel = section("Patients (live view)");
        JPanel pf = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pfFilter = new JTextField(24);
        JButton pfApply = new JButton("Filter");
        JButton pfClear = new JButton("Clear");
        JButton pfRefresh = new JButton("Refresh");
        pf.add(new JLabel("Filter (ID/Name/Surname):"));
        pf.add(pfFilter); pf.add(pfApply); pf.add(pfClear); pf.add(pfRefresh);
        patientsModel = new PatientsTableModel();
        patientsTable = new JTable(patientsModel);
        patientsTable.setAutoCreateRowSorter(true);
        JScrollPane pScroll = new JScrollPane(patientsTable);
        pPanel.add(pf);
        pPanel.add(pScroll);

        TableRowSorter<PatientsTableModel> pSorter = new TableRowSorter<>(patientsModel);
        patientsTable.setRowSorter(pSorter);

        pfApply.addActionListener(e -> {
            String txt = pfFilter.getText().trim().toLowerCase();
            if (txt.isEmpty()) {
                pSorter.setRowFilter(null);
            } else {
                pSorter.setRowFilter(new RowFilter<PatientsTableModel, Integer>() {
                    @Override
                    public boolean include(Entry<? extends PatientsTableModel, ? extends Integer> entry) {
                        for (int c = 0; c < patientsModel.getColumnCount(); c++) {
                            Object v = entry.getStringValue(c);
                            if (v != null && v.toString().toLowerCase().contains(txt)) return true;
                        }
                        return false;
                    }
                });
            }
        });
        pfClear.addActionListener(e -> { pfFilter.setText(""); pSorter.setRowFilter(null); });
        pfRefresh.addActionListener(e -> refreshTables());

     
        JPopupMenu pMenu = new JPopupMenu();
        JMenuItem miDelPerson = new JMenuItem("Delete person (+tests) [OP21]");
        JMenuItem miListTests = new JMenuItem("List all tests [OP3]");
        pMenu.add(miDelPerson);
        pMenu.add(miListTests);

        patientsTable.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { maybeShow(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShow(e); }
            private void maybeShow(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int row = patientsTable.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        patientsTable.setRowSelectionInterval(row, row);
                        pMenu.show(patientsTable, e.getX(), e.getY());
                    }
                }
            }
        });

        miDelPerson.addActionListener(e -> {
            int viewRow = patientsTable.getSelectedRow();
            if (viewRow < 0) return;
            int modelRow = patientsTable.convertRowIndexToModel(viewRow);
            String pid = (String) patientsModel.getValueAt(modelRow, 0);
            int ok = JOptionPane.showConfirmDialog(this, "Delete person "+pid+" and all tests?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                boolean res = facade.op21_vymazOsobu(pid);
                info(res ? "Person deleted." : "Person not found.");
                tabs.setSelectedIndex(4);
                refreshTables();
            }
        });

        miListTests.addActionListener(e -> {
            int viewRow = patientsTable.getSelectedRow();
            if (viewRow < 0) return;
            int modelRow = patientsTable.convertRowIndexToModel(viewRow);
            String pid = (String) patientsModel.getValueAt(modelRow, 0);
            facade.op3_vypisVsetkyTestyPacienta(pid);
            tabs.setSelectedIndex(4);
        });

        // --- Tests panel ---
        JPanel tPanel = section("PCR Tests (live view)");
        JPanel tf = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tfPidFilter = new JTextField(12);
        tfOkresFilter = new JTextField(6);
        tfKrajFilter  = new JTextField(6);
        tfPosFilter   = new JCheckBox("Positive only");
        JButton tfApply = new JButton("Filter");
        JButton tfClear = new JButton("Clear");
        JButton tfRefresh = new JButton("Refresh");
        tf.add(new JLabel("PatientID:")); tf.add(tfPidFilter);
        tf.add(new JLabel("District:"));  tf.add(tfOkresFilter);
        tf.add(new JLabel("Region:"));    tf.add(tfKrajFilter);
        tf.add(tfPosFilter); tf.add(tfApply); tf.add(tfClear); tf.add(tfRefresh);

        testsModel = new TestsTableModel();
        testsTable = new JTable(testsModel);
        testsTable.setAutoCreateRowSorter(true);
        JScrollPane tScroll = new JScrollPane(testsTable);
        tPanel.add(tf); tPanel.add(tScroll);

        
        TableRowSorter<TestsTableModel> tSorter = new TableRowSorter<>(testsModel);
        testsTable.setRowSorter(tSorter);
        tfApply.addActionListener(e -> applyTestsFilter(tSorter));
        tfClear.addActionListener(e -> {
            tfPidFilter.setText(""); tfOkresFilter.setText(""); tfKrajFilter.setText(""); tfPosFilter.setSelected(false);
            tSorter.setRowFilter(null);
        });
        tfRefresh.addActionListener(e -> refreshTables());

        
        JPopupMenu tMenu = new JPopupMenu();
        JMenuItem miDelTest = new JMenuItem("Delete test [OP20]");
        JMenuItem miShowTest= new JMenuItem("Show test (OP18 print)");
        tMenu.add(miDelTest);
        tMenu.add(miShowTest);

        testsTable.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { maybeShow(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShow(e); }
            private void maybeShow(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int row = testsTable.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        testsTable.setRowSelectionInterval(row, row);
                        tMenu.show(testsTable, e.getX(), e.getY());
                    }
                }
            }
        });

        miDelTest.addActionListener(e -> {
            int vrow = testsTable.getSelectedRow();
            if (vrow < 0) return;
            int mrow = testsTable.convertRowIndexToModel(vrow);
            int code = (int) testsModel.getValueAt(mrow, 0);
            int ok = JOptionPane.showConfirmDialog(this, "Delete test "+code+"?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                boolean res = facade.op20_vymazTest(code);
                info(res ? "Test deleted." : "Test not found.");
                tabs.setSelectedIndex(4);
                refreshTables();
            }
        });

        miShowTest.addActionListener(e -> {
            int vrow = testsTable.getSelectedRow();
            if (vrow < 0) return;
            int mrow = testsTable.convertRowIndexToModel(vrow);
            int code = (int) testsModel.getValueAt(mrow, 0);
            facade.op18_vypisTest(code);
            tabs.setSelectedIndex(4);
        });

        root.add(pPanel);
        root.add(Box.createRigidArea(new Dimension(0,10)));
        root.add(tPanel);
        root.add(Box.createVerticalGlue());

        return new JScrollPane(root);
    }

    private void applyTestsFilter(TableRowSorter<TestsTableModel> sorter) {
        final String pid = tfPidFilter.getText().trim().toLowerCase();
        final String okr = tfOkresFilter.getText().trim();
        final String kraj = tfKrajFilter.getText().trim();
        final boolean posOnly = tfPosFilter.isSelected();

        sorter.setRowFilter(new RowFilter<TestsTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TestsTableModel, ? extends Integer> e) {
                String cPid = e.getStringValue(1).toLowerCase();
                String cOk  = e.getStringValue(4);
                String cKr  = e.getStringValue(5);
                String cPos = e.getStringValue(6);
                if (!pid.isEmpty() && !cPid.contains(pid)) return false;
                if (!okr.isEmpty()) {
                    try { if (Integer.parseInt(cOk) != Integer.parseInt(okr)) return false; }
                    catch (Exception ex) { return false; }
                }
                if (!kraj.isEmpty()) {
                    try { if (Integer.parseInt(cKr) != Integer.parseInt(kraj)) return false; }
                    catch (Exception ex) { return false; }
                }
                if (posOnly && !"true".equalsIgnoreCase(cPos)) return false;
                return true;
            }
        });
    }

    // ==================== OUTPUT TAB ====================
    private JScrollPane createOutputPanel() {
        outArea = new JTextArea(26, 100);
        outArea.setEditable(false);
        outArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane sp = new JScrollPane(outArea);
        sp.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        return sp;
    }

    // ---------- helpers UI ----------
    private JPanel section(String title) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY,1),
                title, TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14)
        ));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private void addRow(JPanel panel, GridBagConstraints g, int row, String label, JComponent comp) {
        g.gridx=0; g.gridy=row; panel.add(new JLabel(label), g);
        g.gridx=1; panel.add(comp, g);
    }

    private JPanel row(JTextField f1, String l1) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT));
        r.add(new JLabel(l1)); r.add(f1);
        return r;
    }
    private JPanel row(JTextField f1, String l1, JTextField f2, String l2,
                       JTextField f3, String l3, JTextField f4, String l4) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT));
        r.add(new JLabel(l1)); r.add(f1);
        r.add(new JLabel(l2)); r.add(f2);
        r.add(new JLabel(l3)); r.add(f3);
        r.add(new JLabel(l4)); r.add(f4);
        return r;
    }

    private JButton opButton(String title, Runnable action) {
        JButton b = new JButton(title);
        b.addActionListener(e -> {
            try { action.run(); }
            catch (Exception ex) { error("Error: " + ex.getMessage()); }
        });
        return b;
    }

    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + LocalDateTime.now() + "] " + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    private void setStatus(String s) {
        SwingUtilities.invokeLater(() -> status.setText("Status: " + s));
    }
    private void info(String m) { JOptionPane.showMessageDialog(this, m, "Info", JOptionPane.INFORMATION_MESSAGE); }
    private void error(String m) { JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE); log("❌ " + m); }

    private JPanel createFooter() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        JLabel ll = new JLabel("📋 Log:");
        ll.setFont(new Font("Arial", Font.BOLD, 12));
        logArea = new JTextArea(6,50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane sp = new JScrollPane(logArea);
        p.add(ll, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    // ---------- Console hook ----------
    private void hookConsoleToArea() {
        originalOut = System.out;
        originalErr = System.err;
        GuiPrintStream gpsOut = new GuiPrintStream(outArea, originalOut);
        GuiPrintStream gpsErr = new GuiPrintStream(outArea, originalErr);
        System.setOut(gpsOut);
        System.setErr(gpsErr);
    }

    
    public static class GuiPrintStream extends PrintStream {
        private final JTextArea target;
        private final PrintStream tee;

        public GuiPrintStream(JTextArea target, PrintStream tee) {
            super(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
            this.target = target;
            this.tee = tee;
        }

        @Override public void println(String x) {
            tee.println(x);
            append(x + "\n");
        }
        @Override public void print(String s) {
            tee.print(s);
            append(s);
        }
        @Override public void println(Object obj) {
            String s = String.valueOf(obj);
            tee.println(s);
            append(s + "\n");
        }
        @Override public void println() {
            tee.println();
            append("\n");
        }
        private void append(String s) {
            SwingUtilities.invokeLater(() -> {
                target.append(s);
                target.setCaretPosition(target.getDocument().getLength());
            });
        }
    }

    // ---------- Data ops ----------
    private void generateData(int persons, int tests) {
        new Thread(() -> {
            try {
                setStatus("Generating...");
                log("Generating CSV...");
                new GeneratePersonsCsv(SEED).generuj(persons, new File(PERSONS_CSV));
                List<String> ids = loadIds(PERSONS_CSV);
                new GeneratePcrTestsCsv(SEED).generuj(ids, tests, new File(TESTS_CSV));
                log("CSV generated at " + CSV_DIR);
                System.out.println("✓ Files written:");
                System.out.println("  - " + new File(PERSONS_CSV).getAbsolutePath());
                System.out.println("  - " + new File(TESTS_CSV).getAbsolutePath());
                setStatus("Done");
                SwingUtilities.invokeLater(() -> {
                    if (JOptionPane.showConfirmDialog(this,
                            "CSV generated. Load into memory now?",
                            "Generation finished", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        loadData();
                        tabs.setSelectedIndex(4);
                    }
                });
            } catch (Exception ex) {
                error("Generation failed: " + ex.getMessage());
            }
        }).start();
    }

    private void loadData() {
        new Thread(() -> {
            try {
                setStatus("Loading..."); log("Loading CSV...");
                File pf = new File(PERSONS_CSV);
                File tf = new File(TESTS_CSV);
                if (!pf.exists() || !tf.exists()) { error("CSV files not found in " + CSV_DIR); return; }

                facade = new PCRIndexFacade();

                int persons = loadPersons(pf);
                int tests   = loadTests(tf);
                log("Loaded: " + persons + " persons, " + tests + " tests.");
                setStatus("Loaded");
                System.out.println("\n=== SYSTEM STATS ===");
                System.out.println("Persons: " + facade.getOsoby().getPocet());
                System.out.println("Tests:   " + facade.getTestyByCode().getPocet());
                System.out.println("AVL height (persons): " + facade.getOsoby().getVyska());
                System.out.println("AVL height (tests):   " + facade.getTestyByCode().getVyska());
                tabs.setSelectedIndex(4);
                refreshTables();

                SwingUtilities.invokeLater(() ->
                        info("Loaded\nPersons: " + persons + "\nTests: " + tests));

            } catch (Exception ex) {
                error("Load failed: " + ex.getMessage());
            }
        }).start();
    }

    private List<String> loadIds(String csv) throws IOException {
        List<String> ids = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csv))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(";");
                if (p.length >= 4) ids.add(p[3].trim());
            }
        }
        return ids;
    }

    private int loadPersons(File file) throws IOException {
        int n = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(";");
                if (p.length < 4) continue;
                Person osoba = new Person(p[0].trim(), p[1].trim(),
                        LocalDate.parse(p[2].trim()), p[3].trim());
                facade.op19_vlozOsobu(osoba);
                n++;
            }
        }
        return n;
    }

    private int loadTests(File file) throws IOException {
        int n = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(";");
                if (p.length < 9) continue;
                PCRTest t = new PCRTest(
                        LocalDateTime.parse(p[0].trim()),
                        p[1].trim(),
                        Integer.parseInt(p[2].trim()),
                        Integer.parseInt(p[3].trim()),
                        Integer.parseInt(p[4].trim()),
                        Integer.parseInt(p[5].trim()),
                        Boolean.parseBoolean(p[6].trim()),
                        Double.parseDouble(p[7].trim()),
                        p.length > 8 ? p[8].trim() : ""
                );
                facade.op1_vlozTest(t);
                n++;
            }
        }
        return n;
    }

    // ---------- small input helpers ----------
    private String askStr(String prompt) {
        String s = JOptionPane.showInputDialog(this, prompt);
        if (s == null) throw new RuntimeException("Cancelled");
        return s.trim();
    }
    private int askInt(String prompt) {
        return Integer.parseInt(askStr(prompt));
    }
    private LocalDate askDate(String prompt) {
        return LocalDate.parse(askStr(prompt));
    }
    private LocalDateTime askDt(String prompt) {
        return LocalDateTime.parse(askStr(prompt));
    }
    private void insertTestDialog() {
        JTextField pid = new JTextField();
        JTextField code= new JTextField();
        JTextField wp  = new JTextField();
        JTextField ok  = new JTextField();
        JTextField kr  = new JTextField();
        JCheckBox pos  = new JCheckBox("Positive");
        JTextField val = new JTextField();
        JTextField note= new JTextField();

        JPanel p = new JPanel(new GridLayout(0,2,6,6));
        p.add(new JLabel("Patient ID:")); p.add(pid);
        p.add(new JLabel("Test code:"));  p.add(code);
        p.add(new JLabel("Workplace:"));  p.add(wp);
        p.add(new JLabel("District:"));   p.add(ok);
        p.add(new JLabel("Region:"));     p.add(kr);
        p.add(new JLabel("Value:"));      p.add(val);
        p.add(new JLabel("Note:"));       p.add(note);
        p.add(new JLabel("Result:"));     p.add(pos);

        int res = JOptionPane.showConfirmDialog(this, p, "Insert test (OP1)", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            try {
                PCRTest t = new PCRTest(
                        LocalDateTime.now(),
                        pid.getText().trim(),
                        Integer.parseInt(code.getText().trim()),
                        Integer.parseInt(wp.getText().trim()),
                        Integer.parseInt(ok.getText().trim()),
                        Integer.parseInt(kr.getText().trim()),
                        pos.isSelected(),
                        Double.parseDouble(val.getText().trim()),
                        note.getText().trim()
                );
                facade.op1_vlozTest(t);
                info("Inserted test " + t.getTestCode());
                log("OP1 inserted test " + t.getTestCode());
                tabs.setSelectedIndex(4);
                refreshTables();
            } catch (Exception ex) {
                error("Insert failed: " + ex.getMessage());
            }
        }
    }

    private void clear(JPanel panel, JTextField... fields) {
        for (JTextField f : fields) f.setText("");
    }

    // ---------- Live data extraction from AVL  ----------
    private <K extends Comparable<K>, V> List<Map.Entry<K, V>> dumpTree(aus.sem_proj_1.AVLStrom<K, V> tree) {
        List<Map.Entry<K, V>> out = new ArrayList<>();
        K min = tree.najdiMinimum();
        if (min == null) return out;
        K max = tree.najdiMaximum();
        for (Map.Entry<K, V> e : tree.intervalovyHlad(min, max)) out.add(e);
        return out;
    }

    private List<Person> getAllPersons() {
        return dumpTree(facade.getOsoby()).stream().map(Map.Entry::getValue).collect(Collectors.toList());
    }
    private List<PCRTest> getAllTests() {
        return dumpTree(facade.getTestyByCode()).stream().map(Map.Entry::getValue).collect(Collectors.toList());
    }

    private void refreshTables() {
        SwingUtilities.invokeLater(() -> {
            if (patientsModel != null) {
                patientsModel.setData(getAllPersons());
            }
            if (testsModel != null) {
                testsModel.setData(getAllTests());
            }
        });
    }

    // ---------- Table models ----------
    private static class PatientsTableModel extends AbstractTableModel {
        private final String[] cols = {"PatientID", "Name", "Surname", "DOB", "TestsCount"};
        private List<Person> data = new ArrayList<>();

        public void setData(List<Person> d) { this.data = new ArrayList<>(d); fireTableDataChanged(); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override public Object getValueAt(int r, int c) {
            Person p = data.get(r);
            switch (c) {
                case 0: return p.getPacientId();
                case 1: return p.getMeno();
                case 2: return p.getPriezvisko();
                case 3: return p.getDatumNarodenia();
                case 4: return p.getTestsByTime().getPocet();
                default: return "";
            }
        }
        @Override public Class<?> getColumnClass(int c) {
            return (c==4) ? Integer.class : String.class;
        }
    }

    private static class TestsTableModel extends AbstractTableModel {
        private final String[] cols = {"Code","PatientID","DateTime","Workplace","District","Region","Positive","Value","Note"};
        private List<PCRTest> data = new ArrayList<>();
        public void setData(List<PCRTest> d) { this.data = new ArrayList<>(d); fireTableDataChanged(); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override public Object getValueAt(int r, int c) {
            PCRTest t = data.get(r);
            switch (c) {
                case 0: return t.getTestCode();
                case 1: return t.getPacientId();
                case 2: return t.getDatumCasTestu().toString();
                case 3: return t.getPracoviskoId();
                case 4: return t.getOkresKod();
                case 5: return t.getKrajKod();
                case 6: return t.isVysledok();
                case 7: return t.getHodnota();
                case 8: return t.getPoznamka();
                default: return "";
            }
        }

        @Override public Class<?> getColumnClass(int c) {
            switch (c) {
                case 0: case 3: case 4: case 5: return Integer.class;
                case 6: return Boolean.class;
                case 7: return Double.class;
                default: return String.class;
            }
        }
    }

    // ==================== main ====================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            PCRTestSwingGUI gui = new PCRTestSwingGUI();
            gui.setVisible(true);
        });
    }
}
