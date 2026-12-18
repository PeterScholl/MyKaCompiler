package myka;

import java.util.HashMap;

/**
 * Der Interpreter der Sprache MyKa.
 * Das Tokenarray, das vom Parser geprüft wurde, wird hier ausgeführt und steuert
 * den Roboter.
 *
 * Alles, was mit "TODO" markiert ist, ergänzt du. Die TODOs sind in derselben
 * Reihenfolge nummeriert wie die Schritte in Aufgabe 6 des Arbeitsblatts.
 * Der Rest ist fertig: Lies ihn trotzdem, vor allem execute() und executeToken().
 *
 * Diese Klasse ist statisch: Es wird nie ein Interpreter-Objekt erzeugt.
 *
 * DIE WICHTIGSTE SPIELREGEL
 * curpos zeigt immer auf das Token, das gerade bearbeitet wird.
 * - executeToken() bearbeitet das Token an curpos und zählt erst GANZ AM ENDE
 *   curpos um 1 weiter.
 * - Trifft executeToken() auf "wiederhole" bzw. "wenn", ruft es loop() bzw.
 *   bed() auf. Diese Methoden bearbeiten die ganze Struktur und lassen curpos
 *   am Ende auf ihrem LETZTEN Token stehen (endewiederhole bzw. endewenn).
 *   Dann kehren sie zu dem executeToken()-Aufruf zurück, der sie gestartet
 *   hat. Erst jetzt führt dieser Aufruf seine letzte Zeile aus: curpos++.
 *   Genau dieses curpos++ springt über das Endwort hinweg.
 * - Bei einer eigenen Anweisung ist es ähnlich: anweisung() lässt curpos auf
 *   "endeAnweisung" stehen. executeToken() setzt curpos danach zurück auf den
 *   Namen, mit dem die Anweisung aufgerufen wurde, und sein curpos++ springt
 *   über diesen Namen.
 * - Ein Endwort wird deshalb NIE an executeToken() übergeben: Die Methode, die
 *   den Block ausführt, prüft vor jedem Token mit istAktuell(...), ob sie schon
 *   am Endwort angekommen ist, und hört dann auf.
 */
public class Interpreter {

	// ===== Attribute (fertig) ============================================

	/** das Programm: alle Token, die der Parser geprüft hat */
	private static Token[] tokenliste = null;

	/**
	 * Index des Tokens in tokenliste, das gerade bearbeitet wird.
	 * tokenliste[curpos] ist also das aktuelle Token. Siehe Spielregel oben.
	 */
	private static int curpos = 0;

	/** true, sobald ein Fehler aufgetreten ist oder der Benutzer abbricht: Dann wird nichts mehr ausgeführt. */
	private static boolean fail = false;

	/** Antwort des Roboters auf die letzte Bedingung. Du liest sie über bedingungPruefen(...). */
	private static boolean result = true;

	/** Name einer eigenen Anweisung -> Index des ersten Tokens ihres Rumpfes */
	private static HashMap<String, Integer> sprungmarken = new HashMap<String, Integer>();

	/** aktuelle Schachtelungstiefe; bricht endlose Rekursion ab (Anweisung A A endeAnweisung A) */
	private static int depth = 0;
	private static final int MAX_REK_DEPTH = 200; // maximale Schachtelungstiefe

	private static MyKaController controller = null; // die Verbindung zum Roboter
	private static int waitms = 20; // Wartezeit nach jedem Befehl - damit man die Ausführung sehen kann
	private static final boolean debug = false; // debug-Ausgaben ein- und ausschalten

	private Interpreter() { // kein Objekt wird erzeugt - statische Klasse
	}

	// ===== Start und einzelnes Token (fertig) ============================

