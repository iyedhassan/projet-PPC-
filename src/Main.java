/**
 * PROGRAMME PRINCIPAL : lance chaque étape du projet l'une après l'autre
 * et affiche, pour chaque version, l'écart avec la référence et le temps.
 *
 * Rappel : une version parallèle est CORRECTE si ecartMax == 0
 * (exactement les mêmes positions que la version séquentielle).
 */
public class Main {
    static final int N = 2000;      // nombre de particules
    static final long GRAINE = 42;  // même graine => mêmes positions de départ partout
    static final int PAS = 100;     // nombre de pas de temps

    public static void main(String[] args) throws InterruptedException {

        // =====================================================================
        // ÉTAPE 1 : la référence séquentielle (1 seul thread, le main)
        // =====================================================================
        System.out.println("=== Étape 1 : version séquentielle (référence) ===");
        Simulation ref = new Simulation(N, GRAINE);
        long t0 = System.nanoTime();
        for (int k = 0; k < PAS; k++) {
            ref.computeAccelerations(0, ref.n);
            ref.updatePositions(0, ref.n);
        }
        System.out.println("Temps : " + ms(t0) + " ms");
        int rencontresRef = 0;
        for (int i = 0; i < ref.n; i++) if (ref.aUnVoisinProche(i)) rencontresRef++;
        System.out.println("Rencontres : " + rencontresRef);
        afficherPositions(ref);

        // =====================================================================
        // ÉTAPE 2 : version parallèle simple (threads recréés à chaque pas + join)
        // =====================================================================
        System.out.println("\n=== Étape 2 : threads créés à chaque pas + join() (T = 4) ===");
        t0 = System.nanoTime();
        Simulation s2 = versionSimple(4);
        System.out.println("Écart avec la référence : " + s2.ecartMax(ref) + "   Temps : " + ms(t0) + " ms");
        afficherPositions(s2);

        // =====================================================================
        // ÉTAPE 3 : threads persistants + MonitorBarrier (3 exécutions)
        // =====================================================================
        System.out.println("\n=== Étape 3 : Workers persistants + MonitorBarrier (T = 4) ===");
        for (int essai = 1; essai <= 3; essai++) {
            Compteur c = new Compteur();
            t0 = System.nanoTime();
            Simulation s = versionWorkers(4, new MonitorBarrier(4), c, 0);
            System.out.println("Exécution " + essai + " -> écart : " + s.ecartMax(ref)
                    + "   rencontres : " + c.getTotal() + "   temps : " + ms(t0) + " ms");
        }

        // =====================================================================
        // ÉTAPE 4 : on retire une barrière pour voir le bug
        // =====================================================================
        System.out.println("\n=== Étape 4 : sans la barrière 1 (on déplace pendant que d'autres lisent) ===");
        for (int essai = 1; essai <= 3; essai++) {
            Simulation s = versionWorkers(4, new MonitorBarrier(4), new Compteur(), 1);
            System.out.println("Exécution " + essai + " -> écart : " + s.ecartMax(ref));
        }
        System.out.println("=== Étape 4 : sans la barrière 2 (on lit pendant que d'autres écrivent) ===");
        for (int essai = 1; essai <= 3; essai++) {
            Simulation s = versionWorkers(4, new MonitorBarrier(4), new Compteur(), 2);
            System.out.println("Exécution " + essai + " -> écart : " + s.ecartMax(ref));
        }

        // =====================================================================
        // ÉTAPE 5 : même chose avec LockBarrier (ReentrantLock + Condition)
        // =====================================================================
        System.out.println("\n=== Étape 5 : Workers + LockBarrier (T = 4) ===");
        Compteur c5 = new Compteur();
        t0 = System.nanoTime();
        Simulation s5 = versionWorkers(4, new LockBarrier(4), c5, 0);
        System.out.println("Écart : " + s5.ecartMax(ref) + "   rencontres : " + c5.getTotal()
                + "   temps : " + ms(t0) + " ms");

        // =====================================================================
        // ÉTAPE 6 : le compteur partagé, sans puis avec verrou
        // =====================================================================
        System.out.println("\n=== Étape 6 : compteur++ par 4 threads x 1 000 000 (attendu 4000000) ===");
        for (int essai = 1; essai <= 3; essai++) {
            System.out.println("SANS verrou, exécution " + essai + " : " + compteurSansVerrou());
        }
        for (int essai = 1; essai <= 3; essai++) {
            System.out.println("AVEC verrou, exécution " + essai + " : " + compteurAvecVerrou());
        }
        System.out.println("Rencontres (référence séquentielle) : " + rencontresRef
                + "   (parallèle avec Compteur, étape 5) : " + c5.getTotal());

        // =====================================================================
        // ÉTAPE 7 : mesures avec 1, 2 et 4 threads (meilleur temps sur 3 essais)
        // =====================================================================
        System.out.println("\n=== Étape 7 : mesures (version étape 3, N = 2000, 100 pas) ===");
        int[] nbThreads = {1, 2, 4};
        double tempsAvec1 = 0;
        System.out.println("Threads | Temps (ms) | Accélération");
        for (int T : nbThreads) {
            double meilleur = Double.MAX_VALUE;
            for (int essai = 0; essai < 3; essai++) {
                t0 = System.nanoTime();
                versionWorkers(T, new MonitorBarrier(T), new Compteur(), 0);
                meilleur = Math.min(meilleur, ms(t0));
            }
            if (T == 1) tempsAvec1 = meilleur;
            // accélération = temps avec 1 thread / temps avec T threads
            System.out.printf("   %d    | %10.1f | %.2f%n", T, meilleur, tempsAvec1 / meilleur);
        }

        // =====================================================================
        // BONUS : barrière avec des sémaphores
        // =====================================================================
        System.out.println("\n=== Bonus : Workers + SemaphoreBarrier (T = 4) ===");
        Simulation sb = versionWorkers(4, new SemaphoreBarrier(4), new Compteur(), 0);
        System.out.println("Écart : " + sb.ecartMax(ref));

        System.out.println("\nFin du programme : tous les threads sont terminés.");
    }

