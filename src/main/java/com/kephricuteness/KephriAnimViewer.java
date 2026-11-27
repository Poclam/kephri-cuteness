package com.kephricuteness;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import com.kephricuteness.lovebug.LoveBugAnimation;
import com.kephricuteness.lovebug.LoveBugModel;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Animation;
import net.runelite.api.AnimationController;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Debug tool: places a copy of Kephri's real model next to the player and plays her animations,
 * so they can be compared with the Love Bug's moves. Purely visual and only seen by this player.
 */
@Singleton
class KephriAnimViewer extends Overlay
{
	private static final KephriCutenessConfig.ViewerAnimation[] CYCLE = {
		KephriCutenessConfig.ViewerAnimation.IDLE,
		KephriCutenessConfig.ViewerAnimation.WALK,
		KephriCutenessConfig.ViewerAnimation.RANGED,
		KephriCutenessConfig.ViewerAnimation.RANGED_RADIAL,
		KephriCutenessConfig.ViewerAnimation.MAGIC_RADIAL,
		KephriCutenessConfig.ViewerAnimation.EGG_SPECIAL,
		KephriCutenessConfig.ViewerAnimation.STUNNED,
		KephriCutenessConfig.ViewerAnimation.STUNNED_IDLE,
		KephriCutenessConfig.ViewerAnimation.STUNNED_WAKEUP,
		KephriCutenessConfig.ViewerAnimation.DEATH,
	};
	// Kephri is 5 tiles wide; stand her this far east of the player so she doesn't overlap.
	private static final int OFFSET_TILES = 5;
	// Height to draw the label at, just above her headdress.
	private static final int LABEL_HEIGHT = 980;
	// The Love Bug stands this many tiles south of the Kephri copy, so both are seen side by side from the player.
	private static final int LOVE_BUG_SOUTH_TILES = 6;
	private static final int LOVE_BUG_LABEL_HEIGHT = 760;

	private final Client client;
	private final ClientThread clientThread;
	private final KephriCutenessConfig config;
	private final EventBus eventBus;
	private final OverlayManager overlayManager;

	private RuneLiteObject kephri;
	private RuneLiteObject loveBug;
	private LoveBugModel loveBugModels;
	private KephriCutenessConfig.ViewerAnimation showing;
	private int cycleIndex;
	private int ticksOnCurrent;

	@Inject
	KephriAnimViewer(Client client, ClientThread clientThread, KephriCutenessConfig config, EventBus eventBus,
		OverlayManager overlayManager)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.config = config;
		this.eventBus = eventBus;
		this.overlayManager = overlayManager;
		this.loveBugModels = new LoveBugModel(client);
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	void start()
	{
		eventBus.register(this);
		overlayManager.add(this);
	}

