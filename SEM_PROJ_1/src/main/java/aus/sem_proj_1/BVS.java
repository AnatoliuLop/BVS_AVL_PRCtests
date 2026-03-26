package aus.sem_proj_1;

import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * Binárny vyhľadávací strom (BVS) - iteratívna implementácia bez rekurzie.
 * Podporuje bodové a jednorozmerné intervalové vyhľadávanie.
 * 
 * @param <K> typ kľúča (Comparable)
 * @param <V> typ hodnoty
 */
public class BVS<K extends Comparable<K>, V> implements RozhranieStrom<K, V> {

    protected UzolStromu<K, V> koren;
    protected int pocet;

    public BVS() {
        this.koren = null;
        this.pocet = 0;
    }

    /** 
     * Fabrika pre vytvorenie nového uzla.
     * Umožňuje dedenie (napr. v AVLStrom).
     */
    protected UzolStromu<K, V> newNode(K kluc, V hodnota) {
        return new UzolBVS<>(kluc, hodnota);
    }

    @Override
    public void vloz(K kluc, V hodnota) {
        if (kluc == null) throw new IllegalArgumentException("Kľúč nesmie byť null.");

        if (koren == null) {
            koren = newNode(kluc, hodnota);
            pocet = 1;
            return;
        }

        UzolStromu<K, V> curr = koren;
        UzolStromu<K, V> parent = null;
        int cmp = 0;

        while (curr != null) {
            parent = curr;
            cmp = kluc.compareTo(curr.getKluc());
            if (cmp < 0) {
                curr = curr.getLavy();
            } else if (cmp > 0) {
                curr = curr.getPravy();
            } else {
                curr.setHodnota(hodnota); // prepis existujúcej hodnoty
                return;
            }
        }

        UzolStromu<K, V> novy = newNode(kluc, hodnota);
        if (cmp < 0) parent.setLavy(novy);
        else parent.setPravy(novy);
        pocet++;
    }

    private UzolStromu<K, V> najdiUzel(K kluc) {
        UzolStromu<K, V> curr = koren;
        while (curr != null) {
            int cmp = kluc.compareTo(curr.getKluc());
            if (cmp < 0) curr = curr.getLavy();
            else if (cmp > 0) curr = curr.getPravy();
            else return curr;
        }
        return null;
    }

    @Override
    public V najdi(K kluc) {
        UzolStromu<K, V> n = najdiUzel(kluc);
        return (n == null) ? null : n.getHodnota();
    }

    

    private UzolStromu<K, V> minimumFrom(UzolStromu<K, V> n) {
        while (n.getLavy() != null) n = n.getLavy();
        return n;
    }

    private void replaceInParent(UzolStromu<K, V> node, UzolStromu<K, V> newNode) {
        UzolStromu<K, V> p = node.getRodic();
        if (p == null) {
            koren = newNode;
            if (newNode != null) newNode.setRodic(null);
        } else if (p.getLavy() == node) {
            p.setLavy(newNode);
        } else {
            p.setPravy(newNode);
        }
    }

    @Override
    public boolean vymaz(K kluc) {
        UzolStromu<K, V> n = najdiUzel(kluc);
        if (n == null) return false;

        // ak má dva potomkov, nahradíme ho nástupcom
        if (n.getLavy() != null && n.getPravy() != null) {
            UzolStromu<K, V> suc = minimumFrom(n.getPravy());
            n.kluc = suc.getKluc();
            n.setHodnota(suc.getHodnota());
            n = suc; // budeme mazať nástupcu
        }

        UzolStromu<K, V> child = (n.getLavy() != null) ? n.getLavy() : n.getPravy();
        replaceInParent(n, child);
        pocet--;
        return true;
    }

    @Override
    public K najdiMinimum() {
        if (koren == null) return null;
        UzolStromu<K, V> c = koren;
        while (c.getLavy() != null) c = c.getLavy();
        return c.getKluc();
    }

