package aus.sem_proj_1.io;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Kolekcia základných CSV enkodérov a dekodérov pre primitívne typy.
 */
public class CsvEncodersDecoders {
    
    // Formátovače pre dátumy
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    
    // ===================== ENCODERS =====================
    
    public static final CsvEncoder<String> STRING_ENCODER = s -> {
        if (s == null) return "";
        // Escapovanie špeciálnych znakov: " -> "", pridanie úvodzoviek ak obsahuje ; , \n \r
        if (s.contains(";") || s.contains(",") || s.contains("\n") || s.contains("\r") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    };
    
    public static final CsvEncoder<Integer> INT_ENCODER = i -> (i == null) ? "" : i.toString();
    
    public static final CsvEncoder<Double> DOUBLE_ENCODER = d -> (d == null) ? "" : d.toString();
    
    public static final CsvEncoder<Boolean> BOOLEAN_ENCODER = b -> (b == null) ? "" : b.toString();
    
    public static final CsvEncoder<LocalDate> DATE_ENCODER = d -> (d == null) ? "" : d.format(DATE_FMT);
    
    public static final CsvEncoder<LocalDateTime> DATETIME_ENCODER = dt -> (dt == null) ? "" : dt.format(DATETIME_FMT);
    
    // ===================== DECODERS =====================
    
    public static final CsvDecoder<String> STRING_DECODER = s -> {
        if (s == null || s.isEmpty()) return "";
        // Odstránenie úvodzoviek a un-escape ""
        if (s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).replace("\"\"", "\"");
        }
        return s;
    };
    
    public static final CsvDecoder<Integer> INT_DECODER = s -> {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Prázdny integer");
        return Integer.parseInt(s.trim());
    };
    
    public static final CsvDecoder<Double> DOUBLE_DECODER = s -> {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Prázdny double");
        return Double.parseDouble(s.trim());
    };
    
    public static final CsvDecoder<Boolean> BOOLEAN_DECODER = s -> {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Prázdny boolean");
        return Boolean.parseBoolean(s.trim());
    };
    
    public static final CsvDecoder<LocalDate> DATE_DECODER = s -> {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Prázdny dátum");
        return LocalDate.parse(s.trim(), DATE_FMT);
    };
    
    public static final CsvDecoder<LocalDateTime> DATETIME_DECODER = s -> {
        if (s == null || s.trim().isEmpty()) throw new IllegalArgumentException("Prázdny datetime");
        return LocalDateTime.parse(s.trim(), DATETIME_FMT);
    };
    
    /**
     * Pomocná metóda na escapovanie CSV hodnoty (všeobecná).
     */
    public static String escapeCsv(String value, char separator) {
        if (value == null) return "";
        if (value.contains(String.valueOf(separator)) || value.contains("\n") || value.contains("\r") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}