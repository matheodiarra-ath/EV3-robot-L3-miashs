package fina;
import lejos.hardware.Button;
import lejos.hardware.lcd.LCD;
import lejos.utility.Delay;

/* Enchaine la prise, la recherche et le depot jusqu'a l'arret manuel. */
public final class AgentCouleurOptiV25 {
    static final double DIST_VERIF = 15;     // cm reels avant le palet : nouvelle mesure
    static final double SEUIL_OBSTACLE = 0.30; // m mesures : encore vu a la verif = pas un palet
    static final double MARGE_FIN = 16;      // cm au-dela du palet avant d'abandonner
    static final double DIST_AFFINAGE = 40;  // cm reels : arret pour viser precisement
    static final double DEMI_AFFINAGE = 30;  // degres de chaque cote pour la visee fine
    static final double X_MUR = 270;         // mur du fond adverse
    static final double SEUIL_MUR = 0.20;    // m : on s'arrete a 20 cm du mur (palet dans l'en-but)
    static final double X_CROIRE_MUR = 190;  // on ne cherche le mur qu'apres x = 190
    static final double[] COULOIRS = { 25, 75 };  // y entre les lignes de palets
    static final double X_PALET_1 = 60;      // 1re ligne de palets (ligne verte)
    static final double DECALAGE_1 = 25;     // cm sur le cote : milieu entre deux lignes de palets
    static final double ANGLE_DIAG = 30;     // degres : petit virage vers le couloir (1er palet)
    // Longueur de la diagonale pour se decaler de DECALAGE_1 : 25 / sin(30) = 50 cm
    // (on avance en meme temps de 50 x cos(30) = 43 cm vers l'en-but).
    static final double DIST_DIAG = DECALAGE_1 / Math.sin(Math.toRadians(ANGLE_DIAG));
    static final double X_EN_BUT = 240;      // ligne blanche de l'en-but adverse
    static final double X_CENTRE = 120, Y_CENTRE = 50;  // milieu des palets : le scan 180 est centre dessus
    static final double[][] POINTS_RECHERCHE = { { 150, 25 }, { 150, 75 }, { 90, 25 }, { 90, 75 } };
    static final double MARGE_ARRIVEE_CM = 18;
    static final double DIST_RALENTISSEMENT_M = 0.45;
    static final double DIST_REACCELERATION_M = 0.50;
    static final double DIST_ATTENTE_PINCE_CM = 25;   // pince pas encore ouverte ici : on attend
    static final int MARGE_SCAN = 10;        // degres

    private final ActionneurCouleurOptiV25 act;
    private final PerceptionCouleurOptiV25 per;
    private int marques;
    private double derniereAvance;

    AgentCouleurOptiV25(ActionneurCouleurOptiV25 act, PerceptionCouleurOptiV25 per) {
        this.act = act;
        this.per = per;
    }

    long maintenant() { return System.currentTimeMillis(); }

    // Avance en surveillant devant : s'arrete si un robot ou un mur est a moins de 20 cm.
    void avancerSur(double cm) {
        int g0 = act.g.getTachoCount(), d0 = act.d.getTachoCount();
        int cible = (int) Math.round(cm * ActionneurCouleurOptiV25.DEG_PAR_CM);
        int vitesse = ActionneurCouleurOptiV25.VITESSE;
        act.rouler(vitesse);
        int proches = 0, dernier = 0;
        long tDepart = maintenant(), tBloc = tDepart;
        while (!arretDemande()) {
            int fait = act.g.getTachoCount() - g0;
            if (fait >= cible) break;
            double m = per.mesure();
            if (m < 0.20) { if (++proches >= 3) break; } else proches = 0;
            int suivante = vitesseTrajet((cible - fait) / ActionneurCouleurOptiV25.DEG_PAR_CM > MARGE_ARRIVEE_CM,
                    m, maintenant() - tDepart, vitesse);
            if (suivante != vitesse) {
                vitesse = suivante;
                act.reglerVitesseRoues(vitesse);
            }
            if (Math.abs(fait - dernier) > 10) { dernier = fait; tBloc = maintenant(); }
            else if (maintenant() - tBloc > 1000) break;             // bloque
        }
        act.arret();
        act.bouger(((act.g.getTachoCount() - g0) + (act.d.getTachoCount() - d0)) / 2.0 / ActionneurCouleurOptiV25.DEG_PAR_CM);
    }