    @Override
    public K najdiMaximum() {
        if (koren == null) return null;
        UzolStromu<K, V> c = koren;
        while (c.getPravy() != null) c = c.getPravy();
        return c.getKluc();
    }

    /**
     * Jednorozmerné intervalové vyhľadávanie podľa kľúča <od, do>.
     * Nájde všetky záznamy, pre ktoré platí od ≤ K ≤ do.
     * 
     * Zložitost: O(log n + m)
     */
    @Override
public List<Map.Entry<K, V>> intervalovyHlad(K od, K do_) {
    ArrayList<Map.Entry<K,V>> out = new ArrayList<>();
    if (koren == null || od.compareTo(do_) > 0) return out;

    // Найти первый узел с key >= od
    UzolStromu<K, V> node = koren, start = null;
    while (node != null) {
        int cmp = od.compareTo(node.getKluc());
        if (cmp <= 0) { start = node; node = node.getLavy(); }
        else          { node = node.getPravy(); }
    }
    if (start == null) return out;

    // Идём по inorder-наследникам, пока key <= do_
    UzolStromu<K, V> cur = start;
    while (cur != null) {
        int hi = cur.getKluc().compareTo(do_);
        if (hi > 0) break;
        int lo = cur.getKluc().compareTo(od);
        if (lo >= 0 && hi <= 0) {
            out.add(new SimpleEntry<>(cur.getKluc(), cur.getHodnota()));
        }
        cur = successor(cur); // уже реализован в вашем BVS
    }
    return out;
}

    /**
     * Inorder nástupca uzla (ďalší prvok podľa poradia kľúčov)
     */
    private UzolStromu<K, V> successor(UzolStromu<K, V> node) {
        if (node == null) return null;
        if (node.getPravy() != null) {
            UzolStromu<K, V> n = node.getPravy();
            while (n.getLavy() != null) n = n.getLavy();
            return n;
        }
        UzolStromu<K, V> p = node.getRodic();
        UzolStromu<K, V> ch = node;
        while (p != null && p.getPravy() == ch) {
            ch = p;
            p = p.getRodic();
        }
        return p;
    }

    @Override
    public int getVyska() {
        if (koren == null) return 0;
        Deque<UzolStromu<K, V>> q = new ArrayDeque<>();
        Deque<Integer> depth = new ArrayDeque<>();
        q.add(koren);
        depth.add(1);
        int max = 0;
        while (!q.isEmpty()) {
            UzolStromu<K, V> u = q.removeFirst();
            int d = depth.removeFirst();
            if (d > max) max = d;
            if (u.getLavy() != null) {
                q.addLast(u.getLavy());
                depth.addLast(d + 1);
            }
            if (u.getPravy() != null) {
                q.addLast(u.getPravy());
                depth.addLast(d + 1);
            }
        }
        return max;
    }

    @Override
    public void vycisti() {
        koren = null;
        pocet = 0;
    }

    @Override
    public int getPocet() {
        return pocet;
    }

    /** Pomocná metóda na overenie prázdnosti. */
    public boolean jePrazdny() {
        return koren == null;
    }
    
    // ==================== CSV EXPORT/IMPORT ====================
    
    /**
     * Exportuje strom do CSV súboru.
     * Iteratívny in-order prechod (bez rekurzie) -> usporiadaný výstup.
     */
    public void toCsv(java.io.Writer out, 
                      aus.sem_proj_1.io.CsvEncoder<K> keyEncoder,
                      aus.sem_proj_1.io.CsvEncoder<V> valueEncoder,
                      char separator,
                      boolean writeHeader) throws java.io.IOException {
        
        if (writeHeader) {
            out.write("key" + separator + "value\n");
        }
        
        if (koren == null) return;
        
        // Iteratívny in-order prechod (LEFT -> NODE -> RIGHT)
        java.util.Deque<UzolStromu<K, V>> stack = new java.util.ArrayDeque<>();
        UzolStromu<K, V> current = koren;
        
        while (current != null || !stack.isEmpty()) {
            while (current != null) {
                stack.push(current);
                current = current.getLavy();
            }
            current = stack.pop();
            String keyStr = keyEncoder.encode(current.getKluc());
            String valueStr = valueEncoder.encode(current.getHodnota());
            out.write(keyStr + separator + valueStr + "\n");
            current = current.getPravy();
        }
    }
    
