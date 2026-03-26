package aus.sem_proj_1;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;


public final class SEM_PROJ_1 {

    // ----------------------- Конфигурация нагрузок -----------------------
    private static final int INSERT_COUNT          = 10_000_000;
    private static final int DELETE_COUNT          = 2_000_000;
    private static final int SEARCH_COUNT          = 5_000_000;
    private static final int INTERVAL_SEARCH_COUNT = 1_000_000;
    private static final int MIN_MAX_COUNT         = 2_000_000;

    private static final int SANITY_N              = 100;
    private static final int ORDERED_N             = 100_000;

    
    private static final boolean VERBOSE           = false;     
    private static final int PROGRESS_STEP_BIG     = 1_000_000;
    private static final int PROGRESS_STEP_SEARCH  = 1_000_000;

  
    private static final Random fixedRnd = new Random(42);

    public static void main(String[] args) {
        printHeader();
        warmup();
        sanitySuite();

        println("\n===================================================================");
        println("TASK 1: TESTING BVS AND AVL (FULL S1 WORKLOAD)");
        println("===================================================================\n");

        BenchmarkResult bvsResult = runFullBenchmarkBVS();
        BenchmarkResult avlResult = runFullBenchmarkAVL();

        println("\n===================================================================");
        println("TASK 2: COMPARING AVL WITH JAVA TREEMAP (Red-Black Tree)");
        println("===================================================================\n");

        BenchmarkResult treeMapResult = runFullBenchmarkTreeMap();

        displayTaskComparison(bvsResult, avlResult, treeMapResult);
        orderedInputSuite();

        println("\nDone.");
    }

    // =====================================================================
    // HEADER + WARMUP
    // =====================================================================

    private static void printHeader() {
        println("===================================================================");
        println("|          TREE STRUCTURES PERFORMANCE BENCHMARK                   |");
        println("===================================================================\n");
        println("Configuration (full workload):");
        println("-------------------------------------------------------------------");
        printf("  Insert operations:          %,d elements%n", INSERT_COUNT);
        printf("  Delete operations:          %,d elements%n", DELETE_COUNT);
        printf("  Random search operations:   %,d lookups%n", SEARCH_COUNT);
        printf("  Interval search operations: %,d intervals%n", INTERVAL_SEARCH_COUNT);
        printf("  Min/Max operations:         %,d each%n", MIN_MAX_COUNT);
        println("-------------------------------------------------------------------\n");
    }


    private static void warmup() {
        final int N = 50_000;
        List<Integer> keys = new ArrayList<>(N);
        for (int i = 0; i < N; i++) keys.add(i);
        Collections.shuffle(keys, new Random(1)); 
        BVS<Integer,Integer> b = new BVS<>();
        AVLStrom<Integer,Integer> a = new AVLStrom<>();
        TreeMap<Integer,Integer> t = new TreeMap<>();

        for (int k : keys) {
            b.vloz(k, k);
            a.vloz(k, k);
            t.put(k, k);
        }
        for (int i = 0; i < N / 2; i++) {
            int k = keys.get(i);
            b.najdi(k);
            a.najdi(k);
            t.containsKey(k);
        }
       
        int from = 100, to = 5000;
        b.intervalovyHlad(from, to);
        a.intervalovyHlad(from, to);
        
        materializeIntervalListTreeMap(t, from, to);
    }

    // =====================================================================
    // SANITY
    // =====================================================================