	/**
	 * Startet die Ausführung (fertig). Setzt alle Attribute auf ihre
	 * Ausgangswerte und führt dann ein Token nach dem anderen aus, bis das Ende
	 * des Programms erreicht ist oder ein Fehler auftritt.
	 *
	 * @param tokenliste - abzuarbeitende Tokenliste (vom Parser geprüft)
	 */
	public static void execute(Token[] tokenliste) {
		fail = false; // noch kein Fehler
		depth = 0; // Schachtelungstiefe auf 0 setzen
		curpos = 0; // beim ersten Token beginnen
		controller = MyKaController.getController(); // zum Aufruf von Befehlen und Abfrage von Bedingungen
		Interpreter.tokenliste = tokenliste; // übergebene Tokenliste im Attribut speichern
		sprungmarken.clear(); // alte Sprungmarken löschen
		while (curpos < tokenliste.length && !fail) { // solange kein Fehler und nicht am Ende
			executeToken(); // aktuelles Token ausführen - danach steht curpos auf dem nächsten
		}
		if (fail) {
			System.err.println("Fehler in der Ausführung!!! pos: " + curpos + " Token: "
					+ (curpos < tokenliste.length ? tokenliste[curpos] : "(hinter dem Programmende)"));
		}
	}

	/**
	 * Führt das Token an curpos aus (fertig) und setzt curpos danach auf das
	 * nächste Token.
	 *
	 * - Befehl (Schritt, ...): an den Roboter schicken.
	 * - Aufruf einer eigenen Anweisung: zum Rumpf springen, anweisung() ausführen
	 *   und zurückspringen.
	 * - "wiederhole" bzw. "wenn": curpos auf das Token DAHINTER setzen und loop()
	 *   bzw. bed() die ganze Struktur ausführen lassen. Wenn sie zurückkehren,
	 *   steht curpos auf "endewiederhole" bzw. "endewenn".
	 * - "Anweisung" (Definition): Namen und Position merken und den Rumpf
	 *   überspringen, bis curpos auf "endeAnweisung" steht.
	 *
	 * Zum Schluss curpos++. Bei einem Befehl geht es so zum nächsten Token.
	 * Hat dieser Aufruf loop() oder bed() gestartet, kommt er erst hier an, wenn
	 * die ganze Struktur fertig ist: curpos steht dann auf ihrem Endwort, und
	 * dieses curpos++ springt darüber. Nach dem Aufruf einer eigenen Anweisung
	 * springt es über den Namen, nach einer Definition über "endeAnweisung".
	 * Weil das immer hier geschieht, muss sich keine andere Methode darum kümmern.
	 */
	private static void executeToken() {
		if (fail)
			return; // Wenn Fehlerzustand - keine weitere Ausführung
		Token akt = tokenliste[curpos]; // aktuelles Token in Zwischenspeicher
		debug("curpos=" + curpos + " Tiefe=" + depth + ": " + akt.getWert()); // für debug-Ausgaben
		if (akt.getTyp() == Token.T_Move) { // ein Befehl für den Roboter
			befehlAusfuehren(akt);
		} else if (akt.getTyp() == Token.T_Bez) { // Aufruf einer eigenen Anweisung
			int pos = curpos; // Position merken
			Integer t = sprungmarken.get(akt.getWert());
			if (t == null) {
				fehler("Bezeichner existiert nicht!");
			} else {
				curpos = t; // zum Rumpf springen
				anweisung();
				curpos = pos; // und an alter Stelle weitermachen
			}
		} else if (akt.getTyp() == Token.T_Cont) { // Steuerwort
			if (akt.getWert().equals("wiederhole")) {
				curpos++; // auf die Zahl bzw. auf "solange"
				loop();
			} else if (akt.getWert().equals("wenn")) {
				curpos++; // auf die Bedingung
				bed();
			} else if (akt.getWert().equals("Anweisung")) {
				curpos++; // auf den Namen
				sprungmarken.put(tokenliste[curpos].getWert(), curpos + 1); // Rumpf beginnt hinter dem Namen
				vorlaufPassendes("endeAnweisung"); // Rumpf jetzt nicht ausführen, nur überspringen
			} else { // unmöglich nach dem Parser
				fehler("Fehler - Ausführen einer nicht ausführbaren Kontrollstruktur");
			}
		} else { // unmöglich nach dem Parser
			fehler("Fehler - Ausführen eines nicht ausführbaren Tokens!!");
		}
		curpos++; // zum nächsten Token (siehe Spielregel)
	}

