package fina;
import java.util.Arrays;
import lejos.robotics.SampleProvider;
import lejos.utility.Delay;

// recupere les donées capteurs, filtre les echos et repere les palets. 
public final class PerceptionCouleurOptiV25 {
	
    static final int VITESSE_SCAN = 80;      // degres de roue/s pendant les scans
    // Retard de l'ultrason : vient du capteur, pas des roues -> on le fige (355 ms,
    // tire du -13 deg mesure le 30 novembre 2026 a la vitesse 80 avec ECART = 12.0).
    static final long RETARD_ULTRASON_MS = 355;
    // Pendant ce retard le robot tourne de VITESSE_SCAN * DIAM / ECART deg/s -> -12.8 deg
    static final double CORRECTION = -RETARD_ULTRASON_MS / 1000.0 * VITESSE_SCAN * ActionneurCouleurOptiV25.DIAM / ActionneurCouleurOptiV25.ECART;
    static final double OFFSET_US = 8;       // en cm, l'ultrason mesure un palet 8 cm trop loin
    static final double AVANT_CAPTEUR = 8;   // en cm, ultrason devant l'axe des roues (a peu près)
    static final double MAX = 1.2;           // en m, plus loin = rien
    static final double SAUT = 0.06;         // m, saut qui sépare 2 objets
    static final double RELIEF = 0.10;       // m, le palet est 10 cm devant ses voisins
    static final int LARGEUR_MIN = 4, LARGEUR_MAX = 45; // degres
    static final double X_MIN = -15, X_MAX = 228, Y_MIN = -40, Y_MAX = 140; // zone ou chercher

    private final ActionneurCouleurOptiV25 act;
    private final SampleProvider sp, tp;
    private final float[] v = new float[1], t = new float[1];
    // Endroits ou une approche a echouée.
    private final double[] echecX = new double[60], echecY = new double[60];
    private final int[] echecN = new int[60];
    private int nbEchecs;
    private boolean scanBloque;

    PerceptionCouleurOptiV25(ActionneurCouleurOptiV25 act, SampleProvider distance, SampleProvider tactile) {
        this.act = act;
        sp = distance;
        tp = tactile;
    }

    boolean scanBloque() {
        return scanBloque;
    }

    boolean touche() { tp.fetchSample(t, 0); return t[0] == 1; }

    double mesure() {
        sp.fetchSample(v, 0);
        return (Float.isInfinite(v[0]) || Float.isNaN(v[0])) ? 99 : v[0];
    }

    double mesureSure() {             // mediane de 5 mesures
        double[] m = new double[5];
        for (int i = 0; i < 5; i++) { m[i] = mesure(); Delay.msDelay(60); }
        Arrays.sort(m);
        return m[2];
    }

    // Médiane sur 7 degres : enleve les mesures fantomes.
    // Le scan fait 180 degres  : aux deux bouts, la fenetre est plus petite.
    double[] lisser(double[] dd) {
        int n = dd.length; double[] r = new double[n];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 3), b = Math.min(n - 1, i + 3);
            double[] w = Arrays.copyOfRange(dd, a, b + 1);
            Arrays.sort(w); r[i] = w[w.length / 2];
        }
        return r;
    }

    boolean dejaRate(double px, double py) {
        for (int i = 0; i < nbEchecs; i++)
            if (echecN[i] >= 2 && Math.hypot(px - echecX[i], py - echecY[i]) < 25) return true;
        return false;
    }

    void noterEchec(double px, double py) {
        for (int i = 0; i < nbEchecs; i++)
            if (Math.hypot(px - echecX[i], py - echecY[i]) < 25) {
                echecN[i]++; echecX[i] = px; echecY[i] = py;   // suit le palet meme si la position derive
                return;
            }
        if (nbEchecs < echecX.length) {
            echecX[nbEchecs] = px; echecY[nbEchecs] = py; echecN[nbEchecs] = 1; nbEchecs++;
        }
    }
    			//fonction recherche de PAslais
    // Palet = objet etroit, nettement devant ses deux voisins, sur le terrain(pas dans un en-but, pas deja rate 2 fois)
    // . On vise le MILIEU de l'objet.
    // dist[i] = distance mesuree i degres apres capDepart, dans le sens du balayage
    // (sens = 1 : vers la droite, sens = -1 : vers la gauche).
    // Un objet sur les extremités duscan , on  ignore (on ne voit pas ses deux voisins).
    
    // on renvoie {cap vers le palet, distance mesuree (m), x palet, y palet} ou null.
    double[] chercherPalet(double[] brut, double capDepart, int sens) {
        double[] a = lisser(brut);
        int n = a.length;
        double[] best = null;
        int deb = 0;
        for (int i = 1; i <= n; i++) {
            if (i == n || Math.abs(a[i] - a[i - 1]) > SAUT) {
                int fin = i - 1; double min = 99;
                for (int k = deb; k <= fin; k++) min = Math.min(min, a[k]);
                double gauche = deb > 0 ? a[deb - 1] : 0;      // bord du scan : refuse
                double droite = fin < n - 1 ? a[fin + 1] : 0;
                int larg = fin - deb + 1;
                if (min < MAX && larg >= LARGEUR_MIN && larg <= LARGEUR_MAX
                        && gauche > min + RELIEF && droite > min + RELIEF
                        && (best == null || min < best[1])) {
                    // degres depuis capDepart dans le sens du balayage ; le retard de
                    // l'ultrason joue dans ce sens-la, la CORRECTION aussi
                    double milieu = (deb + fin) / 2.0 + CORRECTION;
                    double capPalet = act.norm(capDepart - sens * milieu);
                    double c = Math.toRadians(capPalet);
                    double dcm = min * 100 - OFFSET_US + AVANT_CAPTEUR;
                    double px = act.x + dcm * Math.cos(c), py = act.y + dcm * Math.sin(c);
                    if (px > X_MIN && px < X_MAX && py > Y_MIN && py < Y_MAX && !dejaRate(px, py))
                        best = new double[] { capPalet, min, px, py };
                }
                deb = i;
            }
        }
        return best;
    }

    // scan sur  'angle' degres (sens = 1 : vers la droite, -1 : vers la gauche),
    // a VITESSE_SCAN, une case par degre. Le cap a la fin vient des roues (angle vraiment parcouru).
    
    double[] demiScan(int angle, int sens) {
        double[] dist = new double[angle + 1];
        double capDepart = act.cap;
        scanBloque = false;
        act.g.resetTachoCount(); act.d.resetTachoCount();
        act.reglerVitesseRoues(VITESSE_SCAN);
        int w = (int) Math.round(angle * ActionneurCouleurOptiV25.ECART / ActionneurCouleurOptiV25.DIAM);
        act.g.rotate(sens * w, true); act.d.rotate(-sens * w, true);
        while (act.g.isMoving() || act.d.isMoving()) {
            double ang = sens * act.angleFait(0, 0);     // degres parcouru dans le sens du balayage
            double m = mesure();
            if (m > MAX) m = 99;
            int i = (int) ang;
            if (i >= 0 && i <= angle && (dist[i] == 0 || m < dist[i])) dist[i] = m;
        }
        act.g.waitComplete(); act.d.waitComplete();
        act.cap = act.norm(capDepart - act.angleFait(0, 0));
        if (sens * act.angleFait(0, 0) < angle * 0.9) {       // bloque (robot adverse, mur) => on se degage
            scanBloque = true;
            act.avancer(-15, ActionneurCouleurOptiV25.VITESSE);
            return null;
        }
        // degre jamais mesure : on reprend la valeur d'avant (rien n'est jete)
        for (int i = 0; i <= angle; i++) if (dist[i] == 0) dist[i] = i > 0 ? dist[i - 1] : 99;
        return chercherPalet(dist, capDepart, sens);
    }
