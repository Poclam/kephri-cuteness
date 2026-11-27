package com.kephricuteness;

import com.google.inject.Provides;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.GraphicsObject;
import net.runelite.api.GroundObject;
import net.runelite.api.ItemComposition;
import net.runelite.api.JagexColor;
import net.runelite.api.MenuEntry;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.Scene;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GraphicsObjectCreated;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.PostItemComposition;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.events.SoundEffectPlayed;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "Kephri Cuteness",
	description = "Makes the Kephri fight in Tombs of Amascut cute: no more dung",
	tags = {"toa", "tombs", "amascut", "kephri", "dung", "reskin", "recolor", "cute"}
)
public class KephriCutenessPlugin extends Plugin
{
	private static final Set<Integer> KEPHRI_IDS = Set.of(
		NpcID.TOA_KEPHRI_BOSS_SHIELDED,
		NpcID.TOA_KEPHRI_BOSS_WEAK,
		NpcID.TOA_KEPHRI_BOSS_ENRAGE,
		NpcID.TOA_KEPHRI_BOSS_DEAD
	);

	private static final Set<Integer> DUNG_SPOTANIMS = Set.of(
		SpotanimID.KEPHRI_DUNG_DROP,
		SpotanimID.PROJECTILE_DUNGBALL01,
		SpotanimID.PROJECTILE_DUNGBALL02,
		SpotanimID.SPOTANIM_DUNGBALL_EXPLOSION01
	);

	// Dung decoration on Kephri's floor. It loads with the room, before Kephri appears.
	private static final Set<Integer> SPLAT_IDS = Set.of(
		ObjectID.TOA_KEPHRI_DUNG01,
		ObjectID.TOA_KEPHRI_DUNG02,
		ObjectID.TOA_KEPHRI_DUNG03,
		ObjectID.TOA_KEPHRI_DUNG01_TILE,
		ObjectID.TOA_KEPHRI_DUNG02_TILE,
		ObjectID.TOA_KEPHRI_DUNG03_TILE
	);

	// Eggs left on the floor by Kephri's egg special. They stay different colors so you can tell them apart.
	private static final int EGG_EXPLODE = NpcID.KEPHRI_EGG_EXPLODE;
	private static final int EGG_HATCH = NpcID.KEPHRI_EGG_HATCH;
	private static final int SWARM = NpcID.TOA_KEPHRI_SHIELD_SCARAB;

	// The heart crystal model is about 27 units tall; 3x makes it about fireball sized.
	private static final int HEART_SCALE = 128 * 3;
	private static final int HEART_HALF_HEIGHT = 40;
	private static final int HEART_HEIGHT_STEP = 8;

	// Kephri's fireballs reuse Vorkath's fireball graphics.
	private static final Set<Integer> FIREBALLS = Set.of(
		SpotanimID.VORKATH_AREA_TRAVEL_SMALL,
		SpotanimID.VORKATH_AREA_TRAVEL
	);

	// Kephri's warning flies reuse Bloat's fly sounds from Theatre of Blood.
	private static final Set<Integer> FLY_SOUNDS = Set.of(
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_1,
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_2,
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_3,
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_4,
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_5,
		SoundEffectID.TOB_BLOAT_FLIES_ATTACK_6
	);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private KephriCutenessConfig config;

	@Inject
	private KephriAnimViewer animViewer;

	@Inject
	private LoveBugReplacer loveBugReplacer;

	private final List<Projectile> projectiles = new ArrayList<>();
	// Each fireball being shown as a heart, and the heart model following it.
	private final Map<Projectile, RuneLiteObject> fireballHearts = new IdentityHashMap<>();
	// Heart models, one per height above the ground (in steps of HEART_HEIGHT_STEP).
	private final Map<Integer, Model> heartModels = new HashMap<>();
	private ModelData heartBase;
	private final List<GraphicsObject> graphics = new ArrayList<>();
	private final List<Renderable> extraRenderables = new ArrayList<>();
	private final List<TileObject> splats = new ArrayList<>();
	// Eggs and scarab swarms, recolored every tick.
	private final List<NPC> eggs = new ArrayList<>();
	// GPU zones whose scenery we changed and that need re-uploading.
	private final Set<Long> dirtyZones = new HashSet<>();
	// Splats whose zone has been refreshed since their colors last changed.
	private final Set<TileObject> refreshedSplats = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

	// Each dung wall object and the wall model standing in for it.
	private final Map<GameObject, Wall> dungWalls = new IdentityHashMap<>();