    // -------------------------------------------------------------------------
    // ÉTAPE 2 : à chaque pas, on crée T threads qui calculent les accélérations,
    // le main attend qu'ils aient TOUS fini (join), puis déplace lui-même tout.
    // -------------------------------------------------------------------------
    static Simulation versionSimple(int T) throws InterruptedException {
        Simulation sim = new Simulation(N, GRAINE);
        for (int k = 0; k < PAS; k++) {
            Thread[] th = new Thread[T];
            for (int t = 0; t < T; t++) {
                // Le thread t s'occupe des particules t*n/T à (t+1)*n/T - 1
                int start = t * sim.n / T;
                int end = (t + 1) * sim.n / T;
                th[t] = new Thread(() -> sim.computeAccelerations(start, end));
                th[t].start();
            }
            // Rendez-vous : on attend que tous les threads aient fini de LIRE les positions
            for (int t = 0; t < T; t++) {
                th[t].join();
            }
            sim.updatePositions(0, sim.n); // le main déplace toutes les particules
        }
        return sim;
    }

    // -------------------------------------------------------------------------
    // ÉTAPES 3 à 7 : on crée T Workers UNE SEULE FOIS, ils partagent la même
    // barrière et le même compteur. Le main attend juste leur fin avec join().
    // -------------------------------------------------------------------------
    static Simulation versionWorkers(int T, Barrier barrier, Compteur rencontres,
                                     int barriereSupprimee) throws InterruptedException {
        Simulation sim = new Simulation(N, GRAINE);
        Worker[] workers = new Worker[T];
        for (int t = 0; t < T; t++) {
            int start = t * sim.n / T;
            int end = (t + 1) * sim.n / T;
            workers[t] = new Worker(sim, start, end, barrier, rencontres, barriereSupprimee);
            workers[t].start();
        }
        for (Worker w : workers) w.join(); // attendre la fin de la simulation
        return sim;
    }

    // -------------------------------------------------------------------------
    // ÉTAPE 6.1 : compteur partagé SANS protection -> le total est faux.
    // "volatile" oblige chaque thread à vraiment lire/écrire la mémoire à chaque
    // tour (sinon Java pourrait optimiser la boucle et cacher le bug).
    // volatile NE rend PAS compteur++ sûr : lire + ajouter + écrire reste en 3 étapes.
    // -------------------------------------------------------------------------
    static volatile int compteur = 0;

    static int compteurSansVerrou() throws InterruptedException {
        compteur = 0;
        Thread[] th = new Thread[4];
        for (int t = 0; t < 4; t++) {
            th[t] = new Thread(() -> {
                for (int i = 0; i < 1_000_000; i++) compteur++; // NON SÛR !
            });
            th[t].start();
        }
        for (Thread t : th) t.join();
        return compteur;
    }

    // ÉTAPE 6.2 : même chose avec la classe Compteur (verrou) -> toujours 4 000 000.
    static int compteurAvecVerrou() throws InterruptedException {
        Compteur c = new Compteur();
        Thread[] th = new Thread[4];
        for (int t = 0; t < 4; t++) {
            th[t] = new Thread(() -> {
                for (int i = 0; i < 1_000_000; i++) c.ajouter(1);
            });
            th[t].start();
        }
        for (Thread t : th) t.join();
        return c.getTotal();
    }

    // ----- petites fonctions utilitaires -----

    // Temps écoulé depuis t0, en millisecondes
    static double ms(long t0) {
        return (System.nanoTime() - t0) / 1e6;
    }

    // Affiche les positions finales de quelques particules (pour comparer à l'œil)
    static void afficherPositions(Simulation s) {
        for (int i : new int[]{0, 1, 999, 1999}) {
            System.out.printf("  particule %4d : x = %.6f   y = %.6f%n", i, s.x[i], s.y[i]);
        }
    }
}
