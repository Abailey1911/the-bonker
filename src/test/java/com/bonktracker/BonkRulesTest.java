package com.bonktracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import org.junit.Test;

public class BonkRulesTest
{
	@Test
	public void allFourColoursArePaperAndPlaceholdersAreNot()
	{
		for (int id : new int[]{35084, 35086, 35088, 35090})
		{
			assertTrue(BonkRules.isPaper(id));
			assertFalse(BonkRules.isPaper(id + 1));
		}
		assertFalse(BonkRules.isPaper(-1));
	}

	@Test
	public void redAndGreenNeverMixToOrange()
	{
		for (long t = 1_700_000_000_000L, end = t + 12_000; t < end; t += 20)
		{
			Color c = BonkRules.scoreColor(t);
			int strongest = Math.max(c.getRed(), c.getGreen());
			int weaker = Math.min(c.getRed(), c.getGreen());
			assertTrue("orange or yellow: " + c, weaker < 100 || c.getBlue() >= weaker - 5 || c.getBlue() > strongest - 130);
			assertTrue(BonkRules.popupColor(0, t) != BonkRules.popupColor(1, t));
		}
	}

	@Test
	public void wording()
	{
		assertEquals("12/5", BonkRules.score(12, 5));
		assertEquals("Bonk! You've bonked Big Bob once.", BonkRules.gaveMessage("Big\u00A0Bob", 1));
		assertEquals("Ow! Bob has bonked you twice.", BonkRules.gotMessage("Bob", 2));
		assertEquals("Ow! Bob has bonked you 3 times.", BonkRules.gotMessage("Bob", 3));
	}
}