    private static void sanitySuite() {
        println("===================================================================");
        println("SANITY SUITE: " + SANITY_N + " elements (deterministic)");
        println("===================================================================\n");

        List<Integer> keys = buildSanityKeys();

        // BVS
        BVS<Integer,Integer> bvs = new BVS<>();
        fillWithPairs(bvs, keys);

        boolean bvsBSTOK    = checkBSTOrderByInterval(bvs);
        boolean bvsAVLBound = checkAVLHeightBound(bvs); // может и FAIL — это не AVL

        printf("[BVS] After insert %d:%n", bvs.getPocet());
        printf("  [BVS(insert)] BST:%s  AVL:%s%n",
                bvsBSTOK ? "OK" : "FAIL",
                bvsAVLBound ? "OK" : "FAIL");

        int probeFound = 0;
        for (int i = 0; i < Math.min(30, keys.size()); i++) {
            Integer k = keys.get(i);
            if (bvs.najdi(k) != null) probeFound++;
        }
        printf("BVS probe lookups: %d/%d found%n", probeFound, Math.min(30, keys.size()));
        printf("BVS min=%s, max=%s%n",
                String.valueOf(bvs.najdiMinimum()),
                String.valueOf(bvs.najdiMaximum()));

        for (int i = 0; i < Math.min(20, keys.size()); i++) bvs.vymaz(keys.get(i));
        printf("[BVS] After delete 20: BST:%s AVL:%s size=%d%n",
                checkBSTOrderByInterval(bvs) ? "OK" : "FAIL",
                checkAVLHeightBound(bvs) ? "OK" : "FAIL",
                bvs.getPocet());

        // AVL
        AVLStrom<Integer,Integer> avl = new AVLStrom<>();
        fillWithPairs(avl, keys);

        boolean avlBSTOK    = checkBSTOrderByInterval(avl);
        boolean avlAVLBound = checkAVLHeightBound(avl);

        printf("[AVL] After insert %d:%n", avl.getPocet());
        printf("  [AVL(insert)] BST:%s  AVL:%s%n",
                avlBSTOK ? "OK" : "FAIL",
                avlAVLBound ? "OK" : "FAIL");

        printf("AVL height: %d (n=%d)%n", avl.getVyska(), avl.getPocet());

        int avlProbe = 0;
        for (int i = 0; i < Math.min(30, keys.size()); i++) if (avl.najdi(keys.get(i)) != null) avlProbe++;
        printf("AVL probe lookups: %d/%d found%n", avlProbe, Math.min(30, keys.size()));
        printf("AVL min=%s, max=%s%n",
                String.valueOf(avl.najdiMinimum()),
                String.valueOf(avl.najdiMaximum()));

        for (int i = 0; i < Math.min(20, keys.size()); i++) avl.vymaz(keys.get(i));
        printf("[AVL] After delete 20: BST:%s AVL:%s size=%d%n",
                checkBSTOrderByInterval(avl) ? "OK" : "FAIL",
                checkAVLHeightBound(avl) ? "OK" : "FAIL",
                avl.getPocet());

        List<Map.Entry<Integer,Integer>> liB = bvs.intervalovyHlad(-2000, 2000);
        List<Map.Entry<Integer,Integer>> liA = avl.intervalovyHlad(-2000, 2000);
        printf("Interval [-2000, 2000]: BVS=%d, AVL=%d%n%n", liB.size(), liA.size());
    }

    private static List<Integer> buildSanityKeys() {
        List<Integer> keys = new ArrayList<>(SANITY_N);
        keys.add(Integer.MIN_VALUE);
        keys.add(Integer.MAX_VALUE);
        for (int i = -48; i <= 48; i += 3) keys.add(i);
        while (keys.size() < SANITY_N) {
            int k = fixedRnd.nextInt(2000) - 1000;
            if (!keys.contains(k)) keys.add(k);
        }
        Collections.shuffle(keys, new Random(7));
        return keys;
    }

    private static void fillWithPairs(RozhranieStrom<Integer,Integer> t, List<Integer> keys) {
        for (Integer k : keys) t.vloz(k, k);
    }

    // =====================================================================
    // Полные бенчмарки
    // =====================================================================

