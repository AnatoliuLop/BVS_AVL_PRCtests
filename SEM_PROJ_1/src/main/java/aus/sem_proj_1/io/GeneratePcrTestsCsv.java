package aus.sem_proj_1.io;

import aus.sem_proj_1.domain.PCRTest;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class GeneratePcrTestsCsv {

    private final Random rnd;

    public GeneratePcrTestsCsv(long seed) {
        this.rnd = new Random(seed);
    }

    public void generuj(List<String> pacientIds, int pocet, File outFile) {
        try {
            File parent = outFile.getParentFile();
            if (parent != null) parent.mkdirs();

            try (BufferedWriter w = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(outFile, false), StandardCharsets.UTF_8))) {

                w.write("datumCas;pacientId;testCode;pracovisko;okres;kraj;vysledok;hodnota;poznamka");
                w.write("\r\n");

                Set<Integer> used = new HashSet<>(pocet * 2);
                int written = 0;
                while (written < pocet) {
                    String pid = pacientIds.get(rnd.nextInt(pacientIds.size()));
                    int code;
                    do {
                        code = 10_000_000 + rnd.nextInt(90_000_000);
                    } while (!used.add(code));

                    int pracovisko = 1 + rnd.nextInt(2000);
                    int okres = 100 + rnd.nextInt(450);
                    int kraj = 1 + rnd.nextInt(9);
                    boolean pos = rnd.nextDouble() < 0.15;  // ~15% позитивных
                    double val = 10.0 + rnd.nextDouble() * 30.0;

                    LocalDateTime cas = LocalDateTime.now()
                            .minusDays(rnd.nextInt(60))
                            .withNano(0);

                    String note = pos ? "Pozitivny" : "Screening";

                    // Пишем РОВНО в outFile
                    w.write(cas.toString()); w.write(';');
                    w.write(pid); w.write(';');
                    w.write(Integer.toString(code)); w.write(';');
                    w.write(Integer.toString(pracovisko)); w.write(';');
                    w.write(Integer.toString(okres)); w.write(';');
                    w.write(Integer.toString(kraj)); w.write(';');
                    w.write(Boolean.toString(pos)); w.write(';');
                    w.write(String.format(java.util.Locale.US, "%.2f", val)); w.write(';');
                    w.write(note);
                    w.write("\r\n");

                    written++;
                }
                w.flush();
            }

            System.out.println("Vygenerovaných " + pocet + " testov do " + outFile.getPath());

        } catch (Exception e) {
            throw new RuntimeException("GeneratePcrTestsCsv: " + e.getMessage(), e);
        }
    }
}