	// ===== Dein Teil: Schleifen, Verzweigungen, eigene Anweisungen =======

	/**
	 * Führt eine Schleife aus. Wird von executeToken() aufgerufen, wenn es auf
	 * "wiederhole" trifft. Beim Aufruf steht curpos auf dem Token NACH
	 * "wiederhole", also auf der Zahl bzw. auf "solange". Wenn die Methode fertig
	 * ist, muss curpos auf "endewiederhole" stehen. Über dieses Endwort springt
	 * danach das curpos++ des executeToken()-Aufrufs, der loop() gestartet hat.
	 */
	private static void loop() {
		depth++; // Schachtelungstiefe um eins erhöhen und prüfen
		if (depth > MAX_REK_DEPTH)
			fehler("Maximale Rekursionstiefe erreicht!");
		if (fail)
			return;
		int pos = curpos; // Position der Zahl bzw. von "solange" merken
		if (tokenliste[pos].getTyp() == Token.T_Zahl) { // wiederhole <Zahl> mal
			// TODO 1 - wiederhole <Zahl> mal (Aufgabe 6.3)
			//   So liegen die Token im Array:
			//       pos    pos+1   pos+2     ...   ?
			//       3      mal     Schritt   ...   endewiederhole
			//   - Die Anzahl der Durchläufe steht in tokenliste[pos].getValue().
			//   - Für jeden Durchlauf: curpos auf das erste Token hinter "mal" setzen und dann
			//     executeToken() aufrufen, solange curpos NICHT auf "endewiederhole" steht
			//     (istAktuell(...)) und kein Fehler vorliegt (!fail).
			//     executeToken() setzt curpos selbst weiter - das musst du nicht tun.
			//   - Sonderfall "wiederhole 0 mal": Der Inhalt wird nie ausgeführt, aber curpos muss am
			//     Ende trotzdem auf "endewiederhole" stehen. Setze curpos auf "mal" und rufe
			//     vorlaufPassendes("endewiederhole") auf.
		} else { // wiederhole solange <Bedingung>
			// TODO 2 - wiederhole solange <Bedingung> (Aufgabe 6.4)
			//   So liegen die Token im Array:
			//       pos       pos+1          pos+2     ...   ?
			//       solange   NichtIstWand   Schritt   ...   endewiederhole
			//   - Setze curpos auf die Bedingung.
			//   - Solange kein Fehler vorliegt und bedingungPruefen(tokenliste[curpos]) true liefert:
			//       curpos hinter die Bedingung setzen, den Block wie in TODO 1 ausführen,
			//       danach curpos wieder auf die Bedingung setzen (sie wird vor JEDEM Durchlauf neu geprüft).
			//   - Trifft die Bedingung nicht mehr zu, steht curpos auf der Bedingung.
			//     Mit vorlaufPassendes("endewiederhole") kommst du ans Ende der Schleife.
		}
		depth--; // Schachtelungstiefe zurücksetzen
	}

