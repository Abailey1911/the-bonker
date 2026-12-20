package com.bonktracker;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BonkTallyTest
{
	private final BonkTally t = new BonkTally();

	@Test
	public void countsEachWayPerPlayer()
	{
		t.gave("Zezima");
		t.gave("zezima");
		t.got("Zezima");
		t.got("Bob");
		assertEquals(2, t.givenTo("Zezima"));
		assertEquals(1, t.receivedFrom("Zezima"));
		assertEquals(2, t.given());
		assertEquals(2, t.received());
		assertEquals("Bob only bonked you", 1, t.playersBonked());
		assertEquals(0, t.givenTo(null));
	}

	@Test
	public void scoresSurviveSavingAndNonBreakingSpaces()
	{
		t.gave("Big\u00A0Bob");
		t.gave("Bob");
		t.got("Big Bob");
		assertEquals("big bob:1:1|bob:1:0", t.save());

		BonkTally back = new BonkTally();
		back.load(t.save());
		assertEquals(2, back.given());
		assertEquals(1, back.received());
		assertEquals(2, back.playersBonked());
		assertEquals(1, back.receivedFrom("Big\u00A0Bob"));
	}

	@Test
	public void damagedSavesAreSkipped()
	{
		t.load("bob:x:1|:3:3|ann:2|cat:4:-1|cat:9:9");
		assertEquals(4, t.given());
		assertEquals(0, t.received());
	}

	@Test
	public void resetClearsEverything()
	{
		t.gave("Bob");
		t.got("Bob");
		t.reset();
		assertEquals("", t.save());
		assertEquals(0, t.given() + t.received());
	}
}
