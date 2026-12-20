package com.bonktracker;

import java.awt.Color;
import java.awt.image.BufferedImage;
import net.runelite.client.ui.overlay.infobox.InfoBox;

/** Bonks given/received on the box, the rest in its tooltip. */
class BonkScoreBox extends InfoBox
{
	private final BonkTrackerPlugin plugin;
	private final BonkTrackerConfig config;

	BonkScoreBox(BufferedImage image, BonkTrackerPlugin plugin, BonkTrackerConfig config)
	{
		super(image, plugin);
		this.plugin = plugin;
		this.config = config;
	}

	@Override
	public boolean render()
	{
		return config.scoreBox() && plugin.isActive();
	}

	@Override
	public String getText()
	{
		return BonkRules.score(plugin.getTally().given(), plugin.getTally().received());
	}

	@Override
	public Color getTextColor()
	{
		return config.scoreColor();
	}

	@Override
	public String getTooltip()
	{
		BonkTally t = plugin.getTally();
		return "The Bonker</br>Bonks given: " + t.given()
			+ "</br>Bonks received: " + t.received()
			+ "</br>Players bonked: " + t.playersBonked();
	}
}