	/**
	 * Führt eine Verzweigung aus. Wird von executeToken() aufgerufen, wenn es auf
	 * "wenn" trifft. Beim Aufruf steht curpos auf der Bedingung. Wenn die Methode
	 * fertig ist, muss curpos auf "endewenn" stehen. Über dieses Endwort springt
	 * danach das curpos++ des executeToken()-Aufrufs, der bed() gestartet hat.
	 */
	private static void bed() {
		depth++; // Schachtelungstiefe um eins erhöhen und prüfen
		if (depth > MAX_REK_DEPTH)
			fehler("Maximale Rekursionstiefe erreicht!");
		if (fail)
			return;
		// TODO 3 - wenn ... dann ... [sonst ...] endewenn (Aufgabe 6.5)
		//   So liegen die Token im Array:
		//       curpos    +1     +2            ...   [sonst ...]   endewenn
		//       IstWand   dann   LinksDrehen   ...
		//   - Bedingung wahr (bedingungPruefen(tokenliste[curpos]) liefert true):
		//       curpos hinter das "dann" setzen und executeToken() aufrufen, bis curpos auf
		//       "sonst" oder auf "endewenn" steht. Steht es auf "sonst", überspringst du den
		//       sonst-Teil mit vorlaufPassendes("endewenn").
		//   - Bedingung falsch:
		//       vorlaufPassendes("sonst", "endewenn") überspringt den dann-Teil.
		//       Steht curpos danach auf "sonst": hinter das "sonst" gehen und bis "endewenn" ausführen.
		depth--; // Schachtelungstiefe wieder reduzieren
	}

	/**
	 * Führt den Rumpf einer eigenen Anweisung aus. Wird von executeToken()
	 * aufgerufen, wenn es auf den Namen einer eigenen Anweisung trifft. Beim
	 * Aufruf steht curpos schon auf dem ersten Token des Rumpfes. Wenn die
	 * Methode fertig ist, muss curpos auf "endeAnweisung" stehen. Danach setzt
	 * executeToken() curpos zurück auf den Namen des Aufrufs.
	 */
	private static void anweisung() {
		depth++; // Schachtelungstiefe um eins erhöhen und prüfen
		if (depth > MAX_REK_DEPTH)
			fehler("Maximale Rekursionstiefe erreicht!");
		if (fail)
			return;
		// TODO 4 - den Rumpf einer eigenen Anweisung ausführen (Aufgabe 6.6)
		//   curpos steht schon auf dem ersten Token des Rumpfes (das hat executeToken() erledigt,
		//   auch das Zurückspringen danach). Führe Token aus, bis curpos auf "endeAnweisung" steht.
		//   Tipp: Das ist nur eine Schleife - wie der Block in TODO 1.
		depth--; // Schachtelungstiefe zurücksetzen
	}

	// ===== Hilfsmethoden für dich (fertig) ===============================

	/**
	 * Schickt einen Befehl an den Roboter und wartet kurz.
	 *
	 * An den Controller geht nur der WERT des Tokens, also das Wort selbst, z. B.
	 * "Schritt". MyKaController.RBefehl heißt "führe das mitgeschickte Wort aus"
	 * und ist für alle Befehle gleich.
	 *
	 * @param befehl ein Token vom Typ T_Move
	 */
	private static void befehlAusfuehren(Token befehl) {
		controller.execute(MyKaController.RBefehl, new String[] { befehl.getWert() });
		warten();
	}

	/**
	 * Fragt den Roboter, ob eine Bedingung zutrifft.
	 *
	 * Das geht über denselben Aufruf wie bei einem Befehl, mit dem Wort der
	 * Bedingung, z. B. "IstWand". Der Controller schreibt die Antwort über
	 * setResult(...) in das Attribut result, bevor der Aufruf zurückkehrt. Diese
	 * Methode gibt result zurück.
	 *
	 * @param bedingung ein Token vom Typ T_Cond
	 * @return true, wenn die Bedingung zutrifft
	 */
	private static boolean bedingungPruefen(Token bedingung) {
		controller.execute(MyKaController.RBefehl, new String[] { bedingung.getWert() });
		debug("Bedingung " + bedingung.getWert() + " ist " + result);
		return result;
	}

	/**
	 * @param wert ein Wort, z. B. "endewiederhole"
	 * @return true, wenn das Token an curpos genau dieses Wort ist
	 */
	private static boolean istAktuell(String wert) {
		return tokenliste[curpos].getWert().equals(wert);
	}