    /**
     * Importuje dáta z CSV do stromu.
     * SORTED: O(n), UNSORTED: O(n log n)
     */
    public void fromCsv(java.io.Reader in,
                        aus.sem_proj_1.io.CsvDecoder<K> keyDecoder,
                        aus.sem_proj_1.io.CsvDecoder<V> valueDecoder,
                        char separator,
                        aus.sem_proj_1.io.CsvImportMode mode,
                        boolean skipHeader) throws java.io.IOException {
        
        java.io.BufferedReader br = new java.io.BufferedReader(in);
        
        if (skipHeader) br.readLine();
        
        if (mode == aus.sem_proj_1.io.CsvImportMode.UNSORTED) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = splitCsvLine(line, separator);
                if (parts.length < 2) continue;
                try {
                    K key = keyDecoder.decode(parts[0]);
                    V value = valueDecoder.decode(parts[1]);
                    vloz(key, value);
                } catch (Exception e) {
                    System.err.println("Chyba: " + line + " - " + e.getMessage());
                }
            }
        } else {
            java.util.List<Map.Entry<K, V>> entries = new java.util.ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = splitCsvLine(line, separator);
                if (parts.length < 2) continue;
                try {
                    K key = keyDecoder.decode(parts[0]);
                    V value = valueDecoder.decode(parts[1]);
                    entries.add(new SimpleEntry<>(key, value));
                } catch (Exception e) {
                    System.err.println("Chyba: " + line);
                }
            }
            if (!entries.isEmpty()) {
                buildBalancedFromSorted(entries);
            }
        }
    }
    
    private String[] splitCsvLine(String line, char sep) {
        java.util.List<String> result = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == sep && !inQuotes) {
                result.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result.toArray(new String[0]);
    }
    
    /**
     * Iteratívna konštrukcia vyváženého stromu z usporiadaného zoznamu.
     */
    private void buildBalancedFromSorted(java.util.List<Map.Entry<K, V>> sorted) {
        if (sorted.isEmpty()) return;
        
        java.util.Deque<BuildTask> stack = new java.util.ArrayDeque<>();
        int mid = sorted.size() / 2;
        Map.Entry<K, V> rootEntry = sorted.get(mid);
        koren = newNode(rootEntry.getKey(), rootEntry.getValue());
        pocet = sorted.size();
        
        if (mid > 0) stack.push(new BuildTask(0, mid - 1, koren, true));
        if (mid < sorted.size() - 1) stack.push(new BuildTask(mid + 1, sorted.size() - 1, koren, false));
        
        while (!stack.isEmpty()) {
            BuildTask task = stack.pop();
            if (task.start > task.end) continue;
            
            int m = task.start + (task.end - task.start) / 2;
            Map.Entry<K, V> entry = sorted.get(m);
            UzolStromu<K, V> node = newNode(entry.getKey(), entry.getValue());
            
            if (task.isLeft) task.parent.setLavy(node);
            else task.parent.setPravy(node);
            
            if (m > task.start) stack.push(new BuildTask(task.start, m - 1, node, true));
            if (m < task.end) stack.push(new BuildTask(m + 1, task.end, node, false));
        }
    }
    
    private final class BuildTask {
        final int start;
        final int end;
        final UzolStromu<K, V> parent;
        final boolean isLeft;

        BuildTask(int s, int e, UzolStromu<K, V> p, boolean l) {
            this.start = s;
            this.end = e;
            this.parent = p;
            this.isLeft = l;
        }
    }

}