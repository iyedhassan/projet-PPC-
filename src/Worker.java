/**
 * ÉTAPES 3, 4, 5, 6 : un thread "ouvrier" PERSISTANT.
 *
 * Il est créé UNE SEULE FOIS et fait les 100 pas de temps lui-même,
 * mais seulement sur SON bloc de particules [start, end[.
 *
 * À chaque pas :
 *   phase 1 : calculer les accélérations de son bloc (lit TOUTES les positions)
 *   barrière ① : attendre que tout le monde ait fini de LIRE
 *   phase 2 : déplacer les particules de son bloc (ÉCRIT ses positions)
 *   barrière ② : attendre que tout le monde ait fini d'ÉCRIRE
 *
 * À la fin, il compte les "rencontres" de son bloc et les ajoute au Compteur partagé.
 */
public class Worker extends Thread {
    private final Simulation sim;
    private final int start, end;     // son bloc de particules : start .. end-1
    private final Barrier barrier;    // le point de rendez-vous partagé par tous les Workers
    private final Compteur rencontres;
    private final int barriereSupprimee; // étape 4 : 0 = aucune, 1 = enlever ①, 2 = enlever ②

    public Worker(Simulation sim, int start, int end, Barrier barrier,
                  Compteur rencontres, int barriereSupprimee) {
        this.sim = sim;
        this.start = start;
        this.end = end;
        this.barrier = barrier;
        this.rencontres = rencontres;
        this.barriereSupprimee = barriereSupprimee;
    }

    @Override
    public void run() {
        try {
            for (int k = 0; k < 100; k++) {
                sim.computeAccelerations(start, end);
                if (barriereSupprimee != 1) barrier.await(); // ① tout le monde a fini de LIRE
                sim.updatePositions(start, end);
                if (barriereSupprimee != 2) barrier.await(); // ② tout le monde a fini d'ÉCRIRE
            }

            // Étape 6 : on compte d'abord dans une variable LOCALE (pas de partage = pas de problème)...
            int local = 0;
            for (int i = start; i < end; i++) {
                if (sim.aUnVoisinProche(i)) local++;
            }
            // ... puis on ajoute UNE SEULE FOIS au compteur partagé (protégé par un verrou).
            rencontres.ajouter(local);

        } catch (InterruptedException e) {
            // Si on interrompt le thread pendant qu'il attend, on s'arrête proprement.
            Thread.currentThread().interrupt();
        }
    }
}
