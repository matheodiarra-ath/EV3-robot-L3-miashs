package endgame;

import lejos.hardware.Button;
import lejos.hardware.motor.EV3MediumRegulatedMotor;
import lejos.hardware.port.MotorPort;
import lejos.utility.Delay;

public final class essaipinceV2 {
    public static void main(String[] args) {
        executer();
    }

    static void executer() {
        if (!EssaisEV3.confirmer("Fermer a la main", "Pince vide = zero")) return;
        try (EV3MediumRegulatedMotor moteur = new EV3MediumRegulatedMotor(MotorPort.D)) {
            moteur.setSpeed(160);
            moteur.resetTachoCount();
            if (!regler(moteur, "1. Ouvrir pince")) return;
            int ouvert = moteur.getTachoCount();
            if (!EssaisEV3.confirmer("Placer le palet", "dans la pince")) return;
            if (!regler(moteur, "2. Serrer palet")) return;
            EssaisEV3.confirmer("Ouvert " + ouvert + " deg",
                    "Prise " + moteur.getTachoCount() + " deg");
        }
    }

    private static boolean regler(EV3MediumRegulatedMotor moteur, String titre) {
        EssaisEV3.ecran(titre, "Tenir G ou D", "Relacher = stop",
                "ENTER memoriser", "ESC quitter");
        while (true) {
            int bouton = Button.waitForAnyPress();
            if (bouton == Button.ID_ESCAPE) return false;
            if (bouton == Button.ID_ENTER) return true;
            if (bouton != Button.ID_LEFT && bouton != Button.ID_RIGHT) continue;
            try {
                if (bouton == Button.ID_RIGHT) moteur.forward();
                else moteur.backward();
                while ((Button.readButtons() & bouton) != 0 && !moteur.isStalled()) {
                    if (Button.ESCAPE.isDown()) return false;
                    Delay.msDelay(10);
                }
            } finally {
                moteur.stop();
            }
            lejos.hardware.lcd.LCD.drawString("Angle " + moteur.getTachoCount() + "     ", 0, 6);
        }
    }
}