//balayage cherche des mesures précises sur un petit nombre de degrés
    // Balayage lent de 'deg' degres (+ = droite) en mesurant, 1 case par degre.
    // Seules les mesures entre dMin et dMax (m) comptent.
    // Retourne {milieu de l'objet le plus proche (degres depuis le debut), sa distance (m)}.
    // angle issue des deux roues (pas de remise a zero des compteurs).
    double[] balayer(double deg, double tol, double dMin, double dMax) {
        int g0 = act.g.getTachoCount(), d0 = act.d.getTachoCount();
        int w = (int) Math.round(Math.abs(deg) * ActionneurCouleurOptiV25.ECART / ActionneurCouleurOptiV25.DIAM);
        int s = deg > 0 ? 1 : -1;
        int nb = (int) Math.ceil(Math.abs(deg)) + 1;
        double[] cases = new double[nb];
        act.g.setSpeed(VITESSE_SCAN); act.d.setSpeed(VITESSE_SCAN);
        act.g.rotate(s * w, true); act.d.rotate(-s * w, true);
        while (act.g.isMoving() || act.d.isMoving()) {
            double a = Math.abs((act.g.getTachoCount() - g0) - (act.d.getTachoCount() - d0)) / 2.0 * ActionneurCouleurOptiV25.DIAM / ActionneurCouleurOptiV25.ECART;
            double m = mesure();
            if (m > MAX || m < dMin || m > dMax) m = 99;   // hors de la plage attendue : ignore
            int i = (int) a;
            if (i >= 0 && i < nb && (cases[i] == 0 || m < cases[i])) cases[i] = m;
        }
        act.g.waitComplete(); act.d.waitComplete();
        act.cap = act.norm(act.cap - act.angleFait(g0, d0));
        for (int i = 0; i < nb; i++) if (cases[i] == 0) cases[i] = i > 0 ? cases[i - 1] : 99;
        // mediane sur 7 degres (enleve les mesures fantomes)
        double[] l = new double[nb];
        for (int i = 0; i < nb; i++) {
            int a = Math.max(0, i - 3), b = Math.min(nb - 1, i + 3);
            double[] f = Arrays.copyOfRange(cases, a, b + 1);
            Arrays.sort(f); l[i] = f[f.length / 2];
        }
        int best = 0;
        for (int i = 0; i < nb; i++) if (l[i] < l[best]) best = i;
        if (l[best] >= MAX) return null;
        int deb = best, fin = best;           // objet = cases proches du minimum autour de best
        while (deb > 0 && Math.abs(l[deb - 1] - l[best]) <= tol) deb--;
        while (fin < nb - 1 && Math.abs(l[fin + 1] - l[best]) <= tol) fin++;
        return new double[] { (deb + fin) / 2.0, l[best] };
    }
}
