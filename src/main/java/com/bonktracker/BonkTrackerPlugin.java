package com.bonktracker;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.PostMenuSort;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.InfoBoxMenuClicked;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "The Bonker",
	description = "Counts bonks given and received with wrapping paper, and makes Bonk the left-click on players",
	tags = {"bonk", "wrapping", "paper", "christmas", "counter", "left", "click", "fun"}
)
public class BonkTrackerPlugin extends Plugin
{
	static final long POPUP_MS = 1500;

	/** Cardboard tube impact: RuneLite has no names for sounds this new. */
	private static final int BONK_SOUND = 13684;

	/** How long after someone lets go of a target a bonk can still be on them. */
	private static final int FACING_TICKS = 3;

	/** A bonk with the paper uses the rubber chicken's whack. */
	private static final int BONK_ANIMATION = AnimationID.HUMAN_RUBBER_CHICKEN_ATTACK;

	private static final String KEY_SCORES = "scores";
	private static final String BONK = "Bonk";
	private static final String RESET = "Reset";
	private static final String SCORE = "Bonk score";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private BonkTrackerConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private BonkOverlay overlay;

	@Inject
	private InfoBoxManager infoBoxManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Getter
	private final BonkTally tally = new BonkTally();

	/** Every other player in view, kept from spawn and despawn events. */
	private final Set<Player> players = new HashSet<>();

	/** Bonkers heard since the last tick. */
	private final Set<Player> heardThisTick = new HashSet<>();

	/** Bonker -> the tick their last bonk was heard. */
	private final Map<Player, Integer> lastHeard = new HashMap<>();

	/** Players who started the bonk animation -> when, until it's known whether its sound played. */
	private final Map<Player, Integer> unheard = new HashMap<>();

	/** Who each player last turned to, and when: a bonk can let go of its target in the same tick. */
	private final Map<Player, Facing> facing = new HashMap<>();

	/** The score to draw over each player, rebuilt each tick. Empty while the plugin is idle. */
	@Getter
	private Map<Player, String> labels = Collections.emptyMap();

	/** Players who just got bonked -> when their pop-up ends. */
	@Getter
	private final Map<Player, Long> popups = new HashMap<>();

	/** You're wielding wrapping paper, somewhere that isn't PvP. */
	@Getter
	private boolean active;

	private BonkScoreBox scoreBox;

	private static final class Facing
	{
		final Actor target;
		final int tick;

		Facing(Actor target, int tick)
		{
			this.target = target;
			this.tick = tick;
		}
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		scoreBox = new BonkScoreBox(itemManager.getImage(BonkRules.PAPER_RED), this, config);
		scoreBox.getMenuEntries().add(new OverlayMenuEntry(MenuAction.RUNELITE_INFOBOX, RESET, SCORE));
		infoBoxManager.addInfoBox(scoreBox);
		clientThread.invoke(() ->
		{
			loadScores();
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				for (Player p : client.getTopLevelWorldView().players())
				{
					if (p != null && p != client.getLocalPlayer())
					{
						players.add(p);
					}
				}
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		infoBoxManager.removeInfoBox(scoreBox);
		scoreBox = null;
		clearScene();
		tally.reset();
	}

	private void clearScene()
	{
		players.clear();
		heardThisTick.clear();
		lastHeard.clear();
		unheard.clear();
		facing.clear();
		popups.clear();
		labels = Collections.emptyMap();
		active = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged e)
	{
		if (e.getGameState() == GameState.LOGIN_SCREEN || e.getGameState() == GameState.HOPPING)
		{
			clearScene();
		}
	}

	/** Scores are kept per RuneScape account. */
	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged e)
	{
		loadScores();
	}