	void stop()
	{
		eventBus.unregister(this);
		overlayManager.remove(this);
		clientThread.invokeLater(this::despawn);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (KephriCutenessConfig.GROUP.equals(event.getGroup()) && event.getKey().startsWith("animViewer"))
		{
			// Respawn next to the player with the new choice.
			clientThread.invokeLater(() ->
			{
				despawn();
				cycleIndex = 0;
			});
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		// Scene coordinates change when a new area loads, so put her down again afterwards.
		if (event.getGameState() == GameState.LOADING || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			despawn();
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (!config.animViewer())
		{
			despawn();
			return;
		}
		if (kephri == null && !spawn())
		{
			return; // models still loading; try again next tick
		}

		KephriCutenessConfig.ViewerAnimation choice = config.animViewerAnimation();
		if (choice != KephriCutenessConfig.ViewerAnimation.ALL)
		{
			play(choice);
			return;
		}
		int ticksEach = Math.max(1, config.animViewerSeconds() * 1000 / 600);
		if (showing == null || ++ticksOnCurrent >= ticksEach)
		{
			if (showing != null)
			{
				cycleIndex = (cycleIndex + 1) % CYCLE.length;
			}
			play(CYCLE[cycleIndex]);
		}
	}

	/** Every frame, pose the Love Bug to match how far through her animation Kephri is. */
	@Subscribe
	public void onClientTick(ClientTick tick)
	{
		RuneLiteObject k = kephri;
		KephriCutenessConfig.ViewerAnimation anim = showing;
		if (k == null || anim == null)
		{
			return;
		}
		if (!config.animViewerLoveBug())
		{
			if (loveBug != null)
			{
				loveBug.setActive(false);
				loveBug = null;
			}
			return;
		}
		if (loveBug == null)
		{
			loveBug = client.createRuneLiteObject();
			LocalPoint at = k.getLocation().plus(0, -LOVE_BUG_SOUTH_TILES * Perspective.LOCAL_TILE_SIZE);
			loveBug.setLocation(at, client.getTopLevelWorldView().getPlane());
			loveBug.setOrientation(k.getOrientation());
			loveBug.setActive(true);
		}

		double t = 0;
		AnimationController controller = k.getAnimationController();
		if (controller != null && controller.getAnimation() != null)
		{
			Animation a = controller.getAnimation();
			int length = a.isMayaAnim() ? a.getDuration() : a.getNumFrames();
			t = length > 1 ? (double) controller.getFrame() / (length - 1) : 0;
		}
		if (anim == KephriCutenessConfig.ViewerAnimation.DEAD)
		{
			t = 1; // already dead: hold the final pose
		}
		Model model = loveBugModels.frame(loveBugMove(anim), t);
		if (model != null)
		{
			loveBug.setModel(model);
		}
	}

	/** The Love Bug move that stands in for each of Kephri's animations. */
	private static LoveBugAnimation loveBugMove(KephriCutenessConfig.ViewerAnimation anim)
	{
		switch (anim)
		{
			case WALK:
				return LoveBugAnimation.WALK;
			case RANGED:
				return LoveBugAnimation.ATTACK;
			case RANGED_RADIAL:
			case MAGIC_RADIAL:
				return LoveBugAnimation.RADIAL;
			case EGG_SPECIAL:
				return LoveBugAnimation.EGG_SPECIAL;
			case STUNNED:
				return LoveBugAnimation.STUNNED;
			case STUNNED_IDLE:
				return LoveBugAnimation.STUNNED_IDLE;
			case STUNNED_WAKEUP:
				return LoveBugAnimation.STUNNED_WAKEUP;
			case DEATH:
			case DEAD:
				return LoveBugAnimation.DEATH;
			default:
				return LoveBugAnimation.IDLE;
		}
	}

	private void play(KephriCutenessConfig.ViewerAnimation anim)
	{
		if (anim == showing)
		{
			return;
		}
		Animation animation = client.loadAnimation(anim.animationId);
		if (animation == null)
		{
			return;
		}
		// Loop it until it's time for the next one.
		kephri.setAnimationController(new AnimationController(client, animation).setOnFinished(AnimationController::loop));
		showing = anim;
		ticksOnCurrent = 0;
	}

	private boolean spawn()
	{
		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return false;
		}
		Model model = loadKephriModel();
		if (model == null)
		{
			return false;
		}
		LocalPoint at = me.getLocalLocation().plus(OFFSET_TILES * Perspective.LOCAL_TILE_SIZE, 0);
		kephri = client.createRuneLiteObject();
		kephri.setModel(model);
		kephri.setLocation(at, client.getTopLevelWorldView().getPlane());
		kephri.setOrientation(1536); // face west, toward the player
		kephri.setActive(true);
		showing = null;
		return true;
	}

	/** Kephri's model built the way the game builds her NPC: merged parts, her recolors and her size. */
	private Model loadKephriModel()
	{
		NPCComposition npc = client.getNpcDefinition(NpcID.TOA_KEPHRI_BOSS_SHIELDED);
		int[] ids = npc.getModels();
		ModelData[] parts = new ModelData[ids.length];
		for (int i = 0; i < ids.length; i++)
		{
			parts[i] = client.loadModelData(ids[i]);
			if (parts[i] == null)
			{
				return null;
			}
		}
		ModelData data = client.mergeModels(parts).cloneColors();
		short[] from = npc.getColorToReplace();
		short[] to = npc.getColorToReplaceWith();
		if (from != null && to != null)
		{
			for (int i = 0; i < from.length; i++)
			{
				data.recolor(from[i], to[i]);
			}
		}
		if (npc.getWidthScale() != 128 || npc.getHeightScale() != 128)
		{
			data = data.cloneVertices().scale(npc.getWidthScale(), npc.getHeightScale(), npc.getWidthScale());
		}
		return data.light();
	}

	private void despawn()
	{
		if (kephri != null)
		{
			kephri.setActive(false);
			kephri = null;
		}
		if (loveBug != null)
		{
			loveBug.setActive(false);
			loveBug = null;
		}
		showing = null;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		RuneLiteObject k = kephri;
		KephriCutenessConfig.ViewerAnimation anim = showing;
		if (k == null || anim == null || !k.isActive())
		{
			return null;
		}
		String text = "Kephri: " + anim.label + " (" + anim.animationId + ")";
		Point p = Perspective.getCanvasTextLocation(client, g, k.getLocation(), text, LABEL_HEIGHT);
		if (p != null)
		{
			OverlayUtil.renderTextLocation(g, p, text, Color.WHITE);
		}
		RuneLiteObject bug = loveBug;
		if (bug != null && bug.isActive())
		{
			String bugText = "Love Bug: " + loveBugMove(anim).label;
			Point q = Perspective.getCanvasTextLocation(client, g, bug.getLocation(), bugText, LOVE_BUG_LABEL_HEIGHT);
			if (q != null)
			{
				OverlayUtil.renderTextLocation(g, q, bugText, new Color(255, 140, 200));
			}
		}
		return null;
	}
}
