package com.bonktracker;

import java.util.LinkedHashMap;
import java.util.Map;

/** The score, with no client code so it can be tested. */
final class BonkTally
{
	private static final int GIVEN = 0;
	private static final int RECEIVED = 1;

	/** Lower-case name -> {given, received}. */
	private final Map<String, int[]> scores = new LinkedHashMap<>();

	private int given;
	private int received;

	void gave(String name)
	{
		entry(key(name))[GIVEN]++;
		given++;
	}

	void got(String name)
	{
		entry(key(name))[RECEIVED]++;
		received++;
	}

	int given()
	{
		return given;
	}

	int received()
	{
		return received;
	}

	int givenTo(String name)
	{
		return count(name, GIVEN);
	}

	int receivedFrom(String name)
	{
		return count(name, RECEIVED);
	}

	int playersBonked()
	{
		int n = 0;
		for (int[] s : scores.values())
		{
			n += s[GIVEN] > 0 ? 1 : 0;
		}
		return n;
	}

	void reset()
	{
		scores.clear();
		given = 0;
		received = 0;
	}

	/** Saved form: "name:given:received|...". RuneScape names can't hold ':' or '|'. */
	String save()
	{
		StringBuilder b = new StringBuilder();
		for (Map.Entry<String, int[]> e : scores.entrySet())
		{
			if (b.length() > 0)
			{
				b.append('|');
			}
			b.append(e.getKey()).append(':').append(e.getValue()[GIVEN]).append(':').append(e.getValue()[RECEIVED]);
		}
		return b.toString();
	}

	void load(String saved)
	{
		reset();
		if (saved == null || saved.isEmpty())
		{
			return;
		}
		for (String part : saved.split("\\|"))
		{
			String[] f = part.split(":");
			if (f.length != 3 || f[0].isEmpty())
			{
				continue;
			}
			try
			{
				int g = Math.max(0, Integer.parseInt(f[1]));
				int r = Math.max(0, Integer.parseInt(f[2]));
				if (scores.putIfAbsent(f[0], new int[]{g, r}) == null)
				{
					given += g;
					received += r;
				}
			}
			catch (NumberFormatException ignored)
			{
				// a damaged entry: skip it
			}
		}
	}

	private int count(String name, int which)
	{
		int[] s = name == null ? null : scores.get(key(name));
		return s == null ? 0 : s[which];
	}

	private int[] entry(String key)
	{
		return scores.computeIfAbsent(key, k -> new int[2]);
	}

	private static String key(String name)
	{
		return name == null ? null : name.replace('\u00A0', ' ').trim().toLowerCase();
	}
}
