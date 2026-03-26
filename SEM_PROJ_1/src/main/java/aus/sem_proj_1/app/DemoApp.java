package aus.sem_proj_1.app;

import aus.sem_proj_1.domain.Person;
import aus.sem_proj_1.domain.PCRTest;
import aus.sem_proj_1.index.PCRIndexFacade;
import aus.sem_proj_1.io.GeneratePersonsCsv;
import aus.sem_proj_1.io.GeneratePcrTestsCsv;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Console demo app — demonstrates all 21 operations using the facade only.
 * CSV is read/written under folder "aus.sem_proj_1.csv" (auto-created).
 */
public class DemoApp {

    private PCRIndexFacade facade;
    private final Scanner scanner;

    private static final long SEED = 42L;
    private static final int POCET_OSOB = 20;
    private static final int POCET_TESTOV = 50;

    // CSV folder under project root:
    private static final String CSV_DIR = "src/main/java/aus/sem_proj_1/csv";
    private static final String PERSONS_CSV = CSV_DIR + File.separator + "persons.csv";
    private static final String TESTS_CSV   = CSV_DIR + File.separator + "pcr_tests.csv";


    public DemoApp() {
        this.facade = new PCRIndexFacade();
        this.scanner = new Scanner(System.in);
        ensureCsvDir();
    }