    private static BenchmarkResult runFullBenchmarkBVS() {
        println("-------------------------------------------------------------------");
        println("TESTING BINARY SEARCH TREE (BVS)");
        println("-------------------------------------------------------------------\n");

        BVS<Integer,Integer> bvs = new BVS<>();
        TreeMap<Integer,Integer> reference = new TreeMap<>();

        List<Integer> insertKeys = generateRandomKeys(INSERT_COUNT);
        List<Integer> searchKeys = new ArrayList<>(SEARCH_COUNT);

        long t0 = System.nanoTime();
        for (int i = 0; i < INSERT_COUNT; i++) {
            int k = insertKeys.get(i);
            bvs.vloz(k, k);
            if ((i & 1) == 0 && searchKeys.size() < SEARCH_COUNT) searchKeys.add(k);
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_BIG == 0)) printf("  [BVS] %,d / %,d%n", i + 1, INSERT_COUNT);
        }
        long insertTime = System.nanoTime() - t0;

        // reference
        for (int k : insertKeys) reference.put(k, k);

        // Валидация после вставки
        assertState("BVS after insert", bvs, INSERT_COUNT);

        printf("  BVS insert: %,d in %.3fs (%.3f µs/op). size=%,d%n",
                INSERT_COUNT, nsToS(insertTime), nsPerOpUs(insertTime, INSERT_COUNT), bvs.getPocet());

        // SEARCH
        t0 = System.nanoTime();
        int found = 0;
        for (int i = 0; i < SEARCH_COUNT; i++) {
            int k = searchKeys.get(i % searchKeys.size());
            if (bvs.najdi(k) != null) found++;
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_SEARCH == 0)) printf("  [BVS] %d / %d%n", i + 1, SEARCH_COUNT);
        }
        long searchTime = System.nanoTime() - t0;
        printf("  BVS search: found %,d / %,d in %.3fs (%.3f µs/op).%n",
                found, SEARCH_COUNT, nsToS(searchTime), nsPerOpUs(searchTime, SEARCH_COUNT));

        long intervalTime = intervalBench("BVS", bvs, INTERVAL_SEARCH_COUNT);

        long minTime = minBench("BVS", bvs, MIN_MAX_COUNT);
        long maxTime = maxBench("BVS", bvs, MIN_MAX_COUNT);

        // DELETE — удаляем первые DELETE_COUNT из searchKeys
        List<Integer> del = new ArrayList<>(searchKeys.subList(0, DELETE_COUNT));
        t0 = System.nanoTime();
        int deleted = 0;
        for (int i = 0; i < DELETE_COUNT; i++) {
            if (bvs.vymaz(del.get(i))) deleted++;
            if (VERBOSE && ((i + 1) % (PROGRESS_STEP_BIG / 2) == 0)) printf("  [BVS] %,d / %,d%n", i + 1, DELETE_COUNT);
        }
        long deleteTime = System.nanoTime() - t0;
        for (int k : del) reference.remove(k);

        // Валидация после удаления
        assertState("BVS after delete", bvs, INSERT_COUNT - DELETE_COUNT);

        printf("  BVS delete: %,d / %,d in %.3fs (%.3f µs/op), remain=%,d%n%n",
                deleted, DELETE_COUNT, nsToS(deleteTime), nsPerOpUs(deleteTime, DELETE_COUNT), bvs.getPocet());

        BenchmarkResult r = new BenchmarkResult("BVS");
        r.insertTime = insertTime;
        r.searchTime = searchTime;
        r.intervalTime = intervalTime;
        r.minTime = minTime;
        r.maxTime = maxTime;
        r.deleteTime = deleteTime;
        return r;
    }

    private static BenchmarkResult runFullBenchmarkAVL() {
        println("-------------------------------------------------------------------");
        println("TESTING AVL TREE");
        println("-------------------------------------------------------------------\n");

        AVLStrom<Integer,Integer> avl = new AVLStrom<>();
        TreeMap<Integer,Integer> reference = new TreeMap<>();

        List<Integer> insertKeys = generateRandomKeys(INSERT_COUNT);
        List<Integer> searchKeys = new ArrayList<>(SEARCH_COUNT);

        long t0 = System.nanoTime();
        for (int i = 0; i < INSERT_COUNT; i++) {
            int k = insertKeys.get(i);
            avl.vloz(k, k);
            if ((i & 1) == 0 && searchKeys.size() < SEARCH_COUNT) searchKeys.add(k);
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_BIG == 0)) printf("  [AVL] %,d / %,d%n", i + 1, INSERT_COUNT);
        }
        long insertTime = System.nanoTime() - t0;

        for (int k : insertKeys) reference.put(k, k);

        // Валидация после вставки
        assertState("AVL after insert", avl, INSERT_COUNT);
        // Дополнительно для AVL — жёсткая проверка высоты
        printf("  [AVL height after insert] h=%d, n=%,d, AVL:%s%n",
                avl.getVyska(), avl.getPocet(), checkAVLHeightBound(avl) ? "OK" : "FAIL");

        printf("  AVL insert: %,d in %.3fs (%.3f µs/op). size=%,d%n",
                INSERT_COUNT, nsToS(insertTime), nsPerOpUs(insertTime, INSERT_COUNT), avl.getPocet());

        t0 = System.nanoTime();
        int found = 0;
        for (int i = 0; i < SEARCH_COUNT; i++) {
            int k = searchKeys.get(i % searchKeys.size());
            if (avl.najdi(k) != null) found++;
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_SEARCH == 0)) printf("  [AVL] %d / %d%n", i + 1, SEARCH_COUNT);
        }
        long searchTime = System.nanoTime() - t0;
        printf("  AVL search: found %,d / %,d in %.3fs (%.3f µs/op).%n",
                found, SEARCH_COUNT, nsToS(searchTime), nsPerOpUs(searchTime, SEARCH_COUNT));

        long intervalTime = intervalBench("AVL", avl, INTERVAL_SEARCH_COUNT);

        long minTime = minBench("AVL", avl, MIN_MAX_COUNT);
        long maxTime = maxBench("AVL", avl, MIN_MAX_COUNT);

        List<Integer> del = new ArrayList<>(searchKeys.subList(0, DELETE_COUNT));
        t0 = System.nanoTime();
        int deleted = 0;
        for (int i = 0; i < DELETE_COUNT; i++) {
            if (avl.vymaz(del.get(i))) deleted++;
            if (VERBOSE && ((i + 1) % (PROGRESS_STEP_BIG / 2) == 0)) printf("  [AVL] %,d / %,d%n", i + 1, DELETE_COUNT);
        }
        long deleteTime = System.nanoTime() - t0;
        for (int k : del) reference.remove(k);

        // Валидация после удаления
        assertState("AVL after delete", avl, INSERT_COUNT - DELETE_COUNT);
        printf("  [AVL height after delete] h=%d, n=%,d, AVL:%s%n",
                avl.getVyska(), avl.getPocet(), checkAVLHeightBound(avl) ? "OK" : "FAIL");

        printf("  AVL delete: %,d / %,d in %.3fs (%.3f µs/op), remain=%,d%n%n",
                deleted, DELETE_COUNT, nsToS(deleteTime), nsPerOpUs(deleteTime, DELETE_COUNT), avl.getPocet());

        BenchmarkResult r = new BenchmarkResult("AVL");
        r.insertTime = insertTime;
        r.searchTime = searchTime;
        r.intervalTime = intervalTime;
        r.minTime = minTime;
        r.maxTime = maxTime;
        r.deleteTime = deleteTime;
        return r;
    }

    private static BenchmarkResult runFullBenchmarkTreeMap() {
        println("-------------------------------------------------------------------");
        println("TESTING JAVA TREEMAP (Red-Black Tree)");
        println("-------------------------------------------------------------------\n");

        TreeMap<Integer,Integer> tm = new TreeMap<>();

        List<Integer> insertKeys = generateRandomKeys(INSERT_COUNT);
        List<Integer> searchKeys = new ArrayList<>(SEARCH_COUNT);

        long t0 = System.nanoTime();
        for (int i = 0; i < INSERT_COUNT; i++) {
            int k = insertKeys.get(i);
            tm.put(k, k);
            if ((i & 1) == 0 && searchKeys.size() < SEARCH_COUNT) searchKeys.add(k);
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_BIG == 0)) printf("  [TreeMap] %,d / %,d%n", i + 1, INSERT_COUNT);
        }
        long insertTime = System.nanoTime() - t0;

        printf("  TreeMap insert: %,d in %.3fs (%.3f µs/op). size=%,d%n",
                INSERT_COUNT, nsToS(insertTime), nsPerOpUs(insertTime, INSERT_COUNT), tm.size());

        t0 = System.nanoTime();
        int found = 0;
        for (int i = 0; i < SEARCH_COUNT; i++) {
            int k = searchKeys.get(i % searchKeys.size());
            if (tm.containsKey(k)) found++;
            if (VERBOSE && ((i + 1) % PROGRESS_STEP_SEARCH == 0)) printf("  [TreeMap] %d / %d%n", i + 1, SEARCH_COUNT);
        }
        long searchTime = System.nanoTime() - t0;
        printf("  TreeMap search: found %,d / %,d in %.3fs (%.3f µs/op).%n",
                found, SEARCH_COUNT, nsToS(searchTime), nsPerOpUs(searchTime, SEARCH_COUNT));

        // ЧЕСТНЫЕ интервал-бенчи: материализуем список (как и в наших деревьях)
        long intervalTime = intervalBenchTreeMapMaterialized(tm, "TreeMap", INTERVAL_SEARCH_COUNT);

        long minTime = minBenchTreeMap(tm, "TreeMap", MIN_MAX_COUNT);
        long maxTime = maxBenchTreeMap(tm, "TreeMap", MIN_MAX_COUNT);

        List<Integer> del = new ArrayList<>(searchKeys.subList(0, DELETE_COUNT));
        t0 = System.nanoTime();
        int deleted = 0;
        for (int i = 0; i < DELETE_COUNT; i++) {
            if (tm.remove(del.get(i)) != null) deleted++;
            if (VERBOSE && ((i + 1) % (PROGRESS_STEP_BIG / 2) == 0)) printf("  [TreeMap] %,d / %,d%n", i + 1, DELETE_COUNT);
        }
        long deleteTime = System.nanoTime() - t0;
        printf("  TreeMap delete: %,d / %,d in %.3fs (%.3f µs/op), remain=%,d%n",
                deleted, DELETE_COUNT, nsToS(deleteTime), nsPerOpUs(deleteTime, DELETE_COUNT), tm.size());

        BenchmarkResult r = new BenchmarkResult("TreeMap");
        r.insertTime = insertTime;
        r.searchTime = searchTime;
        r.intervalTime = intervalTime;
        r.minTime = minTime;
        r.maxTime = maxTime;
        r.deleteTime = deleteTime;
        return r;
    }

    // =====================================================================
    // Ordered-input suite
    // =====================================================================

    private static void orderedInputSuite() {
        println("\n===================================================================");
        println("ORDERED INPUT SUITE: keys 1.." + ORDERED_N);
        println("===================================================================\n");

        List<Integer> ordered = new ArrayList<>(ORDERED_N);
        for (int i = 1; i <= ORDERED_N; i++) ordered.add(i);

        BVS<Integer,Integer> bvs = new BVS<>();
        long t0 = System.nanoTime();
        for (int k : ordered) bvs.vloz(k, k);
        long tInsB = System.nanoTime() - t0;

        AVLStrom<Integer,Integer> avl = new AVLStrom<>();
        t0 = System.nanoTime();
        for (int k : ordered) avl.vloz(k, k);
        long tInsA = System.nanoTime() - t0;

        printf("BVS ordered insert %,d keys: %.3fs, height=%d%n",
                ORDERED_N, nsToS(tInsB), bvs.getVyska());
        printf("AVL ordered insert %,d keys: %.3fs, height=%d%n",
                ORDERED_N, nsToS(tInsA), avl.getVyska());

        printf("BVS ordered BST:%s%n", checkBSTOrderByInterval(bvs) ? "OK" : "FAIL");
        printf("AVL ordered BST:%s, AVL:%s%n",
                checkBSTOrderByInterval(avl) ? "OK" : "FAIL",
                checkAVLHeightBound(avl) ? "OK" : "FAIL");
    }

    // =====================================================================
    // Интервалы / Min / Max — общие
    // =====================================================================

    private static long intervalBench(String label, RozhranieStrom<Integer,Integer> t, int runs) {
        println("Phase 3: Interval search operations...");
        Integer min = t.najdiMinimum();
        Integer max = t.najdiMaximum();
        if (min == null || max == null) {
            println("  ERROR: Cannot perform interval search - tree is empty!");
            return 0L;
        }
        long range = (long) max - (long) min;
        int N = t.getPocet();
        double dens = (range == 0L) ? 1.0 : (double) N / (double) range;

        // Стабильный интервал: хотим ~>=500 попаданий, считаем от плотности
        long interval = Math.max(500L, (long) Math.ceil(750.0 / Math.max(dens, 1e-12)));
        interval = Math.min(interval, Math.max(1L, range));

        printf("  [%s] range=[%d..%d], N=%,d, dens=%.8f, interval=%d%n",
                label, min, max, N, dens, interval);

        long t0 = System.nanoTime();
        long totalFound = 0;
        int minFound = Integer.MAX_VALUE;
        int maxFound = 0;
        int below500 = 0;

        for (int i = 0; i < runs; i++) {
            long maxStart = Math.max(1L, range - interval);
            long startKey = min + (long) (ThreadLocalRandom.current().nextDouble() * maxStart);
            long endKey   = startKey + interval;

            // Наши деревья возвращают List — материализуем (это и есть симметричный случай)
            List<Map.Entry<Integer,Integer>> list = t.intervalovyHlad((int) startKey, (int) endKey);
            int found = list.size();

            totalFound += found;
            if (found < minFound) minFound = found;
            if (found > maxFound) maxFound = found;
            if (found < 500) below500++;

            if (VERBOSE && ((i + 1) % 100_000 == 0)) {
                double avgSoFar = (double) totalFound / (i + 1);
                printf("  [%s] %d / %d (avg=%.1f, <500=%d)%n",
                        label, i + 1, runs, avgSoFar, below500);
            }
        }
        long elapsed = System.nanoTime() - t0;
        double avg = (double) totalFound / runs;

        printf("  %s interval: %.3fs, avg=%.1f, min=%d, max=%d, <500=%d (%.1f%%)%n",
                label, nsToS(elapsed), avg, minFound, maxFound, below500, 100.0 * below500 / runs);
        return elapsed;
    }

    private static long minBench(String label, RozhranieStrom<Integer,Integer> t, int runs) {
        println("Phase 4: Min operations...");
        long t0 = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            t.najdiMinimum();
            if (VERBOSE && ((i + 1) % 500_000 == 0)) printf("  [%s] min %d / %d%n", label, i + 1, runs);
        }
        long elapsed = System.nanoTime() - t0;
        printf("  %s min: %.3fs (%.3f µs/op)%n", label, nsToS(elapsed), nsPerOpUs(elapsed, runs));
        return elapsed;
    }

    private static long maxBench(String label, RozhranieStrom<Integer,Integer> t, int runs) {
        println("Phase 4: Max operations...");
        long t0 = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            t.najdiMaximum();
            if (VERBOSE && ((i + 1) % 500_000 == 0)) printf("  [%s] max %d / %d%n", label, i + 1, runs);
        }
        long elapsed = System.nanoTime() - t0;
        printf("  %s max: %.3fs (%.3f µs/op)%n", label, nsToS(elapsed), nsPerOpUs(elapsed, runs));
        return elapsed;
    }

    // =====================================================================
    // Интервалы / Min / Max — TreeMap (симметрия по аллокациям)
    // =====================================================================

    private static List<Map.Entry<Integer,Integer>> materializeIntervalListTreeMap(
            TreeMap<Integer,Integer> tm, int fromKey, int toKey)
    {
        List<Map.Entry<Integer,Integer>> res = new ArrayList<>(1024);
        Map.Entry<Integer,Integer> e = tm.ceilingEntry(fromKey);
        while (e != null && e.getKey() <= toKey) {
            res.add(e);
            e = tm.higherEntry(e.getKey());
        }
        return res;
    }

    private static long intervalBenchTreeMapMaterialized(TreeMap<Integer,Integer> tm, String label, int runs) {
        println("Phase 3: Interval search operations...");
        Integer min = tm.firstKey();
        Integer max = tm.lastKey();
        long range = (long) max - (long) min;
        int N = tm.size();
        double dens = (range == 0L) ? 1.0 : (double) N / (double) range;

        long interval = Math.max(500L, (long) Math.ceil(750.0 / Math.max(dens, 1e-12)));
        interval = Math.min(interval, Math.max(1L, range));

        printf("  [%s] range=[%d..%d], N=%,d, dens=%.8f, interval=%d%n",
                label, min, max, N, dens, interval);

        long t0 = System.nanoTime();
        long totalFound = 0;
        int minFound = Integer.MAX_VALUE;
        int maxFound = 0;
        int below500 = 0;

        for (int i = 0; i < runs; i++) {
            long maxStart = Math.max(1L, range - interval);
            long startKey = min + (long) (ThreadLocalRandom.current().nextDouble() * maxStart);
            long endKey   = startKey + interval;

            List<Map.Entry<Integer,Integer>> tmp = materializeIntervalListTreeMap(
                    tm, (int) startKey, (int) endKey);
            int found = tmp.size();

            totalFound += found;
            if (found < minFound) minFound = found;
            if (found > maxFound) maxFound = found;
            if (found < 500) below500++;

            if (VERBOSE && ((i + 1) % 100_000 == 0)) {
                double avgSoFar = (double) totalFound / (i + 1);
                printf("  [%s] %d / %d (avg=%.1f, <500=%d)%n",
                        label, i + 1, runs, avgSoFar, below500);
            }
        }
        long elapsed = System.nanoTime() - t0;
        double avg = (double) totalFound / runs;

        printf("  %s interval: %.3fs, avg=%.1f, min=%d, max=%d, <500=%d (%.1f%%)%n",
                label, nsToS(elapsed), avg, minFound, maxFound, below500, 100.0 * below500 / runs);
        return elapsed;
    }

    private static long minBenchTreeMap(TreeMap<Integer,Integer> tm, String label, int runs) {
        println("Phase 4: Min operations...");
        long t0 = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            tm.firstKey();
            if (VERBOSE && ((i + 1) % 500_000 == 0)) printf("  [%s] min %d / %d%n", label, i + 1, runs);
        }
        long elapsed = System.nanoTime() - t0;
        printf("  %s min: %.3fs (%.3f µs/op)%n", label, nsToS(elapsed), nsPerOpUs(elapsed, runs));
        return elapsed;
    }

    private static long maxBenchTreeMap(TreeMap<Integer,Integer> tm, String label, int runs) {
        println("Phase 4: Max operations...");
        long t0 = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            tm.lastKey();
            if (VERBOSE && ((i + 1) % 500_000 == 0)) printf("  [%s] max %d / %d%n", label, i + 1, runs);
        }
        long elapsed = System.nanoTime() - t0;
        printf("  %s max: %.3fs (%.3f µs/op)%n", label, nsToS(elapsed), nsPerOpUs(elapsed, runs));
        return elapsed;
    }

    // =====================================================================
    // Сводные таблицы
    // =====================================================================

    private static void displayTaskComparison(BenchmarkResult bvs, BenchmarkResult avl, BenchmarkResult treeMap) {
        println("\n===================================================================");
        println("|                   PERFORMANCE COMPARISON                        |");
        println("===================================================================\n");

        println("TASK 1 COMPARISON: BVS vs AVL");
        println("-------------------------------------------------------------------");
        println("| Operation               |     BVS      |     AVL      |  Winner  |");
        println("|-------------------------|--------------|--------------|----------|");
        printComparisonRow("Insert (10M elements)", bvs.insertTime, avl.insertTime);
        printComparisonRow("Random Search (5M ops)", bvs.searchTime, avl.searchTime);
        printComparisonRow("Interval Search (1M)", bvs.intervalTime, avl.intervalTime);
        printComparisonRow("Find Minimum (2M ops)", bvs.minTime, avl.minTime);
        printComparisonRow("Find Maximum (2M ops)", bvs.maxTime, avl.maxTime);
        printComparisonRow("Delete (2M elements)", bvs.deleteTime, avl.deleteTime);
        println("-------------------------------------------------------------------");

        long bvsTotal = bvs.getTotalTime();
        long avlTotal = avl.getTotalTime();

        println("\nTask 1 Total Execution Time:");
        printf("  BVS: %.3f seconds%n", nsToS(bvsTotal));
        printf("  AVL: %.3f seconds%n", nsToS(avlTotal));
        printf("  Result: %s%n", (avlTotal < bvsTotal) ? "AVL faster overall" : "BVS faster overall");

        println("\nTASK 2 COMPARISON: AVL vs TreeMap (Red-Black Tree)");
        println("-------------------------------------------------------------------");
        println("| Operation               |     AVL      |   TreeMap    |  Winner  |");
        println("|-------------------------|--------------|--------------|----------|");
        printComparisonRow("Insert (10M elements)", avl.insertTime, treeMap.insertTime);
        printComparisonRow("Random Search (5M ops)", avl.searchTime, treeMap.searchTime);
        printComparisonRow("Interval Search (1M)", avl.intervalTime, treeMap.intervalTime);
        printComparisonRow("Find Minimum (2M ops)", avl.minTime, treeMap.minTime);
        printComparisonRow("Find Maximum (2M ops)", avl.maxTime, treeMap.maxTime);
        printComparisonRow("Delete (2M elements)", avl.deleteTime, treeMap.deleteTime);
        println("-------------------------------------------------------------------");

        long treeMapTotal = treeMap.getTotalTime();
        println("\nTask 2 Total Execution Time:");
        printf("  AVL:     %.3f seconds%n", nsToS(avlTotal));
        printf("  TreeMap: %.3f seconds%n", nsToS(treeMapTotal));

        println("\nCOMPLETE COMPARISON: BVS vs AVL vs TreeMap");
        println("-------------------------------------------------------------------");
        println("| Operation               |     BVS      |     AVL      |   TreeMap    |");
        println("|-------------------------|--------------|--------------|--------------|");
        printThreeWayRow("Insert (10M)", bvs.insertTime, avl.insertTime, treeMap.insertTime);
        printThreeWayRow("Search (5M)", bvs.searchTime, avl.searchTime, treeMap.searchTime);
        printThreeWayRow("Interval (1M)", bvs.intervalTime, avl.intervalTime, treeMap.intervalTime);
        printThreeWayRow("Min (2M)", bvs.minTime, avl.minTime, treeMap.minTime);
        printThreeWayRow("Max (2M)", bvs.maxTime, avl.maxTime, treeMap.maxTime);
        printThreeWayRow("Delete (2M)", bvs.deleteTime, avl.deleteTime, treeMap.deleteTime);
        println("-------------------------------------------------------------------");
        printf("| %-23s | %12s | %12s | %12s |%n", "TOTAL",
                formatTime(bvsTotal), formatTime(avlTotal), formatTime(treeMapTotal));
        println("-------------------------------------------------------------------");
        println("\nBENCHMARK COMPLETED");
        println("-------------------------------------------------------------------");
    }

    private static void printComparisonRow(String op, long t1, long t2) {
        String s1 = formatTime(t1), s2 = formatTime(t2);
        String winner;
        if (t2 < t1) winner = String.format("x%.1f", (double) t1 / t2);
        else if (t1 < t2) winner = String.format("x%.1f", (double) t2 / t1);
        else winner = "TIE";
        printf("| %-23s | %12s | %12s | %8s |%n", op, s1, s2, winner);
    }

    private static void printThreeWayRow(String op, long t1, long t2, long t3) {
        printf("| %-23s | %12s | %12s | %12s |%n", op,
                formatTime(t1), formatTime(t2), formatTime(t3));
    }

    private static List<Integer> generateRandomKeys(int n) {
        println("Generating " + String.format("%,d", n) + " unique keys...");
        long t0 = System.nanoTime();
        ArrayList<Integer> keys = new ArrayList<>(n);
        for (int i = 0; i < n; i++) keys.add(i); 
        Collections.shuffle(keys, new Random(42));
        long elapsed = System.nanoTime() - t0;
        printf("Key generation completed in %.2fs%n%n", nsToS(elapsed));
        return keys;
    }

    private static boolean checkBSTOrderByInterval(RozhranieStrom<Integer,Integer> t) {
        if (t.getPocet() == 0) return true;
        Integer min = t.najdiMinimum();
        Integer max = t.najdiMaximum();
        if (min == null || max == null) return false;
        List<Map.Entry<Integer,Integer>> list = t.intervalovyHlad(min, max);
        if (list.size() != t.getPocet()) return false;
        Integer prev = null;
        for (Map.Entry<Integer,Integer> e : list) {
            if (prev != null && e.getKey().compareTo(prev) < 0) return false;
            prev = e.getKey();
        }
        return true;
    }

    private static boolean checkAVLHeightBound(RozhranieStrom<Integer,Integer> t) {
        int n = t.getPocet();
        if (n <= 1) return true;
        double log2 = Math.log(n) / Math.log(2.0);
        int bound = (int) Math.ceil(1.44 * log2) + 1;
        return t.getVyska() <= bound;
    }

    private static void assertState(String who, RozhranieStrom<Integer,Integer> t, int expectedSize) {
        int sz = t.getPocet();
        boolean sizeOk = (sz == expectedSize);
        boolean bstOk = checkBSTOrderByInterval(t);
        printf("  [%s] size %s (%,d vs %,d), BST:%s, min=%s, max=%s%n",
                who,
                sizeOk ? "OK" : "FAIL",
                sz, expectedSize,
                bstOk ? "OK" : "FAIL",
                String.valueOf(t.najdiMinimum()),
                String.valueOf(t.najdiMaximum()));
    }

    private static String formatTime(long ns) { return String.format("%.3fs", nsToS(ns)); }
    private static double nsToS(long ns) { return ns / 1_000_000_000.0; }
    private static double nsPerOpUs(long ns, long ops) { return (ns / 1000.0) / Math.max(1, ops); }

    private static void println(String s) { System.out.println(s); }
    private static void printf(String fmt, Object... args) { System.out.printf(fmt, args); }

   
    private static final class BenchmarkResult {
        final String name;
        long insertTime;
        long searchTime;
        long intervalTime;
        long minTime;
        long maxTime;
        long deleteTime;

        BenchmarkResult(String name) { this.name = name; }

        long getTotalTime() {
            return insertTime + searchTime + intervalTime + minTime + maxTime + deleteTime;
        }
    }
}
