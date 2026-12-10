package endgame;

import lejos.hardware.Button;
import lejos.hardware.motor.EV3MediumRegulatedMotor;
import lejos.hardware.port.MotorPort;
import lejos.hardware.port.SensorPort;
import lejos.hardware.sensor.EV3TouchSensor;
import lejos.hardware.sensor.EV3UltrasonicSensor;
import lejos.robotics.SampleProvider;

final class EssaiPince {
    static final int VITESSE = 80;
    private static final int PAS = 5;
    private static final int ANGLE_MAX = 60;

    static void executer() {
        if (!EssaisEV3.confirmer("Pince D + S2", "Depart pince fermee")) return;
        try (EV3MediumRegulatedMotor pince = new EV3MediumRegulatedMotor(MotorPort.D);
             EV3TouchSensor tactile = new EV3TouchSensor(SensorPort.S2);
             EV3UltrasonicSensor ultrason = new EV3UltrasonicSensor(SensorPort.S4)) {
            pince.setSpeed(VITESSE);
            pince.resetTachoCount();
            SampleProvider contact = tactile.getTouchMode();
            SampleProvider distance = ultrason.getDistanceMode();
            float[] toucher = new float[contact.sampleSize()];
            float[] mesure = new float[distance.sampleSize()];
            while (true) {
                contact.fetchSample(toucher, 0);
                int angle = pince.getTachoCount();
                EssaisEV3.ecran("Pince D + S2/S4", "Angle " + angle + " deg",
                    "S2 " + (toucher[0] > 0.5f ? "appuye" : "relache"),
                    "S4 " + EssaisCapteurs.lireDistance(distance, mesure),
                    "G ferme D ouvre", "ENTER relire", "ESC menu");
                int touche = Button.waitForAnyPress();
                if (touche == Button.ID_ESCAPE) return;
                if (touche == Button.ID_RIGHT || touche == Button.ID_LEFT) {
                    int cible = angle + (touche == Button.ID_RIGHT ? PAS : -PAS);
                    cible = Math.max(0, Math.min(ANGLE_MAX, cible));
                    if (!EssaisRoues.attendrePince(pince, cible)) return;
                }
            }
        }
    }
}
