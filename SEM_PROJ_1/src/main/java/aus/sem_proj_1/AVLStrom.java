package aus.sem_proj_1;
import java.util.List;
/**
 * AVL strom – rozšírenie BVS s vyvažovaním po vložení / zmazaní.
 * Implementácia je úplne iteratívna (bez rekurzie).
 */
public class AVLStrom<K extends Comparable<K>, V> extends BVS<K, V> {

    // ------------- Uzolová fabrika: v AVL vytvárame UzolAVL -----------------
    @Override
    protected UzolStromu<K, V> newNode(K kluc, V hodnota) {
        return new UzolAVL<>(kluc, hodnota);
    }

    // ----------------------------- Pomocné funkcie ---------------------------
    private static <K extends Comparable<K>, V> int h(UzolStromu<K,V> u) {
        if (u == null) return -1;
        return ((UzolAVL<K,V>) u).getVyska();
    }
    private static <K extends Comparable<K>, V> int bf(UzolStromu<K,V> u) {
        return h(u.getLavy()) - h(u.getPravy());
    }
    private static <K extends Comparable<K>, V> void upd(UzolStromu<K,V> u) {
        if (u == null) return;
        int nv = 1 + Math.max(h(u.getLavy()), h(u.getPravy()));
        ((UzolAVL<K,V>) u).setVyska(nv);
    }

    // ------------------------------- Rotácie ---------------------------------
    // Left rotation around x; returns new root of this local subtree
    private UzolAVL<K,V> rotateLeft(UzolAVL<K,V> x) {
         if (x == null || x.getPravy() == null) throw new AssertionError("rotateLeft on null/right-null");
        UzolAVL<K,V> y = (UzolAVL<K,V>) x.getPravy();        // y becomes new top
        UzolStromu<K,V> T2 = (y == null) ? null : y.getLavy();

        // reattach y above x
        UzolStromu<K,V> p = x.getRodic();
        if (p == null) {
            koren = y;
            if (y != null) y.setRodic(null);
        } else if (p.getLavy() == x) {
            p.setLavy(y);
        } else {
            p.setPravy(y);
        }

        // x becomes left child of y
        if (y != null) {
            y.setLavy(x);        // setLavy nastaví aj x.rodic = y
        }
        x.setPravy(T2);          // T2 (môže byť null) – setPravy nastaví jeho rodiča

        // update heights: bottom -> top
        upd(x);
        upd(y);
        return (UzolAVL<K,V>) (y != null ? y : x);
    }

    // Right rotation around y; returns new root of this local subtree
    private UzolAVL<K,V> rotateRight(UzolAVL<K,V> y) {
        if (y == null || y.getLavy() == null) throw new AssertionError("rotateRight on null/left-null");
        UzolAVL<K,V> x = (UzolAVL<K,V>) y.getLavy();
        UzolStromu<K,V> T2 = (x == null) ? null : x.getPravy();

        // reattach x above y
        UzolStromu<K,V> p = y.getRodic();
        if (p == null) {
            koren = x;
            if (x != null) x.setRodic(null);
        } else if (p.getLavy() == y) {
            p.setLavy(x);
        } else {
            p.setPravy(x);
        }

        if (x != null) {
            x.setPravy(y);
        }
        y.setLavy(T2);

        // update heights
        upd(y);
        upd(x);
        return (UzolAVL<K,V>) (x != null ? x : y);
    }

    // Vyvažovanie smerom nahor od daného uzla (typicky rodič zmeneného miesta)
    private void rebalanceUp(UzolAVL<K,V> node) {
        UzolAVL<K,V> cur = node;
        while (cur != null) {
            upd(cur);
            int balance = bf(cur);

            if (balance > 1) { // left heavy
                if (bf(cur.getLavy()) < 0) { // LR
                    rotateLeft((UzolAVL<K,V>) cur.getLavy());
                }
                UzolAVL<K,V> newRoot = rotateRight(cur);
                cur = (UzolAVL<K,V>) newRoot.getRodic();
                continue;
            }
            if (balance < -1) { // right heavy
                if (bf(cur.getPravy()) > 0) { // RL
                    rotateRight((UzolAVL<K,V>) cur.getPravy());
                }
                UzolAVL<K,V> newRoot = rotateLeft(cur);
                cur = (UzolAVL<K,V>) newRoot.getRodic();
                continue;
            }
            cur = (UzolAVL<K,V>) cur.getRodic();
        }
    }

