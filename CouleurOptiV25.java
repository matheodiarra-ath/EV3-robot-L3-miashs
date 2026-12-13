package fina;
import lejos.hardware.Button;
import lejos.hardware.lcd.LCD;
import lejos.hardware.motor.EV3LargeRegulatedMotor;
import lejos.hardware.motor.EV3MediumRegulatedMotor;
import lejos.hardware.port.MotorPort;
import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3TouchSensor;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.utility.Delay;

/*
 * COULEUR OPTI V2.5 (sans chrono) - ramasse les palets et les depose dans l'en-but adverse.
 *
 * Placement : sur le R de sa ligne (Y_DEPART : 0 = ligne de droite, 50 = milieu,
 *             100 = gauche), pince FERMEE, tourne vers le camp adverse. ENTREE = go.
 * Reperes   : x = vers l'en-but adverse (cm), y = vers la gauche (cm), depart (0, Y_DEPART).
 *             Palets sur x = 60/120/180 et y = 0/50/100. En-but adverse : x > 240.
 *             Mur du fond adverse : x = 270. Murs lateraux : y = -50 et y = 150.
 *
 * 1. 1er palet (code brute) : 
 * 			ouvre la pince, tout droit jusqu'au
 *    		palet (x = 60), ferme la pince, tourne de 30 deg a gauche, avance de 50 cm en
 *    		diagonale (25 cm de cote : entre deux lignes de palets, y = 25 ou 75), tourne de
 *    		30 deg a droite (cap 0), tout droit jusqu'a l'en-but (x = 240 a 270), se recale
 *   		 sur le mur du fond, depose, se recale sur le mur lateral.
 *    		Depart y = 100 : diagonale vers la droite (mur de gauche trop pres).
 * 2. En boucle jusqu'a l'arret par ECHAP :
 *    a. scan 180 (vitesse 80) autour de la direction du milieu des palets, en partant
 *       du bout le plus proche du cap actuel -> palet le plus proche (objet etroit,
 *       10 cm devant ses voisins, sur le terrain, pas dans un en-but). Rien vu : scan
 *       des 180 autres degres (sauf pres de l'en-but adverse : il va voir ailleurs).
 *    b. se place a 40 cm du palet et vise precisement (petit balayage aller-retour)
 *    c. approche : a 15 cm du palet, nouvelle mesure ultrason ; s'il voit encore
 *       quelque chose, ce n'est pas un palet (mur, robot) -> demi-tour
 *    d. pince fermee seulement si verification faite ET bouton touche
 *    e. passe dans un couloir entre les palets, va jusqu'au mur adverse (vu a
 *       l'ultrason), se recale sur le mur (cap et x), depose, recule, se recale
 *       sur le mur lateral (y)
 *    Echec : demi-tour et retour au point du scan. Un endroit rate 2 fois est ignore.
 *    Rien vu : va voir ailleurs (POINTS_RECHERCHE).
 * ECHAP maintenu = arret.
 */
public final class CouleurOptiV25 {
    static final double Y_DEPART = 0;        // 0 = ligne de droite, 50 = milieu, 100 = gauche

    public static void main(String[] args) {
        EV3LargeRegulatedMotor g = new EV3LargeRegulatedMotor(MotorPort.B);
        EV3LargeRegulatedMotor d = new EV3LargeRegulatedMotor(MotorPort.C);
        EV3MediumRegulatedMotor p = new EV3MediumRegulatedMotor(MotorPort.D);
        EV3UltrasonicSensor us = new EV3UltrasonicSensor(SensorPort.S4);
        EV3TouchSensor toucher = new EV3TouchSensor(SensorPort.S2);
        ActionneurCouleurOptiV25 act = new ActionneurCouleurOptiV25(g, d, p, Y_DEPART);
        PerceptionCouleurOptiV25 per = new PerceptionCouleurOptiV25(act,
                us.getDistanceMode(), toucher.getTouchMode());
        AgentCouleurOptiV25 agent = new AgentCouleurOptiV25(act, per);
        p.setSpeed(600);

        LCD.clear();
        LCD.drawString("COULEUR OPTI V2.5", 0, 0);
        LCD.drawString("Depart y=" + Math.round(Y_DEPART), 0, 1);
        LCD.drawString("Pince fermee", 0, 2);
        LCD.drawString("ENTREE = go", 0, 4);
        LCD.drawString("ECHAP maintenu=stop", 0, 5);
        Button.ENTER.waitForPressAndRelease();
        agent.jouer();

        g.stop(true); d.stop();
        agent.info("FIN", "ECHAP = quitter");
        Delay.msDelay(500);
        Button.ESCAPE.waitForPressAndRelease();
        g.close(); d.close(); p.close(); us.close(); toucher.close();
    }
}
