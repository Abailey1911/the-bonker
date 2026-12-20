package com.bonktracker;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BonkTrackerConfig.GROUP)
public interface BonkTrackerConfig extends Config
{
	String GROUP = "bonk-tracker";

	@ConfigItem(
		keyName = "leftClick",
		name = "Left-click Bonk",
		description = "Make Bonk the left-click on players while you wield wrapping paper. Hold Shift for the normal left-click",
		position = 1
	)
	default boolean leftClick()
	{
		return true;
	}

	@ConfigItem(
		keyName = "overOthers",
		name = "Score over others",
		description = "Over players you've traded bonks with: how often you've bonked them/they've bonked you",
		position = 2
	)
	default boolean overOthers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "christmasColors",
		name = "Christmas colours",
		description = "The score over heads slowly fades between red, white and green. Off: use the score colour below",
		position = 3
	)
	default boolean christmasColors()
	{
		return true;
	}

	@ConfigItem(
		keyName = "scoreColor",
		name = "Score colour",
		description = "Colour of the score box, and of the score over heads when Christmas colours are off",
		position = 4
	)
	default Color scoreColor()
	{
		return new Color(255, 215, 0);
	}

	@ConfigItem(
		keyName = "popup",
		name = "BONK! pop-up",
		description = "Pop up BONK! over whoever just got bonked",
		position = 5
	)
	default boolean popup()
	{
		return true;
	}

	@ConfigItem(
		keyName = "scoreBox",
		name = "Score box",
		description = "A box with your bonks given/received; hover it for more, right-click it to reset",
		position = 6
	)
	default boolean scoreBox()
	{
		return true;
	}

	@ConfigItem(
		keyName = "announce",
		name = "Chat messages",
		description = "Say each bonk in chat (only you see it)",
		position = 7
	)
	default boolean announce()
	{
		return false;
	}
}