    // --------------------------- Vkladanie (AVL) -----------------------------
    @Override
    public void vloz(K kluc, V hodnota) {
        if (kluc == null) throw new IllegalArgumentException("Kľúč nesmie byť null.");

        if (koren == null) {
            koren = newNode(kluc, hodnota);  // vytvorí UzolAVL
            pocet = 1;
            return;
        }

        // čistá BST-insert (iteratívne), pamätáme rodiča pre rebalance
        UzolStromu<K,V> curr = koren, parent = null;
        int cmp = 0;
        while (curr != null) {
            parent = curr;
            cmp = kluc.compareTo(curr.getKluc());
            if (cmp < 0) curr = curr.getLavy();
            else if (cmp > 0) curr = curr.getPravy();
            else { // dublikat
                curr.setHodnota(hodnota);
                // výšky sa nemenia – nie je potrebné rebalance
                return;
            }
        }
        UzolStromu<K,V> novy = newNode(kluc, hodnota); // UzolAVL
        if (cmp < 0) parent.setLavy(novy);
        else         parent.setPravy(novy);
        pocet++;

        // rebalance od rodiča nového uzla nahor
        rebalanceUp((UzolAVL<K,V>) parent);
    }

    // ----------------------------- Mazanie (AVL) -----------------------------
    @Override
    public boolean vymaz(K kluc) {
        if (koren == null) return false;

        UzolStromu<K,V> n = koren;
        while (n != null) {
            int c = kluc.compareTo(n.getKluc());
            if (c < 0) n = n.getLavy();
            else if (c > 0) n = n.getPravy();
            else break;
        }
        if (n == null) return false;

        UzolAVL<K,V> rebalanceStart;  // odkiaľ budeme stúpať nahor

        // 2 deti → nahradíme obsahom nástupcu a zmažeme nástupcu
        if (n.getLavy() != null && n.getPravy() != null) {
            UzolStromu<K,V> suc = n.getPravy();
            while (suc.getLavy() != null) suc = suc.getLavy();
            // kopíruj kľúč a hodnotu
            n.kluc = suc.getKluc();
            n.setHodnota(suc.getHodnota());
            // teraz zmažeme "suc", ktorý má 0 alebo 1 dieťa
            UzolStromu<K,V> child = (suc.getPravy() != null) ? suc.getPravy() : null;
            rebalanceStart = (UzolAVL<K,V>) suc.getRodic();
            replaceInParent(suc, child);
        } else {
            // 0 alebo 1 dieťa
            UzolStromu<K,V> child = (n.getLavy() != null) ? n.getLavy() : n.getPravy();
            rebalanceStart = (UzolAVL<K,V>) n.getRodic();
            replaceInParent(n, child);
        }

        pocet--;
        if (rebalanceStart != null) rebalanceUp(rebalanceStart);
        else if (koren != null)     upd(koren); // keď zostal len koreň

        return true;
    }

    // lokálne pomocné (BVS má svoje private; tu potrebujeme vlastné)
    private void replaceInParent(UzolStromu<K,V> node, UzolStromu<K,V> newNode) {
        UzolStromu<K,V> p = node.getRodic();
        if (p == null) {
            koren = newNode;
            if (newNode != null) newNode.setRodic(null);
        } else if (p.getLavy() == node) {
            p.setLavy(newNode);
        } else {
            p.setPravy(newNode);
        }
    }

    // ----------------------------- O(1) výška -------------------------------
    @Override
    public int getVyska() {
        return (koren == null) ? 0 : ((UzolAVL<K,V>) koren).getVyska() + 1;
    }

    // intervalové vyhľadávanie, min/max, find, getHodnota – dedíme z BVS
}
