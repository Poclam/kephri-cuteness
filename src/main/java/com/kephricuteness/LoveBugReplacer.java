package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugAnimation;
import com.kephricuteness.lovebug.LoveBugMesh;
import com.kephricuteness.lovebug.LoveBugModel;
import com.kephricuteness.lovebug.ScarabBugAnimation;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Animation;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Projectile;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;

/**
 * Replaces Kephri with the Love Bug, and her scarabs with little ladybugs, in the real fight.
 * The real NPCs stay in the game untouched (so clicking, menus and every mechanic are exactly the same);
 * they just aren't drawn, and a stand-in is drawn on their tile instead, doing the move that matches
 * whatever animation the real one is playing. The exploding scarabs (a projectile) get a tiny ladybug
 * that follows the projectile's exact path.
 */
@Singleton
class LoveBugReplacer
{
	private static final Set<Integer> KEPHRI_IDS = Set.of(
		NpcID.TOA_KEPHRI_BOSS_SHIELDED,
		NpcID.TOA_KEPHRI_BOSS_WEAK,
		NpcID.TOA_KEPHRI_BOSS_ENRAGE,
		NpcID.TOA_KEPHRI_BOSS_DEAD
	);

	/** How each scarab looks as a ladybug, and how big it is. */
	private static final class Look
	{
		final String key;
		final LoveBugMesh.Style style;
		final double scale;

		Look(String key, LoveBugMesh.Style style, double scale)
		{
			this.key = key;
			this.style = style;
			this.scale = scale;
		}
	}

	private static final Map<Integer, Look> SCARAB_LOOKS = Map.of(
		NpcID.TOA_KEPHRI_GUARDIAN_MELEE, new Look("soldier", new LoveBugMesh.Style(false, 0xD9232F, LoveBugMesh.Hat.HELMET), 0.55),
		NpcID.TOA_KEPHRI_GUARDIAN_RANGED, new Look("spitting", new LoveBugMesh.Style(false, 0x3FB04A, LoveBugMesh.Hat.BOW), 0.55),
		NpcID.TOA_KEPHRI_GUARDIAN_MAGE, new Look("arcane", new LoveBugMesh.Style(false, 0x8E46D8, LoveBugMesh.Hat.WIZARD), 0.55),
		NpcID.TOA_KEPHRI_SCARAB_RANGEKITE, new Look("agile", new LoveBugMesh.Style(false, 0xFF6FAE, LoveBugMesh.Hat.NONE), 0.17),
		// The plain scarabs in the Path of Scabaras puzzle room (the game draws them at 60/128 of the full size).
		NpcID.TOA_SCABARAS_SCARAB, new Look("puzzle", new LoveBugMesh.Style(false, 0xD9232F, LoveBugMesh.Hat.NONE), 0.26)
	);
	private static final Look EXPLODING = new Look("exploding", new LoveBugMesh.Style(false, 0xFF6FAE, LoveBugMesh.Hat.NONE), 0.27);
	/** The flying exploding scarab is drawn at heights in steps of this many units. */
	private static final int HEIGHT_STEP = 16;
	private static final int SCARAB_FRAMES = 16;
	private static final int DRAWN_GRACE_CYCLES = 5;

	private final Client client;
	private final ClientThread clientThread;
	private final KephriCutenessConfig config;
	private final EventBus eventBus;
	private final LoveBugModel models;

	private NPC kephri;
	private RuneLiteObject loveBug;
	// Each scarab and the ladybug standing in for it (null until first drawn).
	private final Map<NPC, RuneLiteObject> scarabs = new IdentityHashMap<>();
	// Each exploding scarab projectile and the ladybug following it.
	private final Map<Projectile, RuneLiteObject> exploders = new IdentityHashMap<>();
	// What the renderer hides. Read from render threads, so kept in thread-safe sets.
	private final Set<Renderable> hidden = ConcurrentHashMap.newKeySet();
	private final Set<Renderable> skipped = ConcurrentHashMap.newKeySet();
	// The last client cycle the game tried to draw each hidden thing.
	private final Map<Renderable, Integer> lastDrawn = new ConcurrentHashMap<>();
	private LoveBugDrawCallbacks hider;
	private boolean warnedNoGpu;
	// Once Kephri starts dying, how far through the death move the Love Bug has got. It only ever moves
	// forward from here and then holds the final pose, even if the game replays her death animation.
	private double deathProgress = -1;

