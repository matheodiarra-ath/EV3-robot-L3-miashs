package fina;
import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.motor.EV3MediumRegulatedMotor;


/** Commande les roues et la pince et met à jour l'odometrie. */
public final class ActionneurCouleurOptiV25 {  // classe qui regrouppe l essentiel des actions
	
	
    static final double DIAM = 5.49;         // cm, 2 test: 1 m (30 novembre 2026 + 2 décembre 2026)
    static final double ECART = 12.17;       // cm, test 4 tours (2 décembre 2026) : 12.0 x 1440 / 1420
    static final int PINCE = 900, SENS = 1;
    static final int VITESSE = 400, VITESSE_APPROCHE = 200, VITESSE_LENTE = 120, VITESSE_TOUR = 150;
    static final int VITESSE_TRAJET = 550, VITESSE_TOUR_TRAJET = 240; // degres de roue/s
    static final double ANGLE_TOUR_RAPIDE = 45;       // degres de cap
    static final double DEG_PAR_CM = 360 / (Math.PI * DIAM);

    final EV3LargeRegulatedMotor g, d;
    final EV3MediumRegulatedMotor p;
    double x, y, cap; // Position (cm) et cap (degres, positif vers la gauche).

    ActionneurCouleurOptiV25(EV3LargeRegulatedMotor gauche, EV3LargeRegulatedMotor droite,
            EV3MediumRegulatedMotor pince, double departY) {
        g = gauche;
        d = droite;
        p = pince;
        y = departY;
    }

    void avancer(double cm, int vitesse) {
        int g0 = g.getTachoCount(), d0 = d.getTachoCount();
        int w = (int) Math.round(cm * DEG_PAR_CM);
        g.setSpeed(vitesse); d.setSpeed(vitesse);
        g.rotate(w, true); d.rotate(w, true);
        g.waitComplete(); d.waitComplete();
        bouger(((g.getTachoCount() - g0) + (d.getTachoCount() - d0)) / 2.0 / DEG_PAR_CM); // distance vraiment parcourue
    }

    void bouger(double cm) {
        x += cm * Math.cos(Math.toRadians(cap));
        y += cm * Math.sin(Math.toRadians(cap));
    }

    void tourner(double deg) {        // deg: + = droite, - = gauche
        tourner(deg, VITESSE_TOUR);
    }

    void tourner(double deg, int vitesse) {
        int g0 = g.getTachoCount(), d0 = d.getTachoCount();
        int w = (int) Math.round(deg * ECART / DIAM);
        reglerVitesseRoues(vitesse);
        g.rotate(w, true); d.rotate(-w, true);
        g.waitComplete(); d.waitComplete();
        cap = norm(cap - angleFait(g0, d0));  // angle vraiment fait (si bloque, il est plus petit)
    }

    double angleFait(int g0, int d0) { // + = droite
        return ((g.getTachoCount() - g0) - (d.getTachoCount() - d0)) / 2.0 * DIAM / ECART;
    }

    double norm(double a) { return ((a % 360) + 540) % 360 - 180; }

    void tournerVers(double capVoulu) { tourner(norm(cap - capVoulu)); }

    void tournerTrajet(double deg) {
        tourner(deg, Math.abs(deg) >= ANGLE_TOUR_RAPIDE ? VITESSE_TOUR_TRAJET : VITESSE_TOUR);
    }

    void reglerVitesseRoues(int vitesse) {  // def une vitesse
        g.setSpeed(vitesse); d.setSpeed(vitesse);
    }

    void rouler(int vitesse) {         // avance en continu
        reglerVitesseRoues(vitesse);
        g.forward(); d.forward();
    }

    void arret() { g.stop(true); d.stop(); g.waitComplete(); }

    void ouvrir() { p.rotate(SENS * PINCE); }  

    void fermer() { p.rotate(-SENS * PINCE); }

    void ouvrirSansAttendre() { p.rotate(SENS * PINCE, true); }

    void fermerSansAttendre() { p.rotate(-SENS * PINCE, true); }
}