	/**
	 * Setzt curpos vorwärts, bis das Token an curpos den gesuchten Wert hat
	 * (fertig). Verschachtelte Strukturen werden dabei übersprungen: Ein inneres
	 * "endewiederhole" ist nicht das gesuchte.
	 *
	 * @param string1 - zu suchender Wert, z. B. "endewiederhole"
	 */
	private static void vorlaufPassendes(String string1) {
		vorlaufPassendes(string1, null);
	}

	/**
	 * Wie oben, aber es wird bis zu einem von ZWEI möglichen Werten gesucht
	 * (z. B. "sonst" oder "endewenn").
	 *
	 * Achtung: Das Token an curpos selbst wird nicht darauf geprüft, ob es eine
	 * neue Verschachtelung öffnet. Rufe die Methode deshalb auf einem Token auf,
	 * das keine öffnet (z. B. auf einer Bedingung, "mal" oder einem Namen).
	 */
	private static void vorlaufPassendes(String string1, String oder) {
		depth++; // Schachtelungstiefe um eins erhöhen
		if (depth > MAX_REK_DEPTH)
			fehler("Maximale Rekursionstiefe erreicht!");
		if (fail)
			return;
		debug("vorlaufPassendes ab curpos=" + curpos + " bis " + string1 + (oder != null ? " oder " + oder : ""));
		// solange keiner der beiden Werte gefunden wurde
		while (!istAktuell(string1) && !tokenliste[curpos].getWert().equals(oder)) {
			curpos++; // zum nächsten Token springen
			Token akt = tokenliste[curpos];
			if (akt.getTyp() == Token.T_Cont) { // es könnte eine neue Verschachtelung sein
				if (akt.getWert().equals("wenn")) { // neue Bedingung
					vorlaufPassendes("endewenn"); // dazu passendes Ende suchen
					curpos++; // dieses "endewenn" darf nicht doppelt gefunden werden
				} else if (akt.getWert().equals("wiederhole")) { // neue Schleife
					vorlaufPassendes("endewiederhole"); // dazu passendes Ende suchen
					curpos++; // siehe oben - nicht doppelt finden
				}
			}
		}
		debug("vorlaufPassendes fertig: curpos=" + curpos + ": " + tokenliste[curpos].getWert());
		depth--; // Schachtelungstiefe verringern
	}

	// ===== Sonstiges (fertig) ============================================

	/** Wartet nach einem Befehl kurz (waitms), damit man die Ausführung verfolgen kann. */
	private static void warten() {
		try {
			Thread.sleep(waitms);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

	public static boolean getFail() {
		return fail;
	}

	/**
	 * Hier trägt der Controller das Ergebnis der Prüfung einer Bedingung ein.
	 *
	 * @param res das Ergebnis
	 */
	public static void setResult(boolean res) {
		result = res;
	}

	private static void debug(String text) {
		if (debug)
			System.out.println("I:" + text);
	}

	/**
	 * Gibt einen Fehlertext aus (inkl. zugehörigem Token, wenn möglich) und setzt
	 * den Fehlerstatus.
	 *
	 * @param text - Fehlertext
	 */
	private static void fehler(String text) {
		text += " Pos:" + curpos;
		if (curpos < tokenliste.length) {
			text += ": " + tokenliste[curpos];
		}
		System.err.println(text);
		fail = true;
	}

	/**
	 * Hier kann die Wartezeit zwischen einzelnen Aktionen eingestellt werden.
	 *
	 * @param ms Millisekunden
	 */
	public static void setWaitTime(int ms) {
		waitms = ms;
	}

	public static int getWaitTime() {
		return waitms;
	}

	/**
	 * Macht das Abbrechen der Ausführung möglich, falls sich der Roboter z. B. in
	 * einer Endlosschleife befindet, etwa: wiederhole solange NichtIstWand
	 * LinksDrehen endewiederhole
	 */
	public static void stop() {
		fail = true; // zum Abbrechen der Ausführung
	}

}
