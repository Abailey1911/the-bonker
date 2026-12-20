package com.bonktracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class SwingTest
{
	private final Swing<String> mine = new Swing<>("me", "bob", 10, 10);

	private static String at(List<Swing<String>> swings, int x, int y, Set<String> heard)
	{
		Swing<String> s = Swing.heardAt(swings, x, y, heard);
		return s == null ? null : s.getBonker();
	}

	@Test
	public void theSoundComesFromTheBonkersTile()
	{
		List<Swing<String>> l = Arrays.asList(mine, new Swing<>("bob", "me", 11, 10));
		assertEquals("me", at(l, 10, 10, Collections.emptySet()));
		assertEquals("bob", at(l, 11, 10, Collections.emptySet()));
		assertNull("someone else's, nearby", at(l, 12, 10, Collections.emptySet()));
	}

	@Test
	public void bonkersSharingATileTakeTurns()
	{
		List<Swing<String>> l = Arrays.asList(mine, new Swing<>("ann", "bob", 10, 10));
		Set<String> heard = new HashSet<>();
		heard.add(at(l, 10, 10, heard));
		heard.add(at(l, 10, 10, heard));
		assertEquals(new HashSet<>(Arrays.asList("me", "ann")), heard);
	}

	@Test
	public void aSecondSoundInOneTickIsNotLost()
	{
		assertEquals("me", at(Collections.singletonList(mine), 10, 10, Collections.singleton("me")));
	}
}