    void allerA(double tx, double ty) {
        double dx = tx - act.x, dy = ty - act.y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 3) return;
        act.tournerTrajet(act.norm(act.cap - Math.toDegrees(Math.atan2(dy, dx))));
        avancerSur(dist);
    }

    int vitesseTrajet(boolean loinDeLaFin, double distanceObstacle, long tempsDepuisDepart, int vitesseActuelle) {
        double seuil = vitesseActuelle == ActionneurCouleurOptiV25.VITESSE_TRAJET ? DIST_RALENTISSEMENT_M : DIST_REACCELERATION_M;
        return loinDeLaFin && distanceObstacle >= seuil && tempsDepuisDepart >= PerceptionCouleurOptiV25.RETARD_ULTRASON_MS
                ? ActionneurCouleurOptiV25.VITESSE_TRAJET : ActionneurCouleurOptiV25.VITESSE;
    }

    boolean arretDemande() { return Button.ESCAPE.isDown(); }

    void info(String l1, String l2) {
        LCD.clear();
        LCD.drawString("Marques: " + marques, 0, 0);
        LCD.drawString("x" + Math.round(act.x) + " y" + Math.round(act.y) + " c" + Math.round(act.cap), 0, 1);
        LCD.drawString(l1, 0, 3);
        LCD.drawString(l2, 0, 4);
    }

    // Scan 180 : balaie de 90 d'un cote a 90 de l'autre cote de la direction du
    // milieu des palets. Le robot commence par le bout le plus proche de son cap
    // actuel et balaie vers l'autre bout. (Avant, il partait toujours du bout gauche :
    // quand il regardait le mur de gauche apres recalerY, il tournait de ~170 deg a
    // droite pour s'y placer puis balayait encore 180 deg a droite : un tour complet
    // pour rien.) Rien vu : il balaie l'autre moitie dans le meme sens (avec
    // MARGE_SCAN de chaque cote : un palet coupe par le bord du 1er demi-scan est vu
    // en entier dans le 2e).
    double[] scan() {
        double capCentre = Math.toDegrees(Math.atan2(Y_CENTRE - act.y, X_CENTRE - act.x));
        // bout gauche (capCentre + 90, balayage vers la droite) ou bout droit
        // (capCentre - 90, balayage vers la gauche) : le moins de virage possible
        int sens = Math.abs(act.norm(act.cap - (capCentre + 90))) <= Math.abs(act.norm(act.cap - (capCentre - 90))) ? 1 : -1;
        act.tournerVers(capCentre + sens * 90);
        Delay.msDelay(PerceptionCouleurOptiV25.RETARD_ULTRASON_MS);       // l'ultrason a fini de voir le virage
        double[] r = per.demiScan(180, sens);
        if (r != null || per.scanBloque() || arretDemande()) return r;
        // Pres de l'en-but adverse (juste apres un depot), l'autre moitie ne regarde que
        // l'en-but, ou un palet est de toute facon refuse (x > X_MAX) : 200 degres pour
        // rien, on va directement voir ailleurs (POINTS_RECHERCHE).
        if (act.x > PerceptionCouleurOptiV25.X_MAX - 25) return null;
        info("Scan...", "autre moitie");
        act.tourner(-sens * MARGE_SCAN);         // revient un peu en arriere
        Delay.msDelay(PerceptionCouleurOptiV25.RETARD_ULTRASON_MS);
        return per.demiScan(180 + 2 * MARGE_SCAN, sens);
    }

    // Le robot se place a DIST_AFFINAGE du palet, puis fait un petit balayage
    // aller-retour de +-30 degres. Le retard de l'ultrason est le meme dans les
    // deux sens, donc la moyenne des deux milieux donne la vraie direction.
    // Ne compte que les mesures proches de la distance attendue (ignore les
    // mesures fantomes et le decor). Retourne la distance mesuree (m).
    // 'reel' = distance reelle estimee du palet (cm).
    double affiner(double reel) {
        if (Math.abs(reel - DIST_AFFINAGE) > 3) act.avancer(reel - DIST_AFFINAGE, ActionneurCouleurOptiV25.VITESSE);
        double attendu = (DIST_AFFINAGE + PerceptionCouleurOptiV25.OFFSET_US) / 100;
        act.tourner(-DEMI_AFFINAGE);
        double[] a = per.balayer(2 * DEMI_AFFINAGE, 0.03, attendu - 0.10, attendu + 0.10);
        double[] b = per.balayer(-2 * DEMI_AFFINAGE, 0.03, attendu - 0.10, attendu + 0.10);
        boolean ok = a != null && b != null;
        double c1 = ok ? -DEMI_AFFINAGE + a[0] : 0, c2 = ok ? DEMI_AFFINAGE - b[0] : 0;
        if (ok && Math.abs(c1 - c2) > 30) ok = false;
        double centre = ok ? (c1 + c2) / 2 : 0;
        act.tourner(centre + DEMI_AFFINAGE);      // on est a DEMI_AFFINAGE a gauche
        info("Visee " + (ok ? Math.round(centre) + " deg" : "gardee"), "");
        return ok ? Math.min(a[1], b[1]) : attendu;
    }

    // 1 = attrape, 0 = obstacle (pas un palet), -1 = rien touche
    int approche(double mesureM) {
        double reel = mesureM * 100 - PerceptionCouleurOptiV25.OFFSET_US;                 // distance reelle en cm
        int verif = (int) Math.round((reel - DIST_VERIF) * ActionneurCouleurOptiV25.DEG_PAR_CM);
        int maxi = (int) Math.round((reel + MARGE_FIN) * ActionneurCouleurOptiV25.DEG_PAR_CM);
        boolean verifFaite = verif <= 0, tch = false, obstacle = false;

        act.ouvrir();
        act.g.resetTachoCount(); act.d.resetTachoCount();
        act.rouler(verifFaite ? ActionneurCouleurOptiV25.VITESSE_LENTE : ActionneurCouleurOptiV25.VITESSE_APPROCHE);
        int dernier = 0; long tBloc = maintenant();
        while (true) {
            int fait = act.g.getTachoCount();
            tch = per.touche();
            if (!verifFaite && (fait >= verif || tch)) {         // verification a 15 cm
                act.arret();
                Delay.msDelay(300);
                verifFaite = true;
                double m = per.mesureSure();
                info("Verif " + Math.round(m * 100) + " cm", "");
                if (m < SEUIL_OBSTACLE) { obstacle = true; break; }
                if (tch) break;
                act.rouler(ActionneurCouleurOptiV25.VITESSE_LENTE);
                tBloc = maintenant();
            }
            if (tch && verifFaite) break;                       // double validation
            if (fait >= maxi) break;                            // securite
            if (arretDemande()) break;
            if (Math.abs(fait - dernier) > 10) { dernier = fait; tBloc = maintenant(); }
            else if (maintenant() - tBloc > 1500) break;        // bloque
        }
        act.arret();
        derniereAvance = act.g.getTachoCount() / ActionneurCouleurOptiV25.DEG_PAR_CM;
        act.bouger(derniereAvance);
        act.fermer();
        if (obstacle) return 0;
        return (tch && verifFaite) ? 1 : -1;
    }

    double couloirProche(double yy) {
        double best = COULOIRS[0];
        for (double c : COULOIRS) {
            double e = Math.abs(c - yy) - Math.abs(best - yy);
            if (e < -0.5 || (Math.abs(e) <= 0.5 && Math.abs(c - 50) < Math.abs(best - 50))) best = c;
        }
        return best;
    }

    // Avance vite dans le couloir degage, puis reprend la vitesse d'origine pres du mur.
    boolean allerAuMur() {
        double x0 = act.x;
        if (x0 >= X_CROIRE_MUR - MARGE_ARRIVEE_CM) {
            // Ecarte les echos du virage avant de valider un mur deja proche.
            Delay.msDelay(PerceptionCouleurOptiV25.RETARD_ULTRASON_MS);
            if (arretDemande()) return false;
        }
        act.g.resetTachoCount(); act.d.resetTachoCount();
        int vitesse = ActionneurCouleurOptiV25.VITESSE;
        act.rouler(vitesse);
        int proches = 0, dernier = 0;
        long tDepart = maintenant(), tBloc = tDepart;
        double mur = -1;
        boolean bloque = false, securite = false;
        while (!arretDemande()) {
            int fait = act.g.getTachoCount();
            double xa = x0 + fait / ActionneurCouleurOptiV25.DEG_PAR_CM;
            double m = per.mesure();
            boolean zoneMur = xa > X_CROIRE_MUR;
            if (zoneMur && m < SEUIL_MUR) {
                if (++proches >= 3) { mur = m; break; }
            } else proches = 0;
            if (xa > X_MUR + 20) { securite = true; break; }
            int suivante = vitesseTrajet(!zoneMur, m, maintenant() - tDepart, vitesse);
            if (suivante != vitesse) {
                vitesse = suivante;
                act.reglerVitesseRoues(vitesse);
            }
            if (Math.abs(fait - dernier) > 10) { dernier = fait; tBloc = maintenant(); }
            else if (maintenant() - tBloc > 1000) { bloque = true; break; }
        }
        act.arret();
        act.bouger(act.g.getTachoCount() / ActionneurCouleurOptiV25.DEG_PAR_CM);
        if (bloque && act.x > 150) { double m = per.mesureSure(); if (m < 0.30) mur = m; }
        if (mur > 0) { act.x = X_MUR - mur * 100 - PerceptionCouleurOptiV25.AVANT_CAPTEUR; return true; }
        return securite;
    }

    // Face au mur du fond : trouve la perpendiculaire (distance la plus courte)
    // par un aller-retour (le retard de l'ultrason s'annule) -> recale cap et x.
    void recalerSurMur() {
        act.tourner(-30);                         // 30 degres a gauche
        double[] a = per.balayer(60, 0.02, 0, 0.6);   // aller vers la droite
        double[] b = per.balayer(-60, 0.02, 0, 0.6);  // retour vers la gauche
        if (a == null || b == null) { act.tourner(30); return; }
        double c1 = -30 + a[0], c2 = 30 - b[0];
        double perp = (c1 + c2) / 2;          // + = a droite du cap d'arrivee
        act.tourner(perp + 30);                   // on est a 30 a gauche : on se met face au mur
        double m = Math.min(a[1], b[1]);
        if (Math.abs(c1 - c2) < 30 && m < 0.6) {
            act.cap = 0;
            act.x = X_MUR - m * 100 - PerceptionCouleurOptiV25.AVANT_CAPTEUR;
        }
    }

    // Tourne vers le mur lateral le plus proche et recale y dessus.
    void recalerY() {
        double capMur = act.y < 50 ? -90 : 90;
        act.tournerVers(capMur);
        // La pince a pu finir de se fermer pendant le virage.
        act.p.waitComplete();
        double m = per.mesureSure();
        if (m < 1.6) {
            double ny = capMur < 0 ? -50 + m * 100 + PerceptionCouleurOptiV25.AVANT_CAPTEUR : 150 - m * 100 - PerceptionCouleurOptiV25.AVANT_CAPTEUR;
            if (Math.abs(ny - act.y) < 60) act.y = ny;
        }
    }

    // Robot a ~20 cm du mur du fond, palet dans la pince : se recale, lache, recule.
    void lacherAuMur() {
        act.avancer(-6, ActionneurCouleurOptiV25.VITESSE);
        recalerSurMur();
        // Le palet est ~13 cm devant l'axe : axe a x >= 240 -> palet a x >= 253, bien
        // dans l'en-but (240-270). x vient d'etre recale sur le mur, on s'y fie.
        act.avancer(Math.min(25, Math.max(6, X_EN_BUT - act.x)), ActionneurCouleurOptiV25.VITESSE);
        act.ouvrir();
        act.avancer(-20, ActionneurCouleurOptiV25.VITESSE);
        act.fermerSansAttendre();
        marques++;
        info("Depose !", "");
        recalerY();
    }

    // Retourne true si le palet est depose ou garde a l'arret.
    boolean deposer() {
        double couloir = couloirProche(act.y);
        for (int essai = 0; essai < 3 && !arretDemande(); essai++) {
            info("Vers l'en-but", "couloir " + Math.round(couloir));
            allerA(act.x, couloir);               // se met entre deux lignes de palets
            act.tournerTrajet(act.norm(act.cap));
            if (allerAuMur()) {
                if (arretDemande()) return true; // arret manuel : on garde le palet
                lacherAuMur();
                return true;
            }
            // bloque avant le mur (robot adverse ?) : on recule et on change de couloir
            info("Bloque", "autre couloir");
            act.avancer(-15, ActionneurCouleurOptiV25.VITESSE);
            couloir = couloir <= 25 ? couloir + 50 : couloir - 50;
        }
        return false;
    }

    // Le palet est sur notre ligne a x = 60. Il est pris quand le bouton est touche
    // (ou, au pire, a 10 cm apres sa position : la pince le ramasse quand meme).
    void premierPalet() {
        info("1er palet", "tout droit");
        act.ouvrirSansAttendre();
        act.g.resetTachoCount(); act.d.resetTachoCount();
        int maxi = (int) Math.round((X_PALET_1 + 10) * ActionneurCouleurOptiV25.DEG_PAR_CM);
        int attentePince = (int) Math.round(DIST_ATTENTE_PINCE_CM * ActionneurCouleurOptiV25.DEG_PAR_CM);
        act.rouler(ActionneurCouleurOptiV25.VITESSE);
        while (!arretDemande() && act.g.getTachoCount() < maxi && !per.touche()) {
            if (act.g.getTachoCount() >= attentePince && act.p.isMoving()) {   // pince pas encore ouverte
                act.arret(); act.p.waitComplete(); act.rouler(ActionneurCouleurOptiV25.VITESSE);
            }
        }
        act.arret();
        act.bouger(act.g.getTachoCount() / ActionneurCouleurOptiV25.DEG_PAR_CM);
        act.fermer();
        if (arretDemande()) return;
        // Diagonale vers le couloir (entre deux lignes de palets, y = 25 ou 75), sans
        // quart de tour : virage de 30 deg, 50 cm tout droit (25 cm de cote, 43 cm vers
        // l'en-but), virage de 30 deg dans l'autre sens -> cap 0, dans le couloir.
        // Le robot a pris le palet avec l'axe des roues vers x = 46 ; il arrive dans le
        // couloir vers x = 89, avant la 2e ligne de palets (x = 120).
        // Depart a gauche (y = 100) : a gauche il n'y aurait que 25 cm jusqu'au mur
        // lateral, le robot taperait le coin du terrain en se recalant -> diagonale
        // vers la droite -> y = 75.
        info("1er palet", "diagonale");
        double sens = CouleurOptiV25.Y_DEPART >= 100 ? -1 : 1;  // 1 = gauche, -1 = droite
        act.tournerVers(sens * ANGLE_DIAG);
        act.avancer(DIST_DIAG, ActionneurCouleurOptiV25.VITESSE);
        act.tournerVers(0);
        // Tout droit jusqu'a l'en-but : allerAuMur roule vite jusqu'a x = 190 (table),
        // puis s'arrete quand l'ultrason voit le mur du fond a 20 cm : l'axe des roues
        // est alors a x = 270 - 20 - 8 = 242 (> 240 : le palet est dans l'en-but).
        info("1er palet", "vers l'en-but");
        if (allerAuMur()) { if (!arretDemande()) lacherAuMur(); }
        else deposer();                          // bloque avant (robot adverse) : methode normale
    }

    void jouer() {
        // ---- 1. Premier palet ----
        premierPalet();

        // ---- 2. Boucle : scan, attraper, deposer ----
        int rien = 0;
        while (!arretDemande()) {
            info("Scan...", "");
            double[] r = scan();
            if (arretDemande()) break;
            if (r == null) {                  // rien vu : on change de point de vue (deplacement sur la map
                double[] pt = POINTS_RECHERCHE[rien];
                rien = (rien + 1) % POINTS_RECHERCHE.length;
                info("Rien vu", "vers " + Math.round(pt[0]) + "," + Math.round(pt[1]));
                allerA(pt[0], pt[1]);
                continue;
            }
            info("Palet vu", "cap " + Math.round(r[0]) + " d " + Math.round(r[1] * 100 - PerceptionCouleurOptiV25.OFFSET_US));
            act.tournerVers(r[0]);
            double reel = r[1] * 100 - PerceptionCouleurOptiV25.OFFSET_US;     // distance reelle du palet (cm)
            double mes = affiner(reel);               // se place a 40 cm et vise precisement
            int res = approche(mes);
            // pour revenir au point du scan si echec (affiner n'avance que si l'ecart > 3 cm)
            if (Math.abs(reel - DIST_AFFINAGE) > 3) derniereAvance += reel - DIST_AFFINAGE;
            if (res == 1) {
                deposer();
            } else {
                per.noterEchec(r[2], r[3]);
                info(res == 0 ? "Obstacle" : "Rien touche", "demi-tour");
                if (arretDemande()) break;
                act.tournerTrajet(180);
                avancerSur(derniereAvance);        // repart d'ou il venait
            }
        }
    }
}
