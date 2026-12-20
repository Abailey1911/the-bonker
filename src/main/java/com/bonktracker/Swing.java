package com.bonktracker;

import java.util.List;
import java.util.Set;
import lombok.Value;

/** Someone holding the paper, who they're swinging at, and the scene tile they stand on. */
@Value
class Swing<K>
{
	K bonker;
	K target;
	int x;
	int y;

	/**
	 * Whose bonk made this sound? The game only says which tile it came from, which is the bonker's.
	 * Nobody bonks twice in one game tick, so when several share the tile, whoever hasn't been heard yet
	 * this tick goes first. Null if nobody fits.
	 */
	static <K> Swing<K> heardAt(List<Swing<K>> swings, int x, int y, Set<K> heardThisTick)
	{
		Swing<K> again = null;
		for (Swing<K> s : swings)
		{
			if (s.x == x && s.y == y)
			{
				if (!heardThisTick.contains(s.bonker))
				{
					return s;
				}
				again = s;
			}
		}
		return again;
	}
}
