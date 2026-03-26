package aus.sem_proj_1.io;

import java.io.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Generátor CSV súboru s osobami (pacientmi).
 * Generuje realistické slovenské mená a priezviská.
 */
public class GeneratePersonsCsv {
    
    private static final String[] MENA = {
        "Ján", "Peter", "Mária", "Anna", "Jozef", "Eva", "Martin", "Katarína",
        "Tomáš", "Zuzana", "Michal", "Lucia", "Pavol", "Lenka", "Milan", "Veronika",
        "Ľubomír", "Martina", "Miroslav", "Jana", "Vladimír", "Monika", "Juraj", "Andrea",
        "Filip", "Simona", "Marek", "Petra", "Dušan", "Silvia", "Igor", "Daniela",
        "Štefan", "Alena", "Ľudovít", "Ivana", "Rudolf", "Renáta", "Roman", "Gabriela"
    };
    
    private static final String[] PRIEZVISKA = {
        "Novák", "Kováč", "Varga", "Tóth", "Nagy", "Horváth", "Balog", "Molnár",
        "Szabó", "Lukáč", "Balázs", "Fodor", "Kiss", "Simon", "Farkaš", "Gál",
        "Papp", "Somogyi", "Takács", "Oláh", "Balogh", "Lakatoš", "Mészáros", "Čech",
        "Dvorský", "Procházka", "Urban", "Beneš", "Kučera", "Pokorný", "Král", "Němec",
        "Svoboda", "Malý", "Veselý", "Černý", "Novotný", "Doležal", "Zeman", "Kolář"
    };
    
    private final Random random;
    
    public GeneratePersonsCsv(long seed) {
        this.random = new Random(seed);
    }
    
    /**
     * Generuje persons.csv s daným počtom osôb.
     * Formát: meno;priezvisko;datum_narodenia;pacient_id
     * 
     * @param pocetOsob počet osôb na vygenerovanie
     * @param outputFile cieľový súbor
     */
    public void generuj(int pocetOsob, File outputFile) throws IOException {
        Set<String> pouziteIds = new HashSet<>();
        List<PersonRecord> osoby = new ArrayList<>();
        
        for (int i = 0; i < pocetOsob; i++) {
            String meno = MENA[random.nextInt(MENA.length)];
            String priezvisko = PRIEZVISKA[random.nextInt(PRIEZVISKA.length)];
            
            int rok = 1964 + random.nextInt(44); // 1964 - 2008
            int mesiac = 1 + random.nextInt(12);
            int den = 1 + random.nextInt(28); 
            LocalDate datumNarodenia = LocalDate.of(rok, mesiac, den);
            
            // Generovanie unikátneho ID
            String pacientId;
            do {
                pacientId = "SKP" + String.format("%08d", random.nextInt(100000000));
            } while (pouziteIds.contains(pacientId));
            pouziteIds.add(pacientId);
            
            osoby.add(new PersonRecord(meno, priezvisko, datumNarodenia, pacientId));
        }
        
        // Usporiadať podľa pacientId (pre SORTED import)
        osoby.sort(Comparator.comparing(p -> p.pacientId));
        
        // Zápis do CSV
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(outputFile))) {
            bw.write("meno;priezvisko;datum_narodenia;pacient_id\n");
            
            for (PersonRecord p : osoby) {
                bw.write(String.format("%s;%s;%s;%s\n",
                    escapeCsv(p.meno),
                    escapeCsv(p.priezvisko),
                    p.datumNarodenia.toString(),
                    p.pacientId));
            }
        }
        
        System.out.println("Vygenerovaných " + pocetOsob + " osôb do " + outputFile.getName());
    }
    
    private String escapeCsv(String value) {
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
    
    private static class PersonRecord {
        String meno, priezvisko, pacientId;
        LocalDate datumNarodenia;
        
        PersonRecord(String m, String p, LocalDate d, String id) {
            meno = m; priezvisko = p; datumNarodenia = d; pacientId = id;
        }
    }
    
    // Testovacie použitie
    public static void main(String[] args) throws IOException {
        GeneratePersonsCsv gen = new GeneratePersonsCsv(42);
        gen.generuj(10000, new File("persons.csv"));
    }
}