	/** A wall model standing in for one dung wall object. */
	private static final class Wall
	{
		final RuneLiteObject object;
		final int spawnTick;
		boolean pink;

		Wall(RuneLiteObject object, int spawnTick)
		{
			this.object = object;
			this.spawnTick = spawnTick;
		}
	}

	// The wall model in its own colors and in the projectile color, loaded once per setting.
	private Model wallModel;
	private Model pinkWallModel;
	private int lastWallSpawnTick = -1;

	// Original colors of every array we changed, so they can be put back.
	private final Map<int[], int[]> originals = new IdentityHashMap<>();

	// Sounds from the last couple of game ticks, to report which ones came with the flies.
	private final Deque<int[]> recentSounds = new ArrayDeque<>();

	private final Set<String> loggedIds = new HashSet<>();
	private Set<Integer> extraSpotanims = Set.of();
	private Set<Integer> extraObjects = Set.of();
	private Set<Integer> flySoundIds = Set.of();
	private NPC kephri;
	private boolean fliesShowing;
	private boolean running;

	@Provides
	KephriCutenessConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(KephriCutenessConfig.class);
	}

	@Override
	protected void startUp()
	{
		running = true;
		parseIds();
		animViewer.start();
		loveBugReplacer.start();
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				for (NPC npc : client.getTopLevelWorldView().npcs())
				{
					if (KEPHRI_IDS.contains(npc.getId()))
					{
						kephri = npc;
					}
				}
			}
			refreshItems();
		});
	}

	@Override
	protected void shutDown()
	{
		running = false;
		animViewer.stop();
		loveBugReplacer.stop();
		clientThread.invokeLater(() ->
		{
			removeWallModels();
			removeHearts();
			restoreAll();
			markAllSplatZonesDirty();
			invalidateDirtyZones();
			clearTracking();
			kephri = null;
			refreshItems();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!KephriCutenessConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		parseIds();
		if ("flySound".equals(event.getKey()) || "testSoundId".equals(event.getKey()))
		{
			String key = event.getKey();
			clientThread.invokeLater(() -> previewSound(key));
		}
		clientThread.invokeLater(() ->
		{
			// Put everything back; the next client tick applies the new settings.
			removeWallModels();
			removeHearts();
			restoreAll();
			markAllSplatZonesDirty();
			refreshItems();
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOADING || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			removeWallModels();
			removeHearts();
			clearTracking();
		}
	}

	// ---- Fight tracking ----

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		NPC npc = event.getNpc();
		if (KEPHRI_IDS.contains(npc.getId()))
		{
			kephri = npc;
		}
		else if (npc.getId() == EGG_EXPLODE || npc.getId() == EGG_HATCH || npc.getId() == SWARM)
		{
			eggs.add(npc);
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (event.getNpc() == kephri)
		{
			kephri = null;
		}
		eggs.remove(event.getNpc());
	}

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		if (kephri == null)
		{
			return;
		}
		Projectile p = event.getProjectile();
		logId("projectile", p.getId());
		if (isDungSpotanim(p.getId()) && !projectiles.contains(p))
		{
			projectiles.add(p);
		}

		if (FIREBALLS.contains(p.getId()) && config.fireballStyle() == KephriCutenessConfig.FireballStyle.HEART
			&& !fireballHearts.containsKey(p))
		{
			fireballHearts.put(p, null);
		}
	}

	// ---- Heart fireballs ----

	/**
	 * Hides each fireball and moves a heart along with it every frame, so it follows
	 * exactly the same arc and lands at exactly the same moment.
	 */
	private void updateHearts()
	{
		if (fireballHearts.isEmpty())
		{
			return;
		}
		int cycle = client.getGameCycle();
		int plane = client.getTopLevelWorldView().getPlane();
		for (Iterator<Map.Entry<Projectile, RuneLiteObject>> it = fireballHearts.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<Projectile, RuneLiteObject> e = it.next();
			Projectile fireball = e.getKey();
			RuneLiteObject heart = e.getValue();
			if (cycle > fireball.getEndCycle())
			{
				if (heart != null)
				{
					heart.setActive(false);
				}
				it.remove();
				continue;
			}
			if (cycle < fireball.getStartCycle())
			{
				continue; // not thrown yet
			}

			hide(fireball);
			LocalPoint at = new LocalPoint((int) fireball.getX(), (int) fireball.getY(), client.getTopLevelWorldView());
			int above = (int) fireball.getZ() - Perspective.getTileHeight(client, at, plane);
			Model model = heartModel(Math.round(above / (float) HEART_HEIGHT_STEP) * HEART_HEIGHT_STEP);
			if (model == null)
			{
				continue;
			}
			if (heart == null)
			{
				heart = client.createRuneLiteObject();
				heart.setActive(true);
				e.setValue(heart);
			}
			heart.setModel(model);
			heart.setLocation(at, plane);
			heart.setOrientation((cycle * 32) & 2047); // a gentle spin
		}
	}

	/** The pink heart, raised to the given height above the ground. */
	private Model heartModel(int height)
	{
		Model cached = heartModels.get(height);
		if (cached != null)
		{
			return cached;
		}
		if (heartBase == null)
		{
			int modelId = client.getItemDefinition(ItemID.HEARTCRYSTAL).getInventoryModel();
			ModelData data = client.loadModelData(modelId);
			if (data == null)
			{
				return null; // not loaded yet
			}
			data = data.cloneVertices().cloneColors();
			short[] from = distinct(data.getFaceColors());
			short[] to = tintColors(from, themeColor());
			for (int i = 0; i < from.length; i++)
			{
				data.recolor(from[i], to[i]);
			}
			heartBase = data.scale(HEART_SCALE, HEART_SCALE, HEART_SCALE);
		}
		// The model stands on its base; lift it so its middle sits on the fireball's path.
		Model model = heartBase.shallowCopy().cloneVertices()
			.translate(0, height + HEART_HALF_HEIGHT, 0)
			.light();
		heartModels.put(height, model);
		return model;
	}

	private void removeHearts()
	{
		for (RuneLiteObject heart : fireballHearts.values())
		{
			if (heart != null)
			{
				heart.setActive(false);
			}
		}
		fireballHearts.clear();
		// Settings may have changed the color, so rebuild the models next time.
		heartModels.clear();
		heartBase = null;
	}

	@Subscribe
	public void onGraphicsObjectCreated(GraphicsObjectCreated event)
	{
		if (kephri == null)
		{
			return;
		}
		GraphicsObject g = event.getGraphicsObject();
		logId("graphic", g.getId());
		if (isDungSpotanim(g.getId()))
		{
			graphics.add(g);
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		GameObject o = event.getGameObject();
		if (o.getId() == ObjectID.KEPHRI_DUNG)
		{
			dungWalls.put(o, null);
			return;
		}
		if (SPLAT_IDS.contains(o.getId()))
		{
			splats.add(o);
			return;
		}
		if (kephri == null)
		{
			return;
		}
		logId("object", o.getId());
		if (extraObjects.contains(o.getId()))
		{
			extraRenderables.add(o.getRenderable());
		}
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		GameObject o = event.getGameObject();
		if (dungWalls.containsKey(o))
		{
			Wall wall = dungWalls.remove(o);
			if (wall != null)
			{
				wall.object.setActive(false);
			}
		}
		extraRenderables.remove(o.getRenderable());
		splats.remove(o);
		refreshedSplats.remove(o);
	}

	@Subscribe
	public void onGroundObjectSpawned(GroundObjectSpawned event)
	{
		GroundObject o = event.getGroundObject();
		if (SPLAT_IDS.contains(o.getId()))
		{
			splats.add(o);
			return;
		}
		if (kephri == null)
		{
			return;
		}
		logId("ground object", o.getId());
		if (extraObjects.contains(o.getId()))
		{
			extraRenderables.add(o.getRenderable());
		}
	}

	@Subscribe
	public void onGroundObjectDespawned(GroundObjectDespawned event)
	{
		extraRenderables.remove(event.getGroundObject().getRenderable());
		splats.remove(event.getGroundObject());
		refreshedSplats.remove(event.getGroundObject());
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		int cycle = client.getGameCycle();
		for (Iterator<Projectile> it = projectiles.iterator(); it.hasNext(); )
		{
			Projectile p = it.next();
			if (cycle > p.getEndCycle())
			{
				it.remove();
				continue;
			}
			recolor(p);
		}

		for (Iterator<GraphicsObject> it = graphics.iterator(); it.hasNext(); )
		{
			GraphicsObject g = it.next();
			if (g.finished())
			{
				it.remove();
				continue;
			}
			recolor(g);
		}

		for (Renderable r : extraRenderables)
		{
			recolor(r);
		}

		for (TileObject splat : splats)
		{
			// Splats share models, so styling one changes them all; every splat's zone
			// still needs refreshing at least once for the GPU to pick that up.
			if (styleSplat(splat) || refreshedSplats.add(splat))
			{
				markZoneDirty(splat);
			}
		}
		invalidateDirtyZones();

		for (NPC egg : eggs)
		{
			Color color = egg.getId() == SWARM ? config.swarmColor()
				: egg.getId() == EGG_HATCH ? config.hatchEggColor() : config.explodeEggColor();
			recolor(egg, color);
		}

		if (kephri != null)
		{
			updateFlies();
			restyleKephri();
		}
		updateHearts();

		boolean wallsLanding = wallsLanding();
		for (Map.Entry<GameObject, Wall> e : dungWalls.entrySet())
		{
			GameObject dung = e.getKey();
			KephriCutenessConfig.WallStyle style = config.wallStyle();
			if (style == KephriCutenessConfig.WallStyle.RECOLOR)
			{
				recolor(dung.getRenderable());
				continue;
			}

			hide(dung.getRenderable());
			Wall wall = e.getValue();
			if (wall == null)
			{
				wall = spawnWall(dung, style.modelId);
				e.setValue(wall);
				if (wall == null)
				{
					continue;
				}
			}

			// New walls stay pink until all the dung has finished dropping, then they all
			// turn to their own colors at the same moment. Walls that already turned stay that way.
			if (wall.pink && !wallsLanding)
			{
				wall.pink = false;
				wall.object.setModel(wallModel);
			}
		}
	}

	// ---- Floor splats ----

	/** Applies the splat setting; returns true if the model changed. */
	private boolean styleSplat(TileObject splat)
	{
		Renderable r = splat instanceof GameObject ? ((GameObject) splat).getRenderable()
			: splat instanceof GroundObject ? ((GroundObject) splat).getRenderable() : null;
		switch (config.splatStyle())
		{
			case HIDE:
				return hide(r);
			case RECOLOR:
				return recolor(r, themeColor());
			default:
				return false;
		}
	}

	/**
	 * Floor scenery is sent to the GPU once when the room loads, so after changing it
	 * the GPU plugin has to be told to rebuild that part of the room.
	 */
	private void markZoneDirty(TileObject splat)
	{
		LocalPoint lp = splat.getLocalLocation();
		if (lp == null)
		{
			return;
		}
		int offset = (Constants.EXTENDED_SCENE_SIZE - Constants.SCENE_SIZE) / 2 >> 3;
		int zx = (lp.getX() >> 10) + offset;
		int zz = (lp.getY() >> 10) + offset;
		dirtyZones.add(((long) zx << 32) | zz);
	}

	private void invalidateDirtyZones()
	{
		if (dirtyZones.isEmpty() || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		DrawCallbacks gpu = client.getDrawCallbacks();
		Scene scene = client.getTopLevelWorldView().getScene();
		if (gpu != null)
		{
			for (long zone : dirtyZones)
			{
				gpu.invalidateZone(scene, (int) (zone >> 32), (int) zone);
			}
		}
		dirtyZones.clear();
	}

	private void markAllSplatZonesDirty()
	{
		refreshedSplats.clear();
		for (TileObject splat : splats)
		{
			markZoneDirty(splat);
		}
	}

	// ---- Kephri herself ----

	/**
	 * Recolors only the dung ball (her exact dung color) and the black flies in Kephri's
	 * model, leaving the rest of her alone. Lighting changes brightness but not hue or
	 * saturation, so the faces can be picked out by those.
	 */
	private void restyleKephri()
	{
		if (!config.restyleKephri())
		{
			return;
		}

		// Her scarab shield (the dark swirl and black flecks) is a separate graphic on her.
		// It shows while the shield is up, so it is recolored, never hidden.
		for (ActorSpotAnim anim : kephri.getSpotAnims())
		{
			recolor(anim);
		}

		Model model = modelOf(kephri);
		if (model == null)
		{
			return;
		}
		int[] c1 = model.getFaceColors1();
		int[] c2 = model.getFaceColors2();
		int[] c3 = model.getFaceColors3();
		if (c1 == null || originals.containsKey(c1))
		{
			return;
		}
		save(c1);
		save(c2);
		save(c3);

		short ball = JagexColor.rgbToHSL(config.kephriBallColor().getRGB(), 1.0);
		short flies = JagexColor.rgbToHSL(themeColor().getRGB(), 1.0);
		for (int i = 0; i < c1.length; i++)
		{
			if (c3 != null && c3[i] == -2)
			{
				continue;
			}
			short c = (short) c1[i];
			int hue = JagexColor.unpackHue(c);
			int sat = JagexColor.unpackSaturation(c);
			int lum = JagexColor.unpackLuminance(c);
			short target;
			int lift;
			if (hue == 6 && sat == 4)
			{
				// Dung ball: keep its shading, brightened toward the target color.
				target = ball;
				lift = JagexColor.unpackLuminance(ball) - 20;
			}
			else if (config.blendBallBones() && ((hue == 0 && sat == 0) || (hue == 8 && sat == 1)))
			{
				// The pale bones stuck on the ball: same pink as the ball so they blend in.
				target = ball;
				lift = JagexColor.unpackLuminance(ball) - 2 - lum;
			}
			else if (hue == 63 && sat == 7 && lum <= 8)
			{
				// Black flies: flat target color.
				target = flies;
				lift = JagexColor.unpackLuminance(flies);
			}
			else
			{
				continue;
			}
			c1[i] = retint(c1[i], target, lift);
			if (c3 != null && c3[i] != -1)
			{
				if (c2 != null)
				{
					c2[i] = retint(c2[i], target, lift);
				}
				c3[i] = retint(c3[i], target, lift);
			}
		}
	}

	private static int retint(int color, short target, int lift)
	{
		int l = Math.max(0, Math.min(JagexColor.LUMINANCE_MAX, JagexColor.unpackLuminance((short) color) + lift));
		return JagexColor.packHSL(JagexColor.unpackHue(target), JagexColor.unpackSaturation(target), l) & 0xFFFF;
	}

	// ---- Sound preview ----

	private void previewSound(String key)
	{
		if ("testSoundId".equals(key))
		{
			try
			{
				client.playSoundEffect(Integer.parseInt(config.testSoundId().trim()));
			}
			catch (NumberFormatException ignored)
			{
			}
			return;
		}
		int id = config.flySound().soundId;
		if (id == -1)
		{
			// "Original": play one of the buzz sounds so it can be compared.
			client.playSoundEffect(SoundEffectID.TOB_BLOAT_FLIES_ATTACK_3);
		}
		else if (id > 0)
		{
			client.playSoundEffect(id);
		}
	}

	// ---- Warning flies ----

	private void updateFlies()
	{
		boolean showing = false;
		for (Player player : client.getTopLevelWorldView().players())
		{
			for (ActorSpotAnim anim : player.getSpotAnims())
			{
				if (anim.getId() == SpotanimID.KEPHRI_INDICATE_PLAYER_FOR_DUNG)
				{
					showing = true;
					if (config.fliesStyle() == KephriCutenessConfig.FliesStyle.RECOLOR)
					{
						recolor(anim);
					}
				}
			}
		}

		if (showing && !fliesShowing && config.logIds())
		{
			// Report the sounds that came just before or with the flies.
			int tick = client.getTickCount();
			Set<Integer> ids = new LinkedHashSet<>();
			for (int[] s : recentSounds)
			{
				if (tick - s[0] <= 1)
				{
					ids.add(s[1]);
				}
			}
			chat("flies appeared; sounds just before: " + ids);
		}
		fliesShowing = showing;
	}

	@Subscribe
	public void onSoundEffectPlayed(SoundEffectPlayed event)
	{
		int replacement = handleSound(event.getSoundId(), "regular");
		if (replacement != -1)
		{
			// Block the buzz and play ours in its place, at the same moment.
			event.consume();
			if (replacement > 0)
			{
				// Played just after the blocked sound has been dropped, so it isn't dropped with it.
				clientThread.invokeLater(() -> client.playSoundEffect(replacement));
			}
		}
	}

	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed event)
	{
		int replacement = handleSound(event.getSoundId(), "positional");
		if (replacement != -1)
		{
			// Block the buzz and play ours from the same spot, at the same moment.
			event.consume();
			if (replacement > 0)
			{
				int x = event.getSceneX();
				int y = event.getSceneY();
				int range = event.getRange();
				int delay = event.getDelay();
				clientThread.invokeLater(() -> client.playSoundEffect(replacement, x, y, range, delay));
			}
		}
	}

	/**
	 * Records the sound for logging and returns what to do with it: -1 leaves it alone,
	 * 0 blocks it, anything else blocks it and plays that sound instead.
	 */
	private int handleSound(int soundId, String kind)
	{
		if (kephri == null)
		{
			return -1;
		}

		if (config.logIds())
		{
			int tick = client.getTickCount();
			recentSounds.addLast(new int[]{tick, soundId});
			while (!recentSounds.isEmpty() && tick - recentSounds.peekFirst()[0] > 2)
			{
				recentSounds.removeFirst();
			}
			if (fliesShowing)
			{
				chat("sound while flies showing: " + soundId);
			}
		}

		KephriCutenessConfig.FlySound sound = config.flySound();
		if (sound != KephriCutenessConfig.FlySound.ORIGINAL && (FLY_SOUNDS.contains(soundId) || flySoundIds.contains(soundId)))
		{
			if (config.logIds())
			{
				chat("swapped " + kind + " fly sound " + soundId + " for " + (sound.soundId == 0 ? "silence" : sound.soundId));
			}
			return sound.soundId;
		}
		return -1;
	}

	// ---- Dung wall ----

	private Wall spawnWall(GameObject dung, int modelId)
	{
		if (wallModel == null || pinkWallModel == null)
		{
			ModelData data = client.loadModelData(modelId);
			if (data == null || data.getFaceColors() == null)
			{
				return null; // not loaded yet, try again next tick
			}
			short[] from = distinct(data.getFaceColors());
			wallModel = client.loadModel(modelId);
			// Half the rock's shading, so the dark parts are a softer pink.
			pinkWallModel = client.loadModel(modelId, from, tintColors(from, themeColor(), 0.5));
			if (wallModel == null || pinkWallModel == null)
			{
				return null;
			}
		}
		RuneLiteObject object = client.createRuneLiteObject();
		object.setModel(pinkWallModel);
		object.setLocation(dung.getLocalLocation(), dung.getPlane());
		object.setOrientation(dung.getOrientation());
		object.setActive(true);
		clearDropOn(dung);
		lastWallSpawnTick = client.getTickCount();
		Wall wall = new Wall(object, lastWallSpawnTick);
		wall.pink = true;
		return wall;
	}

	/** Ends the falling dung graphic on the wall's tile, now that the wall has appeared there. */
	private void clearDropOn(GameObject dung)
	{
		LocalPoint at = dung.getLocalLocation();
		for (GraphicsObject g : graphics)
		{
			LocalPoint lp = g.getLocation();
			if (g.getId() == SpotanimID.KEPHRI_DUNG_DROP && lp != null
				&& lp.getSceneX() == at.getSceneX() && lp.getSceneY() == at.getSceneY())
			{
				g.setFinished(true);
			}
		}
	}

	/** True while any dung is still dropping, or a wall appeared within the last two game ticks. */
	private boolean wallsLanding()
	{
		if (client.getTickCount() - lastWallSpawnTick < 2)
		{
			return true;
		}
		for (GraphicsObject g : graphics)
		{
			if (g.getId() == SpotanimID.KEPHRI_DUNG_DROP)
			{
				return true;
			}
		}
		return false;
	}

	private void removeWallModels()
	{
		for (Map.Entry<GameObject, Wall> e : dungWalls.entrySet())
		{
			if (e.getValue() != null)
			{
				e.getValue().object.setActive(false);
				e.setValue(null);
			}
		}
		// Settings may have changed, so load the wall models again.
		wallModel = null;
		pinkWallModel = null;
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		MenuEntry entry = event.getMenuEntry();

		NPC npc = entry.getNpc();
		if (npc != null)
		{
			String eggName = config.eggName().trim();
			if ((npc.getId() == EGG_EXPLODE || npc.getId() == EGG_HATCH) && !eggName.isEmpty())
			{
				entry.setTarget(entry.getTarget().replaceFirst(">Egg", ">" + eggName));
			}
			String swarmName = config.swarmName().trim();
			if (npc.getId() == SWARM && !swarmName.isEmpty())
			{
				entry.setTarget(entry.getTarget().replaceFirst(">Scarab Swarm", ">" + swarmName));
			}
			if (config.ladybugScarabs() && (npc.getId() == NpcID.TOA_KEPHRI_GUARDIAN_MELEE
				|| npc.getId() == NpcID.TOA_KEPHRI_GUARDIAN_RANGED || npc.getId() == NpcID.TOA_KEPHRI_GUARDIAN_MAGE
				|| npc.getId() == NpcID.TOA_KEPHRI_SCARAB_RANGEKITE))
			{
				entry.setTarget(entry.getTarget().replaceFirst(" Scarab", " Ladybug"));
			}
			if (KEPHRI_IDS.contains(npc.getId()) && config.loveBug())
			{
				entry.setTarget(entry.getTarget().replaceFirst(">Kephri", ">Love Bug"));
			}
			return;
		}

		if (entry.getIdentifier() == ObjectID.KEPHRI_DUNG
			&& config.wallStyle() != KephriCutenessConfig.WallStyle.RECOLOR
			&& entry.getTarget().endsWith(">Dung"))
		{
			String label = config.wallStyle().label;
			int paren = label.indexOf(" (");
			entry.setTarget(entry.getTarget().replace(">Dung", ">" + (paren > 0 ? label.substring(0, paren) : label)));
		}
	}

	// ---- Scarab dung item ----

	/** What Scarab dung is called (empty to keep the game's name). */
	private String lootName()
	{
		String name = config.itemName().trim();
		// With the Love Bug standing in for Kephri, a "Scarab" heart no longer makes sense.
		if (config.loveBug() && name.equalsIgnoreCase("Scarab heart"))
		{
			name = "Love Bug heart";
		}
		return name;
	}

	/** Renames Scarab dung in game messages too, such as "Untradeable drop: Scarab dung". */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (!running || event.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		String text = event.getMessage();
		String name = lootName();
		if (name.isEmpty() || text == null || !text.contains("Scarab dung"))
		{
			return;
		}
		event.getMessageNode().setValue(text.replace("Scarab dung", name));
		client.refreshChat();
	}

	@Subscribe
	public void onPostItemComposition(PostItemComposition event)
	{
		ItemComposition item = event.getItemComposition();
		if (!running || item.getId() != ItemID.TOA_KEPHRI_POO)
		{
			return;
		}

		String name = lootName();
		if (!name.isEmpty())
		{
			item.setName(name);
		}

		KephriCutenessConfig.Icon icon = config.icon();
		if (icon == KephriCutenessConfig.Icon.ORIGINAL)
		{
			return;
		}
		ItemComposition source = client.getItemDefinition(icon.sourceItemId);
		item.setInventoryModel(source.getInventoryModel());
		item.setXan2d(source.getXan2d());
		item.setYan2d(source.getYan2d());
		item.setZan2d(source.getZan2d());
		tintIcon(item, source.getInventoryModel());
	}

	/** Recolors every color in the icon model to the configured tint, keeping its shading. */
	private void tintIcon(ItemComposition item, int modelId)
	{
		ModelData data = client.loadModelData(modelId);
		if (data == null || data.getFaceColors() == null)
		{
			return;
		}
		short[] from = distinct(data.getFaceColors());
		if (from.length == 0)
		{
			return;
		}

		item.setColorToReplace(from);
		item.setColorToReplaceWith(tintColors(from, config.iconColor()));
	}

	/** Maps each color to the tint's hue and saturation, keeping the colors' relative shading. */
	private static short[] tintColors(short[] from, Color color)
	{
		return tintColors(from, color, 1.0);
	}

	/**
	 * Like {@link #tintColors(short[], Color)}, with the shading scaled by {@code contrast}:
	 * 1 keeps the original light/dark spread, smaller values pull the dark parts toward the tint.
	 */
	private static short[] tintColors(short[] from, Color color, double contrast)
	{
		short tint = JagexColor.rgbToHSL(color.getRGB(), 1.0);
		int hue = JagexColor.unpackHue(tint);
		int sat = JagexColor.unpackSaturation(tint);
		int lum = JagexColor.unpackLuminance(tint);

		int sum = 0;
		for (short c : from)
		{
			sum += JagexColor.unpackLuminance(c);
		}
		int average = from.length == 0 ? 0 : sum / from.length;

		short[] to = new short[from.length];
		for (int i = 0; i < from.length; i++)
		{
			int l = lum + (int) Math.round((JagexColor.unpackLuminance(from[i]) - average) * contrast);
			l = Math.max(0, Math.min(JagexColor.LUMINANCE_MAX, l));
			to[i] = JagexColor.packHSL(hue, sat, l);
		}
		return to;
	}

	private static short[] distinct(short[] colors)
	{
		Set<Short> seen = new LinkedHashSet<>();
		for (short c : colors)
		{
			seen.add(c);
		}
		short[] out = new short[seen.size()];
		int i = 0;
		for (short c : seen)
		{
			out[i++] = c;
		}
		return out;
	}

	private void refreshItems()
	{
		client.getItemCompositionCache().reset();
		client.getItemModelCache().reset();
		client.getItemSpriteCache().reset();
	}

	// ---- Model recoloring ----

	private boolean isDungSpotanim(int id)
	{
		return DUNG_SPOTANIMS.contains(id) || extraSpotanims.contains(id);
	}

	private static Model modelOf(Renderable renderable)
	{
		if (renderable == null)
		{
			return null;
		}
		return renderable instanceof Model ? (Model) renderable : renderable.getModel();
	}

	/** Makes every face of the model invisible. Returns true if it changed anything. */
	private boolean hide(Renderable renderable)
	{
		Model model = modelOf(renderable);
		if (model == null)
		{
			return false;
		}
		int[] c3 = model.getFaceColors3();
		if (c3 == null || originals.containsKey(c3))
		{
			return false;
		}
		save(c3);
		Arrays.fill(c3, -2);
		return true;
	}

	private Color themeColor()
	{
		return config.theme() == KephriCutenessConfig.Theme.CUSTOM ? config.customColor() : config.theme().color;
	}

	private boolean recolor(Renderable renderable)
	{
		return recolor(renderable, themeColor());
	}

	/** Recolors the model to the target color, keeping its shading. Returns true if it changed anything. */
	private boolean recolor(Renderable renderable, Color target)
	{
		Model model = modelOf(renderable);
		if (model == null)
		{
			return false;
		}

		int[] c1 = model.getFaceColors1();
		int[] c2 = model.getFaceColors2();
		int[] c3 = model.getFaceColors3();
		if (c1 == null || originals.containsKey(c1))
		{
			// Already done. Animated copies share their color arrays with the cached model.
			return false;
		}

		short hsl = JagexColor.rgbToHSL(target.getRGB(), 1.0);
		int hue = JagexColor.unpackHue(hsl);
		int sat = JagexColor.unpackSaturation(hsl);
		int lum = JagexColor.unpackLuminance(hsl);

		// Shift lightness so the model's average matches the target, keeping relative shading.
		int offset = 0;
		if (config.keepShading())
		{
			long sum = 0;
			int count = 0;
			for (int i = 0; i < c1.length; i++)
			{
				if (c3 != null && c3[i] == -2)
				{
					continue;
				}
				sum += JagexColor.unpackLuminance((short) c1[i]);
				count++;
			}
			if (count > 0)
			{
				offset = lum - (int) (sum / count);
			}
		}

		save(c1);
		save(c2);
		save(c3);

		for (int i = 0; i < c1.length; i++)
		{
			if (c3 != null && c3[i] == -2)
			{
				continue; // hidden face
			}
			c1[i] = shift(c1[i], hue, sat, lum, offset);
			if (c3 != null && c3[i] != -1)
			{
				if (c2 != null)
				{
					c2[i] = shift(c2[i], hue, sat, lum, offset);
				}
				c3[i] = shift(c3[i], hue, sat, lum, offset);
			}
		}
		return true;
	}

	private int shift(int color, int hue, int sat, int lum, int offset)
	{
		int l = config.keepShading() ? JagexColor.unpackLuminance((short) color) + offset : lum;
		l = Math.max(0, Math.min(JagexColor.LUMINANCE_MAX, l));
		return JagexColor.packHSL(hue, sat, l) & 0xFFFF;
	}

	private void save(int[] arr)
	{
		if (arr != null && !originals.containsKey(arr))
		{
			originals.put(arr, arr.clone());
		}
	}

	private void restoreAll()
	{
		for (Map.Entry<int[], int[]> e : originals.entrySet())
		{
			int[] live = e.getKey();
			int[] orig = e.getValue();
			System.arraycopy(orig, 0, live, 0, Math.min(live.length, orig.length));
		}
		originals.clear();
	}

	private void clearTracking()
	{
		projectiles.clear();
		graphics.clear();
		extraRenderables.clear();
		splats.clear();
		refreshedSplats.clear();
		eggs.clear();
		dirtyZones.clear();
		dungWalls.clear();
		recentSounds.clear();
		fliesShowing = false;
	}

	// ---- Helpers ----

	private void logId(String kind, int id)
	{
		if (config.logIds() && loggedIds.add(kind + id))
		{
			chat(kind + " id: " + id);
		}
	}

	private void chat(String message)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "[Kephri Cuteness] " + message, null);
	}

	private void parseIds()
	{
		extraObjects = parseIds(config.extraObjectIds());
		extraSpotanims = parseIds(config.extraSpotanimIds());
		flySoundIds = parseIds(config.flySoundIds());
	}

	private static Set<Integer> parseIds(String text)
	{
		Set<Integer> ids = new HashSet<>();
		for (String part : text.split(","))
		{
			try
			{
				if (!part.isBlank())
				{
					ids.add(Integer.parseInt(part.trim()));
				}
			}
			catch (NumberFormatException ignored)
			{
			}
		}
		return ids;
	}
}
