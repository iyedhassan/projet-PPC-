/**
 * CODE FOURNI PAR LE SUJET (étape 1) : la version séquentielle, avec UN seul thread.
 * Elle sert de RÉFÉRENCE : toutes les versions parallèles doivent donner
 * exactement les mêmes positions qu'elle.
 *
 * On peut la lancer seule, mais Main la refait aussi au début.
 */
public class Sequentiel {
    public static void main(String[] args) {
        Simulation sim = new Simulation(2000, 42);
        long t0 = System.nanoTime();
        for (int k = 0; k < 100; k++) {
            sim.computeAccelerations(0, sim.n);
            sim.updatePositions(0, sim.n);
        }
        System.out.println("Temps : " + (System.nanoTime() - t0) / 1e6 + " ms");
    }
}