	@Inject
	LoveBugReplacer(Client client, ClientThread clientThread, KephriCutenessConfig config, EventBus eventBus)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.config = config;
		this.eventBus = eventBus;
		this.models = new LoveBugModel(client);
	}

	void start()
	{
		eventBus.register(this);
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				for (NPC npc : client.getTopLevelWorldView().npcs())
				{
					track(npc);
				}
			}
		});
	}

	void stop()
	{
		eventBus.unregister(this);
		clientThread.invokeLater(() ->
		{
			removeAll();
			unhide();
			kephri = null;
			scarabs.clear();
			exploders.clear();
		});
	}

	private void track(NPC npc)
	{
		if (KEPHRI_IDS.contains(npc.getId()))
		{
			kephri = npc;
			deathProgress = -1;
		}
		else if (SCARAB_LOOKS.containsKey(npc.getId()))
		{
			scarabs.putIfAbsent(npc, null);
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		track(event.getNpc());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		NPC npc = event.getNpc();
		if (npc == kephri)
		{
			kephri = null;
			deathProgress = -1;
			removeLoveBug();
		}
		RuneLiteObject bug = scarabs.remove(npc);
		if (bug != null)
		{
			bug.setActive(false);
		}
		hidden.remove(npc);
		lastDrawn.remove(npc);
	}

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		Projectile p = event.getProjectile();
		if (p.getId() == SpotanimID.KEPHRI_KAMIKAZE_SCARAB && !exploders.containsKey(p))
		{
			exploders.put(p, null);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOADING || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			removeAll();
			scarabs.clear();
			exploders.clear();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick tick)
	{
		boolean wantBoss = config.loveBug() && kephri != null;
		boolean wantScarabs = config.ladybugScarabs() && (!scarabs.isEmpty() || !exploders.isEmpty());
		if (!wantBoss && !wantScarabs)
		{
			removeAll();
			unhide();
			return;
		}
		if (!hide())
		{
			// No GPU renderer to hide them with: leave the real ones showing rather than doubling up.
			removeAll();
			return;
		}

		if (wantBoss)
		{
			hidden.add(kephri);
			updateLoveBug();
		}
		else
		{
			if (kephri != null)
			{
				hidden.remove(kephri);
			}
			removeLoveBug();
		}

		if (config.ladybugScarabs())
		{
			updateScarabs();
			updateExploders();
		}
		else
		{
			removeScarabBugs();
		}
	}

	// ---- Kephri ----

	private void updateLoveBug()
	{
		LoveBugAnimation move;
		double t;
		int anim = kephri.getAnimation();
		if (anim != -1)
		{
			move = LoveBugAnimation.forKephri(anim);
			t = anim == AnimationID.NPC_KEPHRI_DEAD ? 1 : progress(anim, kephri.getAnimationFrame());
		}
		else
		{
			int pose = kephri.getPoseAnimation();
			move = LoveBugAnimation.forKephri(pose);
			t = progress(pose, kephri.getPoseAnimationFrame());
		}
		// Dying is one-way: after her death starts, stay in the death move and never go back to an
		// earlier part of it, so it plays once and then lies still until she's gone.
		boolean dying = move == LoveBugAnimation.DEATH || kephri.getId() == NpcID.TOA_KEPHRI_BOSS_DEAD;
		if (dying || deathProgress >= 0)
		{
			if (move != LoveBugAnimation.DEATH)
			{
				t = deathProgress < 0 ? 1 : deathProgress; // dead but not animating: hold where we are (or the end)
			}
			deathProgress = Math.max(deathProgress, t);
			move = LoveBugAnimation.DEATH;
			t = deathProgress;
		}
		Model model = models.frame(move, t);
		if (model == null || !recentlyDrawn(kephri))
		{
			removeLoveBug();
			return;
		}
		LocalPoint at = kephri.getLocalLocation();
		if (at == null)
		{
			return;
		}
		if (loveBug == null)
		{
			loveBug = client.createRuneLiteObject();
			loveBug.setActive(true);
		}
		loveBug.setModel(model);
		loveBug.setLocation(at, kephri.getWorldView().getPlane());
		loveBug.setOrientation(kephri.getCurrentOrientation());
	}

	// ---- Scarabs ----

	private void updateScarabs()
	{
		for (Map.Entry<NPC, RuneLiteObject> e : scarabs.entrySet())
		{
			NPC npc = e.getKey();
			Look look = SCARAB_LOOKS.get(npc.getId());
			if (look == null)
			{
				continue;
			}
			hidden.add(npc);

			int anim = npc.getAnimation();
			int frame = npc.getAnimationFrame();
			if (anim == -1)
			{
				anim = npc.getPoseAnimation();
				frame = npc.getPoseAnimationFrame();
			}
			ScarabBugAnimation move = ScarabBugAnimation.forScarab(anim);
			if (move == ScarabBugAnimation.FLY_DEATH && !npc.isDead())
			{
				// Not dying: the Arcane scarab flies up and away to teleport somewhere else in the arena.
				move = ScarabBugAnimation.FLY_AWAY;
			}
			double t = progress(anim, frame);
			ScarabBugAnimation chosen = move;
			Model model = models.frame(look.key + "/" + chosen, SCARAB_FRAMES, t,
				time -> LoveBugMesh.build(chosen.at(time), look.style), look.scale, 0);

			RuneLiteObject bug = e.getValue();
			LocalPoint at = npc.getLocalLocation();
			if (model == null || at == null || !recentlyDrawn(npc))
			{
				if (bug != null)
				{
					bug.setActive(false);
					e.setValue(null);
				}
				continue;
			}
			if (bug == null)
			{
				bug = client.createRuneLiteObject();
				bug.setActive(true);
				e.setValue(bug);
			}
			bug.setModel(model);
			bug.setLocation(at, npc.getWorldView().getPlane());
			bug.setOrientation(npc.getCurrentOrientation());
		}
	}

	/** Each exploding scarab is hidden and a tiny ladybug flies along its exact path instead. */
	private void updateExploders()
	{
		int cycle = client.getGameCycle();
		int plane = client.getTopLevelWorldView().getPlane();
		for (Iterator<Map.Entry<Projectile, RuneLiteObject>> it = exploders.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<Projectile, RuneLiteObject> e = it.next();
			Projectile p = e.getKey();
			RuneLiteObject bug = e.getValue();
			if (cycle > p.getEndCycle())
			{
				if (bug != null)
				{
					bug.setActive(false);
				}
				skipped.remove(p);
				it.remove();
				continue;
			}
			if (cycle < p.getStartCycle())
			{
				continue; // not thrown yet
			}
			skipped.add(p);
			LocalPoint at = new LocalPoint((int) p.getX(), (int) p.getY(), client.getTopLevelWorldView());
			int above = (int) (-p.getZ()) - (-Perspective.getTileHeight(client, at, plane));
			int height = Math.max(0, Math.round(above / (float) HEIGHT_STEP) * HEIGHT_STEP);
			double t = (cycle % 30) / 30.0; // wings buzzing
			Model model = models.frame(EXPLODING.key + "@" + height, 6, t,
				time -> LoveBugMesh.build(ScarabBugAnimation.FLY.at(time), EXPLODING.style), EXPLODING.scale, height);
			if (model == null)
			{
				continue;
			}
			if (bug == null)
			{
				bug = client.createRuneLiteObject();
				bug.setActive(true);
				e.setValue(bug);
			}
			bug.setModel(model);
			bug.setLocation(at, plane);
			bug.setOrientation(p.getOrientation());
		}
	}

	// ---- Shared ----

	private boolean recentlyDrawn(Renderable r)
	{
		Integer when = lastDrawn.get(r);
		return when != null && client.getGameCycle() - when <= DRAWN_GRACE_CYCLES;
	}

	/** How far through an animation a frame is, from 0 to 1. */
	private double progress(int animationId, int frame)
	{
		if (animationId == -1)
		{
			return 0;
		}
		Animation a = client.loadAnimation(animationId);
		if (a == null)
		{
			return 0;
		}
		int length = a.isMayaAnim() ? a.getDuration() : a.getNumFrames();
		return length > 1 ? Math.max(0, Math.min(1, (double) frame / (length - 1))) : 0;
	}

	/** Puts the hider in front of the GPU renderer (again, if the renderer was restarted). False if there's no GPU renderer. */
	private boolean hide()
	{
		DrawCallbacks current = client.getDrawCallbacks();
		if (current == null)
		{
			if (!warnedNoGpu)
			{
				warnedNoGpu = true;
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
					"Kephri Cuteness: the Love Bug and ladybug scarabs need the GPU plugin (or 117 HD) turned on.", null);
			}
			return false;
		}
		warnedNoGpu = false;
		if (current != hider)
		{
			hider = new LoveBugDrawCallbacks(client, current, hidden::contains, skipped::contains,
				r -> lastDrawn.put(r, client.getGameCycle()));
			client.setDrawCallbacks(hider);
		}
		return true;
	}

	private void unhide()
	{
		hidden.clear();
		skipped.clear();
		if (hider != null)
		{
			if (client.getDrawCallbacks() == hider)
			{
				client.setDrawCallbacks(hider.delegate());
			}
			hider = null;
		}
	}

	private void removeLoveBug()
	{
		if (loveBug != null)
		{
			loveBug.setActive(false);
			loveBug = null;
		}
	}

	private void removeScarabBugs()
	{
		for (Map.Entry<NPC, RuneLiteObject> e : scarabs.entrySet())
		{
			if (e.getValue() != null)
			{
				e.getValue().setActive(false);
				e.setValue(null);
			}
			hidden.remove(e.getKey());
		}
		for (Map.Entry<Projectile, RuneLiteObject> e : exploders.entrySet())
		{
			if (e.getValue() != null)
			{
				e.getValue().setActive(false);
				e.setValue(null);
			}
			skipped.remove(e.getKey());
		}
	}

	private void removeAll()
	{
		removeLoveBug();
		removeScarabBugs();
	}
}
