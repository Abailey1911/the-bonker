package com.bonktracker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/** The score over heads, and the BONK! pop-up. */
class BonkOverlay extends Overlay
{
	private static final String POPUP = "BONK!";
	private static final int ABOVE_HEAD = 60;

	private final BonkTrackerPlugin plugin;
	private final BonkTrackerConfig config;

	@Inject
	BonkOverlay(BonkTrackerPlugin plugin, BonkTrackerConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		Font before = g.getFont();
		long now = System.currentTimeMillis();
		g.setFont(FontManager.getRunescapeSmallFont());
		for (Map.Entry<Player, String> e : plugin.getLabels().entrySet())
		{
			Player p = e.getKey();
			Point at = p.getCanvasTextLocation(g, e.getValue(), p.getLogicalHeight() + ABOVE_HEAD);
			if (at != null)
			{
				OverlayUtil.renderTextLocation(g, at, e.getValue(),
					config.christmasColors() ? BonkRules.scoreColor(now) : config.scoreColor());
			}
		}

		for (Map.Entry<Player, Long> e : plugin.getPopups().entrySet())
		{
			long left = e.getValue() - now;
			if (left <= 0)
			{
				continue;
			}
			float done = 1f - left / (float) BonkTrackerPlugin.POPUP_MS;   // 0 -> 1 over its life
			g.setFont(FontManager.getRunescapeBoldFont().deriveFont(16f + 10f * done));
			Player p = e.getKey();
			Point at = p.getCanvasTextLocation(g, POPUP, p.getLogicalHeight() + ABOVE_HEAD);
			if (at != null)
			{
				int alpha = Math.max(0, Math.min(255, (int) (255 * (1.4f - done))));
				// Starts clear of the score and rises.
				drawPopup(g, at.getX(), at.getY() - 16 - (int) (30 * done), alpha, now);
			}
		}
		g.setFont(before);
		return null;
	}

	private static void drawPopup(Graphics2D g, int x, int y, int alpha, long now)
	{
		for (int i = 0; i < POPUP.length(); i++)
		{
			Color c = BonkRules.popupColor(i, now);
			OverlayUtil.renderTextLocation(g, new Point(x, y), POPUP.substring(i, i + 1),
				new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
			x += g.getFontMetrics().charWidth(POPUP.charAt(i));
		}
	}
}
