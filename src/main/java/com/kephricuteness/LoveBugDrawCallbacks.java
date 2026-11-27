package com.kephricuteness;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.Projection;
import net.runelite.api.Renderable;
import net.runelite.api.Scene;
import net.runelite.api.SceneTileModel;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Texture;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.hooks.DrawCallbacks;

/**
 * Sits in front of the GPU renderer and skips drawing the real Kephri, while leaving her in the game's
 * scene exactly as she is, so clicking, right-click menus and hover all keep using her real model.
 * Everything else is passed straight through. This is the same approach the EV Bloat plugin uses.
 */
@Slf4j
final class LoveBugDrawCallbacks implements DrawCallbacks
{
	private final Client client;
	private final DrawCallbacks delegate;
	// Hidden but still clickable (Kephri and her scarabs).
	private final Predicate<Renderable> conceal;
	// Hidden completely (projectiles, which can't be clicked anyway).
	private final Predicate<Renderable> skip;
	// Told every time the game tries to draw something hidden, so its stand-in only shows while it would.
	private final Consumer<Renderable> drawn;

	LoveBugDrawCallbacks(Client client, DrawCallbacks delegate, Predicate<Renderable> conceal,
		Predicate<Renderable> skip, Consumer<Renderable> drawn)
	{
		this.client = client;
		this.delegate = delegate;
		this.conceal = (Renderable r) -> conceal.test(r) || skip.test(r);
		this.skip = skip;
		this.drawn = drawn;
	}

	DrawCallbacks delegate()
	{
		return delegate;
	}

	@Override
	public void draw(Projection p, Scene s, Renderable r, int orientation, int x, int y, int z, long hash)
	{
		// The older GPU renderer works out what's under the mouse inside this call. Keep doing that
		// with Kephri's real model and position, but don't draw her.
		if (skip.test(r))
		{
			return;
		}
		if (conceal.test(r))
		{
			try
			{
				Model original = r.getModel();
				if (original != null)
				{
					drawn.accept(r);
					r.setModelHeight(original.getModelHeight());
					client.checkClickbox(p, original, orientation, x, y, z, hash);
					return;
				}
			}
			catch (RuntimeException ex)
			{
				log.debug("Kephri click check unavailable; drawing her normally", ex);
			}
		}
		delegate.draw(p, s, r, orientation, x, y, z, hash);
	}

	@Override
	public void drawTemp(Projection p, Scene s, GameObject object, Model model, int orientation, int x, int y, int z)
	{
		// The newer renderer checks clicks itself right after this call, using the untouched model.
		if (object != null && conceal.test(object.getRenderable()))
		{
			if (model != null)
			{
				drawn.accept(object.getRenderable());
			}
			return;
		}
		delegate.drawTemp(p, s, object, model, orientation, x, y, z);
	}

	@Override
	public void drawDynamic(Projection p, Scene s, TileObject object, Renderable r, Model m, int o, int x, int y, int z)
	{
		if (!conceal.test(r))
		{
			delegate.drawDynamic(p, s, object, r, m, o, x, y, z);
		}
	}

	@Override
	public void drawDynamic(int thread, Projection p, Scene s, TileObject object, Renderable r, Model m, int o, int x, int y, int z)
	{
		if (!conceal.test(r))
		{
			delegate.drawDynamic(thread, p, s, object, r, m, o, x, y, z);
		}
	}

	// Everything else goes straight to the real renderer.

	@Override
	public void draw(int overlayColor)
	{
		delegate.draw(overlayColor);
	}

	@Override
	public void drawScenePaint(Scene s, SceneTilePaint paint, int plane, int x, int z)
	{
		delegate.drawScenePaint(s, paint, plane, x, z);
	}

	@Override
	public void drawSceneTileModel(Scene s, SceneTileModel model, int x, int z)
	{
		delegate.drawSceneTileModel(s, model, x, z);
	}

	@Override
	public void drawScene(double x, double y, double z, double pitch, double yaw, int plane)
	{
		delegate.drawScene(x, y, z, pitch, yaw, plane);
	}

	@Override
	public void postDrawScene()
	{
		delegate.postDrawScene();
	}

	@Override
	public void animate(Texture texture, int diff)
	{
		delegate.animate(texture, diff);
	}

	@Override
	public void loadScene(Scene s)
	{
		delegate.loadScene(s);
	}

	@Override
	public void swapScene(Scene s)
	{
		delegate.swapScene(s);
	}

	@Override
	public boolean tileInFrustum(Scene s, float pitchSin, float pitchCos, float yawSin, float yawCos, int cameraX, int cameraY, int cameraZ, int plane, int msx, int msy)
	{
		return delegate.tileInFrustum(s, pitchSin, pitchCos, yawSin, yawCos, cameraX, cameraY, cameraZ, plane, msx, msy);
	}

	@Override
	public boolean zoneInFrustum(int zoneX, int zoneZ, int maxY, int minY)
	{
		return delegate.zoneInFrustum(zoneX, zoneZ, maxY, minY);
	}

	@Override
	public void loadScene(WorldView worldView, Scene s)
	{
		delegate.loadScene(worldView, s);
	}

	@Override
	public void despawnWorldView(WorldView worldView)
	{
		delegate.despawnWorldView(worldView);
	}

	@Override
	public void preSceneDraw(Scene s, Projection p, float cameraX, float cameraY, float cameraZ, float pitch, float yaw, int minLevel, int level, int maxLevel, Set<Integer> hideRoofIds)
	{
		delegate.preSceneDraw(s, p, cameraX, cameraY, cameraZ, pitch, yaw, minLevel, level, maxLevel, hideRoofIds);
	}

	@Override
	public void preSceneDraw(Scene s, float cameraX, float cameraY, float cameraZ, float pitch, float yaw, int minLevel, int level, int maxLevel, Set<Integer> hideRoofIds)
	{
		delegate.preSceneDraw(s, cameraX, cameraY, cameraZ, pitch, yaw, minLevel, level, maxLevel, hideRoofIds);
	}

	@Override
	public void postSceneDraw(Scene s)
	{
		delegate.postSceneDraw(s);
	}

	@Override
	public void drawPass(Projection p, Scene s, int pass)
	{
		delegate.drawPass(p, s, pass);
	}

	@Override
	public void drawZoneOpaque(Projection p, Scene s, int zx, int zz)
	{
		delegate.drawZoneOpaque(p, s, zx, zz);
	}

	@Override
	public void drawZoneAlpha(Projection p, Scene s, int level, int zx, int zz)
	{
		delegate.drawZoneAlpha(p, s, level, zx, zz);
	}

	@Override
	public void invalidateZone(Scene s, int zx, int zz)
	{
		delegate.invalidateZone(s, zx, zz);
	}
}