    private void ensureCsvDir() {
        try {
            Files.createDirectories(Path.of(CSV_DIR));
            System.out.println("CSV dir ensured: " + Path.of(CSV_DIR).toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Cannot create CSV dir: " + e.getMessage());
        }
    }


    public void run() {
        System.out.println("????????????????????????????????????????????????????????");
        System.out.println("?    WHO PCR TEST EVIDENCE SYSTEM — CONSOLE DEMO      ?");
        System.out.println("????????????????????????????????????????????????????????\n");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readChoice();

            switch (choice) {
                case 1 -> generateData();
                case 2 -> loadData();
                case 3 -> demoAllOperations();
                case 4 -> exportData();
                case 5 -> facade.vypisStatistiky();
                case 0 -> {
                    running = false;
                    System.out.println("Exiting...");
                }
                default -> System.out.println("Invalid choice!");
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("??????????????????????????????????????");
        System.out.println("?              MAIN MENU             ?");
        System.out.println("??????????????????????????????????????");
        System.out.println("?  1. Generate test data             ?");
        System.out.println("?  2. Load data from CSV             ?");
        System.out.println("?  3. Demonstrate all 21 operations  ?");
        System.out.println("?  4. Export current data to CSV     ?");
        System.out.println("?  5. Show stats                     ?");
        System.out.println("?  0. Exit                           ?");
        System.out.println("??????????????????????????????????????");
        System.out.print("Your choice: ");
    }

    private int readChoice() {
        try { return Integer.parseInt(scanner.nextLine().trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    // =================== 1) GENERATION ===================
   private void generateData() {
    System.out.println("\n=== GENERATING TEST DATA ===");
    System.out.printf("Generating %d persons and %d tests (seed=%d)...%n",
            POCET_OSOB, POCET_TESTOV, SEED);

    File personsFile = new File(PERSONS_CSV);
    File testsFile   = new File(TESTS_CSV);

    try {
        // 1) Persons
        new GeneratePersonsCsv(SEED).generuj(POCET_OSOB, personsFile);

        // 2) Tests
        List<String> pacientIds = loadPacientIds(PERSONS_CSV);
        new GeneratePcrTestsCsv(SEED).generuj(pacientIds, POCET_TESTOV, testsFile);

        // 3) Sanity
        long linesPersons = countDataLines(personsFile);
        long linesTests   = countDataLines(testsFile);

        System.out.println("? Files written:");
        System.out.printf("  - %s (lines: %d)%n", personsFile.getAbsolutePath(), linesPersons);
        System.out.printf("  - %s (lines: %d)%n", testsFile.getAbsolutePath(),   linesTests);

        if (linesTests != POCET_TESTOV) {
            System.out.println("! WARNING: tests.csv lines != requested count. " +
                               "Did the generator ignore the output path? Check GeneratePcrTestsCsv.");
        }

        System.out.print("\nLoad data into memory now? (y/n): ");
        String ans = scanner.nextLine().trim();
        if (ans.equalsIgnoreCase("y")) loadData();

    } catch (IOException e) {
        System.err.println("✗ Generation error: " + e.getMessage());
        e.printStackTrace();
    }
}

private long countDataLines(File f) {
    try (BufferedReader br = new BufferedReader(new FileReader(f))) {
        long n = 0;
        String line;
        boolean headerSkipped = false;
        while ((line = br.readLine()) != null) {
            if (!headerSkipped) { headerSkipped = true; continue; }
            if (!line.isEmpty()) n++;
        }
        return n;
    } catch (IOException e) {
        return -1;
    }
}

    private List<String> loadPacientIds(String csvFile) throws IOException {
        List<String> ids = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(";");
                if (parts.length >= 4) ids.add(parts[3].trim());
            }
        }
        return ids;
    }

    // =================== 2) LOAD FROM CSV ===================
    private void loadData() {
        System.out.println("\n=== LOADING DATA ===");

        ensureCsvDir();

        File personsFile = new File(PERSONS_CSV);
        File testsFile   = new File(TESTS_CSV);

        // Auto-move from CWD if target files are missing
        try {
            File cwdPersons = new File("persons.csv");
            File cwdTests   = new File("pcr_tests.csv");
            if (!personsFile.exists() && cwdPersons.exists()) {
                Files.move(cwdPersons.toPath(), personsFile.toPath());
                System.out.println("Moved persons.csv into: " + personsFile.getAbsolutePath());
            }
            if (!testsFile.exists() && cwdTests.exists()) {
                Files.move(cwdTests.toPath(), testsFile.toPath());
                System.out.println("Moved pcr_tests.csv into: " + testsFile.getAbsolutePath());
            }
        } catch (IOException moveErr) {
            System.err.println("Move error: " + moveErr.getMessage());
        }

        if (!personsFile.exists() || !testsFile.exists()) {
            System.out.println("✗ CSV files do not exist!");
            System.out.println("  Expected:");
            System.out.println("  - " + personsFile.getAbsolutePath());
            System.out.println("  - " + testsFile.getAbsolutePath());
            System.out.println("  Use option 1 to generate demo data.");
            return;
        }

        try {
            long start = System.currentTimeMillis();

            facade = new PCRIndexFacade(); // clear

            System.out.print("Loading persons... ");
            int p = loadPersons(personsFile);
            System.out.println("✓ " + p + " persons.");

            System.out.print("Loading tests... ");
            int t = loadTests(testsFile);
            System.out.println("✓ " + t + " tests.");

            long ms = System.currentTimeMillis() - start;
            System.out.printf("%n✓ Loaded in %.2f s%n", ms / 1000.0);

            facade.vypisStatistiky();

        } catch (IOException e) {
            System.err.println("✗ Load error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private int loadPersons(File file) throws IOException {
        int cnt = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] a = line.split(";");
                if (a.length < 4) continue;
                try {
                    Person osoba = new Person(a[0].trim(), a[1].trim(),
                            LocalDate.parse(a[2].trim()), a[3].trim());
                    facade.op19_vlozOsobu(osoba);
                    cnt++;
                } catch (Exception ex) {
                    System.err.println("WARN person row skipped: " + ex.getMessage());
                }
            }
        }
        return cnt;
    }

    private static final DateTimeFormatter[] DT_FORMATS = new DateTimeFormatter[] {
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    };

    private LocalDateTime tryParseDateTime(String raw) {
        String s = raw.trim();
        // allow "yyyy-MM-dd HH:mm:ss" by replacing space with 'T' for ISO parser
        if (s.length() >= 19 && s.charAt(10) == ' ') {
            String isoish = s.substring(0, 10) + "T" + s.substring(11);
            try {
                return LocalDateTime.parse(isoish, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (DateTimeParseException ignored) {}
        }
        for (DateTimeFormatter f : DT_FORMATS) {
            try {
                return LocalDateTime.parse(s, f);
            } catch (DateTimeParseException ignored) {}
        }
        throw new DateTimeParseException("Unsupported datetime format", s, 0);
    }

    private int loadTests(File file) throws IOException {
        int cnt = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            br.readLine(); // header
            String line;
            while ((line = br.readLine()) != null) {
                String[] a = line.split(";");
                if (a.length < 9) continue;
                try {
                    LocalDateTime ts = tryParseDateTime(a[0]);
                    PCRTest t = new PCRTest(
                            ts,
                            a[1].trim(),
                            Integer.parseInt(a[2].trim()),
                            Integer.parseInt(a[3].trim()),
                            Integer.parseInt(a[4].trim()),
                            Integer.parseInt(a[5].trim()),
                            Boolean.parseBoolean(a[6].trim()),
                            Double.parseDouble(a[7].trim()),
                            a.length > 8 ? a[8].trim() : ""
                    );
                    // op1 will remap duplicate codes if needed
                    facade.op1_vlozTest(t);
                    cnt++;
                } catch (Exception ex) {
                    System.err.println("WARN test row skipped: " + ex.getMessage());
                }
            }
        }
        return cnt;
    }

    // =================== 3) AUTO DEMO (ALL 21 OPS) ===================
    private void demoAllOperations() {
        System.out.println("\n??????????????????????????????????????????????????");
        System.out.println("?      DEMONSTRATION OF ALL 21 OPERATIONS       ?");
        System.out.println("??????????????????????????????????????????????????");

        if (facade.getTestyByCode().getPocet() == 0) {
            System.out.println("✗ No data. Load or generate first.");
            return;
        }

        // 19) insert a person
        Person p = new Person("John","Tester", LocalDate.parse("1990-01-01"), "JT-001");
        facade.op19_vlozOsobu(p);

        // 1) insert test for this person
        int demoCode = 900001;
        PCRTest t1 = new PCRTest(LocalDateTime.now().minusDays(2), "JT-001", demoCode, 77, 501, 9, true, 33.3, "demo");
        facade.op1_vlozTest(t1);

        // 18) find the test by code (console print)
        facade.op18_vypisTest(demoCode);

        // 2) find test for a patient
        facade.op2_najdiTestPrePacienta(demoCode, "JT-001");

        // 3) all tests of patient
        facade.op3_vypisVsetkyTestyPacienta("JT-001");

        // 4..9) interval prints — wide interval for the demo:
        LocalDateTime od = LocalDateTime.now().minusDays(30);
        LocalDateTime do_ = LocalDateTime.now().plusDays(1);

        facade.op4_pozitivneTestyVOkrese(501, od, do_);
        facade.op5_vsetkyTestyVOkrese(501, od, do_);
        facade.op6_pozitivneTestyVKraji(9, od, do_);
        facade.op7_vsetkyTestyVKraji(9, od, do_);
        facade.op8_pozitivneTesty(od, do_);
        facade.op9_vsetkyTesty(od, do_);

        // 10..16) sick persons-related (X days = 7; date = today)
        LocalDate today = LocalDate.now();
        int X = 7;
        facade.op10_choreOsobyVOkrese(501, today, X);
        facade.op11_choreOsobyVOkresePoHodnote(501, today, X);
        facade.op12_choreOsobyVKraji(9, today, X);
        facade.op13_choreOsoby(today, X);
        facade.op14_naChorejaOsobaZKazdehoOkresu(today, X);
        facade.op15_okresyPodlaPoctuChorych(today, X);
        facade.op16_krajePodlaPoctuChorych(today, X);

        // 17) tests at workplace
        facade.op17_testyNaPracovisku(77, od, do_);

        // 20) delete test
        facade.op20_vymazTest(demoCode);
        // 21) delete person
        facade.op21_vymazOsobu("JT-001");

        System.out.println("\n✓ Demo finished.");
    }

    // =================== 4) EXPORT (placeholder; CSV already exist) ===================
    private void exportData() {
        System.out.println("\n=== EXPORT ===");
        System.out.println("Data already stored as CSV under: " + CSV_DIR);
        System.out.println("Use option 1 to (re)generate or option 2 to reload.");
    }

    // =================== MAIN ===================
    public static void main(String[] args) {
        DemoApp app = new DemoApp();
        app.run();
    }
}
