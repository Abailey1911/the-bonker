package com.bonktracker;

import com.google.common.collect.ImmutableSet;
import java.awt.Color;
import java.util.Set;

/** Item ids and wording, kept apart from the client so they can be tested. */
final class BonkRules
{
	// Not in RuneLite's gameval ItemID yet (XMAS26_WRAPPING_PAPER and _2 to _4): swap these for the
	// constants once a release has them.
	static final int PAPER_RED = 35084;
	static final int PAPER_GREEN = 35086;
	static final int PAPER_GREEN_RED = 35088;
	static final int PAPER_USED = 35090;

	private static final Set<Integer> PAPERS =
		ImmutableSet.of(PAPER_RED, PAPER_GREEN, PAPER_GREEN_RED, PAPER_USED);

	private static final Color RED = new Color(255, 60, 60);
	private static final Color GREEN = new Color(60, 215, 90);
	private static final Color SNOW = new Color(245, 250, 255);

	/** Red and green only meet through white: mixed directly they turn orange and brown. */
	private static final Color[] SCORE = {RED, SNOW, GREEN, SNOW};

	/** How long the score over heads stays near one colour. */
	static final long SCORE_MS = 2500;

	/** How often the BONK! letters swap between red and green. */
	static final long POPUP_SWAP_MS = 300;

	private BonkRules()
	{
	}

	static boolean isPaper(int itemId)
	{
		return PAPERS.contains(itemId);
	}

	/** "12/5": bonks given, then received. */
	static String score(int given, int received)
	{
		return given + "/" + received;
	}

	/** The score's colour at this moment: a slow fade, the whole number at once. */
	static Color scoreColor(long nowMs)
	{
		double at = Math.floorMod(nowMs, SCORE_MS * SCORE.length) / (double) SCORE_MS;
		int i = (int) at;
		double mix = at - i;
		Color a = SCORE[i];
		Color b = SCORE[(i + 1) % SCORE.length];
		return new Color(
			(int) (a.getRed() + (b.getRed() - a.getRed()) * mix),
			(int) (a.getGreen() + (b.getGreen() - a.getGreen()) * mix),
			(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * mix));
	}

	/** The colour of one BONK! letter: plain red or plain green, neighbours opposite, swapping places. */
	static Color popupColor(int letter, long nowMs)
	{
		return (letter + nowMs / POPUP_SWAP_MS) % 2 == 0 ? RED : GREEN;
	}

	static String gaveMessage(String name, int times)
	{
		return "Bonk! You've bonked " + shown(name) + " " + times(times) + ".";
	}

	static String gotMessage(String name, int times)
	{
		return "Ow! " + shown(name) + " has bonked you " + times(times) + ".";
	}

	static String shown(String name)
	{
		return name == null ? "Someone" : name.replace('\u00A0', ' ');
	}

	private static String times(int n)
	{
		return n == 1 ? "once" : n == 2 ? "twice" : n + " times";
	}
}