	@Subscribe
	public void onPlayerSpawned(PlayerSpawned e)
	{
		if (e.getPlayer() != client.getLocalPlayer())
		{
			players.add(e.getPlayer());
		}
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned e)
	{
		Player p = e.getPlayer();
		players.remove(p);
		heardThisTick.remove(p);
		lastHeard.remove(p);
		unheard.remove(p);
		facing.remove(p);
		popups.remove(p);
		if (labels.containsKey(p))
		{
			Map<Player, String> left = new HashMap<>(labels);
			left.remove(p);
			labels = left;
		}
	}

	@Subscribe
	public void onInteractingChanged(InteractingChanged e)
	{
		if (!(e.getSource() instanceof Player))
		{
			return;
		}
		Player p = (Player) e.getSource();
		if (e.getTarget() != null)
		{
			facing.put(p, new Facing(e.getTarget(), client.getTickCount()));
		}
		else if (facing.containsKey(p))
		{
			facing.put(p, new Facing(facing.get(p).target, client.getTickCount()));   // let go just now
		}
	}

	/** One of these plays for every bonk, even when bonks come too fast for the animation to finish. */
	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed e)
	{
		Player me = client.getLocalPlayer();
		if (e.getSoundId() != BONK_SOUND || me == null || inPvp())
		{
			return;
		}
		List<Swing<Player>> swings = new ArrayList<>();
		addSwing(swings, me);
		for (Player p : players)
		{
			addSwing(swings, p);
		}
		Swing<Player> s = Swing.heardAt(swings, e.getSceneX(), e.getSceneY(), heardThisTick);
		log.debug("bonk sound: {}", s == null ? "nobody fits" : s.getBonker() == me ? "given" : s.getTarget() == me ? "received" : "others");
		if (s != null)
		{
			heardThisTick.add(s.getBonker());
			lastHeard.put(s.getBonker(), client.getTickCount());
			score(s.getBonker(), s.getTarget());
		}
	}

	private void addSwing(List<Swing<Player>> swings, Player p)
	{
		Player target = holdsPaper(p) ? targetOf(p) : null;
		if (target == null)
		{
			return;
		}
		WorldPoint at = p.getWorldLocation();
		WorldView view = client.getTopLevelWorldView();
		swings.add(new Swing<>(p, target, at.getX() - view.getBaseX(), at.getY() - view.getBaseY()));
	}

	/** With area sounds muted the game never plays one, so a swing nobody heard is scored from its animation. */
	@Subscribe
	public void onAnimationChanged(AnimationChanged e)
	{
		if (e.getActor() instanceof Player && e.getActor().getAnimation() == BONK_ANIMATION)
		{
			unheard.put((Player) e.getActor(), client.getTickCount());
		}
	}

	private void scoreUnheard(int tick)
	{
		for (Iterator<Map.Entry<Player, Integer>> it = unheard.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<Player, Integer> e = it.next();
			Player p = e.getKey();
			if (tick - e.getValue() < 2)
			{
				continue;   // its sound may still come
			}
			it.remove();
			Player target = holdsPaper(p) ? targetOf(p) : null;
			if (target != null && lastHeard.getOrDefault(p, Integer.MIN_VALUE) < e.getValue() - 1)
			{
				log.debug("bonk with no sound");
				score(p, target);
			}
		}
	}

	/**
	 * Puts the game's own Bonk option on top, which makes it the left-click. Nothing is added or removed,
	 * and it never runs in PvP, where the Plugin Hub doesn't allow attack options to be moved.
	 */
	@Subscribe
	public void onPostMenuSort(PostMenuSort e)
	{
		if (!active || !config.leftClick() || client.isMenuOpen() || client.isKeyPressed(KeyCode.KC_SHIFT))
		{
			return;
		}
		MenuEntry[] entries = client.getMenu().getMenuEntries();
		for (int i = entries.length - 1; i >= 0; i--)
		{
			if (isBonk(entries[i]))
			{
				MenuEntry bonk = entries[i];
				System.arraycopy(entries, i + 1, entries, i, entries.length - 1 - i);
				entries[entries.length - 1] = bonk;
				client.getMenu().setMenuEntries(entries);
				return;
			}
		}
	}

