package com.kephricuteness.lovebug;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.function.DoubleFunction;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/**
 * Turns Love Bug poses into game models.
 *
 * Plugins can't make brand-new models, so (like the EV Bloat plugin) this joins many copies of a
 * one-triangle model from the game, then moves each triangle's corners to where the Love Bug needs them.
 * Each animation is turned into a fixed set of frames the first time it's needed.
 */
public final class LoveBugModel
{
	/** A model in the game cache that is a single triangle. */
	private static final int TRIANGLE_MODEL = 823;
	/** Most triangles one model can safely have (the client's per-model limit is 6,500 corners). */
	public static final int MAX_TRIANGLES = 2133;
	/** Frames made for each animation. */
	public static final int FRAMES = 30;

	private final Client client;
	private ModelData template;
	private final Map<LoveBugAnimation, Model[]> frames = new EnumMap<>(LoveBugAnimation.class);
	private final Map<String, Model[]> otherFrames = new HashMap<>();

	public LoveBugModel(Client client)
	{
		this.client = client;
	}

	/** The model for an animation at a time from 0 to 1, or null if the game hasn't loaded the triangle yet. */
	public Model frame(LoveBugAnimation anim, double t)
	{
		Model[] set = frames.get(anim);
		if (set == null)
		{
			set = new Model[FRAMES];
			frames.put(anim, set);
		}
		int i = (int) Math.round(Math.max(0, Math.min(1, t)) * (FRAMES - 1));
		if (set[i] == null)
		{
			set[i] = build(LoveBugMesh.build(anim.at((double) i / (FRAMES - 1))));
		}
		return set[i];
	}

	/**
	 * A frame of any move (for example a scarab ladybug's), made the first time it's needed and kept.
	 * key names the look and move; meshAt gives the mesh at a time from 0 to 1; scale resizes it;
	 * lift raises it off the ground (in game units, after scaling).
	 */
	public Model frame(String key, int frameCount, double t, DoubleFunction<List<LoveBugMesh.Triangle>> meshAt, double scale, double lift)
	{
		Model[] set = otherFrames.computeIfAbsent(key, k -> new Model[frameCount]);
		int i = (int) Math.round(Math.max(0, Math.min(1, t)) * (set.length - 1));
		if (set[i] == null)
		{
			set[i] = build(meshAt.apply((double) i / Math.max(1, set.length - 1)), scale, lift);
		}
		return set[i];
	}

	/** Builds one pose into a game model, or returns null if the triangle model isn't loaded yet. */
	public Model build(List<LoveBugMesh.Triangle> mesh)
	{
		return build(mesh, 1, 0);
	}

	/** Builds one pose, resized by scale and raised by lift game units. */
	public Model build(List<LoveBugMesh.Triangle> mesh, double scale, double lift)
	{
		if (template == null && !makeTemplate())
		{
			return null;
		}
		ModelData data = template.shallowCopy().cloneVertices().cloneColors();
		float[] xs = data.getVerticesX();
		float[] ys = data.getVerticesY();
		float[] zs = data.getVerticesZ();
		short[] colors = data.getFaceColors();
		int count = Math.min(mesh.size(), MAX_TRIANGLES);
		for (int f = 0; f < MAX_TRIANGLES; f++)
		{
			int v = f * 3;
			if (f >= count)
			{
				// Unused triangle: squash it to a point so it draws nothing.
				for (int k = 0; k < 3; k++)
				{
					xs[v + k] = 0;
					ys[v + k] = 0;
					zs[v + k] = 0;
				}
				continue;
			}
			LoveBugMesh.Triangle t = mesh.get(f);
			// The game's front faces are wound the other way round from the mesh, so swap b and c.
			put(xs, ys, zs, v, t.a, scale, lift);
			put(xs, ys, zs, v + 1, t.c, scale, lift);
			put(xs, ys, zs, v + 2, t.b, scale, lift);
			colors[f] = JagexColor.rgbToHSL(t.rgb, 1.0);
		}
		return data.light();
	}

	/**
	 * Mesh space is "up is positive", facing +z. Game models have up as negative y and face -z,
	 * so turn the bug around (negate x and z) and flip y.
	 */
	private static void put(float[] xs, float[] ys, float[] zs, int v, LoveBugMesh.Vec p, double scale, double lift)
	{
		xs[v] = (float) (-p.x * scale);
		ys[v] = (float) (-p.up * scale - lift);
		zs[v] = (float) (-p.z * scale);
	}

	private boolean makeTemplate()
	{
		ModelData triangle = client.loadModelData(TRIANGLE_MODEL);
		if (triangle == null)
		{
			return false;
		}
		ModelData[] copies = new ModelData[MAX_TRIANGLES];
		for (int i = 0; i < copies.length; i++)
		{
			// Merging joins corners that sit at the same spot, so give every copy its own position
			// to keep 3 separate corners per triangle. They're all moved into place later anyway.
			copies[i] = triangle.shallowCopy().cloneVertices().translate(i * 1024, 0, 0);
		}
		// The merge makes fresh arrays, so they're ours to change. (Cloning textures or transparencies
		// crashes when the triangle has none.)
		ModelData merged = client.mergeModels(copies);
		if (merged.getVerticesCount() < MAX_TRIANGLES * 3 || merged.getFaceCount() < MAX_TRIANGLES)
		{
			throw new IllegalStateException("Triangle merge came out wrong: " + merged.getVerticesCount() + " corners, " + merged.getFaceCount() + " faces (model " + TRIANGLE_MODEL + " has "
				+ triangle.getVerticesCount() + " corners, " + triangle.getFaceCount() + " faces)");
		}
		// Plain colors only: no textures, fully solid.
		short[] textures = merged.getFaceTextures();
		if (textures != null)
		{
			java.util.Arrays.fill(textures, (short) -1);
		}
		byte[] alpha = merged.getFaceTransparencies();
		if (alpha != null)
		{
			java.util.Arrays.fill(alpha, (byte) 0);
		}
		// Make sure triangle f uses corners 3f, 3f+1 and 3f+2, whatever order the merge left them in.
		int[] i1 = merged.getFaceIndices1();
		int[] i2 = merged.getFaceIndices2();
		int[] i3 = merged.getFaceIndices3();
		for (int f = 0; f < MAX_TRIANGLES; f++)
		{
			i1[f] = f * 3;
			i2[f] = f * 3 + 1;
			i3[f] = f * 3 + 2;
		}
		template = merged;
		return true;
	}

	/** Forget built frames, e.g. after the mesh design changes. */
	public void clear()
	{
		frames.clear();
		otherFrames.clear();
	}
}
