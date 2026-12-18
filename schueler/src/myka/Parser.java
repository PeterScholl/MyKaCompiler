package myka;

/**
 * Der Parser der Sprache MyKa.
 * Er prüft, ob die Tokenfolge den Regeln der Sprache entspricht. Er ist als
 * Kellerautomat (Zustand + Keller) aufgebaut; die Zustandsübergänge werden mit
 * switch-case umgesetzt.
 *
 * Alles, was mit "TODO" markiert ist, ergänzt du. Die TODOs sind in derselben
 * Reihenfolge nummeriert wie die Schritte in Aufgabe 5 des Arbeitsblatts.
 * Der Rest ist fertig.
 *
 * Diese Klasse ist statisch: Es wird nie ein Parser-Objekt erzeugt.
 */
public class Parser {
	private static String fehlertext = "";
	private static final boolean debug = false;

	// TODO 1 - Zustände (Aufgabe 5.1)
	//   Lege Konstanten für die Zustände DEINES Kellerautomaten aus Aufgabe 4 an
	//   (wie im Lexer, z. B.  private static final int Z_Block = 0;).
	//   Du brauchst auch einen Zustand für die Fehlersenke.

	private Parser() { // es wird kein Parser-Objekt erzeugt - statische Klasse
	}

	// TODO 2 - Fehler melden (Aufgabe 5.2)
	//   Schreibe eine kleine Hilfsmethode
	//      private static int fehler(String text, Token t)
	//   Sie setzt fehlertext auf eine Meldung, die die Art des Fehlers UND das Token nennt
	//   (z. B.  text + ": " + t ), und gibt den Zustand der Fehlersenke zurück.
	//   In TODO 4 kannst du dann kurz schreiben:  zustand = fehler("wenn ohne Bedingung", t);

	/**
	 * Prüft die Tokenfolge.
	 *
	 * @param tokens die Tokenfolge (vom Controller als Array übergeben)
	 * @return true, wenn das Programm den Regeln der Sprache entspricht
	 */
	public static boolean parse(Token[] tokens) {
		// WICHTIG: Bei Erfolg muss der Fehlertext genau "Success!!" lauten.
		// Die Oberfläche prüft diesen Text und nicht den Rückgabewert!
		fehlertext = "Success!!";
		if (tokens == null) {
			return true;
		}
		// TODO 3 - Keller und Startzustand (Aufgabe 5.3)
		//   Lege einen Keller an:  Stack<Character> keller = new Stack<Character>();
		//   und lege zuerst das Zeichen für den leeren Keller (Kellerboden) darauf.
		//   Lege eine Variable  int zustand  an und setze sie auf deinen Startzustand.

		// TODO 4 - die Token durchgehen (Aufgabe 5.4)
		//   Gehe in einer Schleife alle Token durch, solange der Zustand nicht die Fehlersenke ist.
		//   Ein  switch (zustand)  entscheidet, was mit dem aktuellen Token  t  geschieht.
		//   Innerhalb eines Falls prüfst du die Art des Tokens (t.getTyp(), ist(t, "wiederhole"))
		//   und, wo nötig, das oberste Kellerzeichen (keller.top()).
		//   Ist ein Token an dieser Stelle nicht erlaubt:  zustand = fehler("...", t);
		//   Tipp: Programmiere erst Befehle und Schleifen, teste, dann wenn, dann Anweisung.

		// TODO 5 - am Ende prüfen (Aufgabe 5.5)
		//   - Steht der Automat in der Fehlersenke: false zurückgeben (fehlertext ist schon gesetzt).
		//   - Sonst darf er nur akzeptieren, wenn er im normalen Zustand ist UND nur noch der
		//     Kellerboden im Keller liegt. Fehlt irgendwo ein Endwort: passende Meldung in
		//     fehlertext schreiben und false zurückgeben.
		//   - Sonst true zurückgeben. fehlertext steht dann noch auf "Success!!" (siehe oben).
		fehlertext = "Der Parser ist noch nicht implementiert (TODO in Parser.java)";
		return false; // TODO: ersetzen
	}

	/** Fertig: Ist t ein Steuerwort mit genau diesem Wert? */
	private static boolean ist(Token t, String wert) {
		return t.getTyp() == Token.T_Cont && t.getWert().equals(wert);
	}

	/** @return der Fehlertext; bei Erfolg genau "Success!!" (wird von der Oberfläche angezeigt) */
	public static String getFehlerText() {
		return fehlertext;
	}

	private static void debug(String text) {
		if (debug) {
			System.out.println("P:" + text);
		}
	}
}