	private static boolean isBonk(MenuEntry entry)
	{
		return entry.getPlayer() != null && BONK.equals(Text.removeTags(entry.getOption()));
	}

	@Subscribe
	public void onGameTick(GameTick e)
	{
		Player me = client.getLocalPlayer();
		boolean pvp = inPvp();
		active = me != null && !pvp && holdsPaper(me);
		heardThisTick.clear();
		if (me == null || pvp)
		{
			unheard.clear();
		}
		scoreUnheard(client.getTickCount());

		long now = System.currentTimeMillis();
		popups.values().removeIf(until -> until < now);
		labels = active ? buildLabels() : Collections.emptyMap();
	}

	/** Counts a bonk if it was yours or it was on you. Other people's bonks are their own business. */
	private void score(Player bonker, Player target)
	{
		Player me = client.getLocalPlayer();
		if (bonker == me && target.getName() != null)
		{
			tally.gave(target.getName());
			landed(target, BonkRules.gaveMessage(target.getName(), tally.givenTo(target.getName())));
			saveScores();
		}
		else if (target == me && bonker.getName() != null)
		{
			tally.got(bonker.getName());
			landed(me, BonkRules.gotMessage(bonker.getName(), tally.receivedFrom(bonker.getName())));
			saveScores();
		}
	}

	/** The player this one is facing, or let go of in the last few ticks. */
	private Player targetOf(Player p)
	{
		Actor target = p.getInteracting();
		Facing f = facing.get(p);
		if (target == null && f != null && client.getTickCount() - f.tick <= FACING_TICKS)
		{
			target = f.target;
		}
		return target instanceof Player ? (Player) target : null;
	}

	private void landed(Player on, String message)
	{
		if (config.popup())
		{
			popups.put(on, System.currentTimeMillis() + POPUP_MS);
		}
		if (config.announce())
		{
			say(message);
		}
	}

	private Map<Player, String> buildLabels()
	{
		Map<Player, String> out = new HashMap<>();
		if (config.overOthers())
		{
			for (Player p : players)
			{
				int given = tally.givenTo(p.getName());
				int received = tally.receivedFrom(p.getName());
				if (given + received > 0)
				{
					out.put(p, BonkRules.score(given, received));
				}
			}
		}
		return out;
	}

	private static boolean holdsPaper(Player p)
	{
		PlayerComposition c = p.getPlayerComposition();
		return c != null && BonkRules.isPaper(c.getEquipmentId(KitType.WEAPON));
	}

	private boolean inPvp()
	{
		return WorldType.isPvpWorld(client.getWorldType())
			|| client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1
			|| client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
	}

	/** Right-click the score box, Reset: asks first, then wipes this account's score. */
	@Subscribe
	public void onInfoBoxMenuClicked(InfoBoxMenuClicked e)
	{
		if (e.getInfoBox() != scoreBox || !RESET.equals(e.getEntry().getOption()))
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			int answer = JOptionPane.showConfirmDialog(client.getCanvas(),
				"Reset your bonk score? Bonks given and received all go back to 0.",
				"The Bonker", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (answer == JOptionPane.YES_OPTION)
			{
				clientThread.invoke(() ->
				{
					tally.reset();
					saveScores();
				});
			}
		});
	}

	private void say(String text)
	{
		String msg = new ChatMessageBuilder().append(ChatColorType.HIGHLIGHT).append(text).build();
		chatMessageManager.queue(QueuedMessage.builder().type(ChatMessageType.CONSOLE).runeLiteFormattedMessage(msg).build());
	}

	private void loadScores()
	{
		tally.load(configManager.getRSProfileConfiguration(BonkTrackerConfig.GROUP, KEY_SCORES));
	}

	private void saveScores()
	{
		configManager.setRSProfileConfiguration(BonkTrackerConfig.GROUP, KEY_SCORES, tally.save());
	}

	@Provides
	BonkTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BonkTrackerConfig.class);
	}
}
