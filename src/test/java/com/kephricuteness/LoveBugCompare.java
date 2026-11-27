package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugMesh;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Draws the Love Bug next to Kephri's real model at the same scale, with a height ruler.
 * Usage: LoveBugCompare <kephri-triangles.txt> <output.png>
 * The triangle file is "x1 up1 z1 x2 up2 z2 x3 up3 z3 hsl" per line (from the cache, NPC scale applied).
 */
public class LoveBugCompare
{
	private static final int CELL_W = 520;
	private static final int H = 760;
	private static final int BASE = H - 70;
	private static final double SCALE = 0.62;

	private static final class Tri
	{
		final double[][] v;
		final int rgb;

		Tri(double[][] v, int rgb)
		{
			this.v = v;
			this.rgb = rgb;
		}
	}

	public static void main(String[] args) throws Exception
	{
		List<Tri> kephri = new ArrayList<>();
		for (String line : Files.readAllLines(new File(args[0]).toPath()))
		{
			String[] p = line.trim().split(" ");
			double[][] v = new double[3][3];
			for (int i = 0; i < 9; i++)
			{
				v[i / 3][i % 3] = Double.parseDouble(p[i]);
			}
			kephri.add(new Tri(v, hslToRgb(Integer.parseInt(p[9]))));
		}
		List<Tri> bug = new ArrayList<>();
		for (LoveBugMesh.Triangle t : LoveBugMesh.build(new LoveBugMesh.Pose()))
		{
			bug.add(new Tri(new double[][]{
				{t.a.x, t.a.up, t.a.z}, {t.b.x, t.b.up, t.b.z}, {t.c.x, t.c.up, t.c.z}}, t.rgb));
		}

		double kh = top(kephri);
		double bh = top(bug);

		Object[][] panels = {
			{"Kephri (real, front)", kephri, 0.0},
			{"Love Bug (front)", bug, 0.0},
			{"Kephri (real, side)", kephri, 90.0},
			{"Love Bug (side)", bug, 90.0},
		};

		BufferedImage img = new BufferedImage(CELL_W * panels.length + 90, H, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0x3B2F2A));
		g.fillRect(0, 0, img.getWidth(), img.getHeight());

		// Ruler: one line per half tile (64 units).
		int left = 90;
		g.setFont(new Font("SansSerif", Font.PLAIN, 12));
		for (int u = 0; u <= 1100; u += 64)
		{
			int y = (int) (BASE - u * SCALE);
			if (y < 30)
			{
				break;
			}
			boolean tile = u % 128 == 0;
			g.setColor(new Color(255, 255, 255, tile ? 45 : 18));
			g.drawLine(left, y, img.getWidth(), y);
			if (tile)
			{
				g.setColor(new Color(220, 220, 220));
				g.drawString((u / 128) + " tile" + (u == 128 ? "" : "s"), 10, y + 4);
			}
		}

		for (int i = 0; i < panels.length; i++)
		{
			@SuppressWarnings("unchecked")
			List<Tri> mesh = (List<Tri>) panels[i][1];
			int cx = left + i * CELL_W + CELL_W / 2;
			draw(g, mesh, cx, (double) panels[i][2]);
			double h = mesh == kephri ? kh : bh;
			int ty = (int) (BASE - h * SCALE);
			g.setColor(new Color(255, 215, 90));
			g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{8, 6}, 0));
			g.drawLine(left + i * CELL_W + 20, ty, left + (i + 1) * CELL_W - 20, ty);
			g.setFont(new Font("SansSerif", Font.BOLD, 14));
			g.drawString(String.format("%d units (%.1f tiles)", Math.round(h), h / 128), left + i * CELL_W + 24, ty - 8);
			g.setColor(Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 16));
			g.drawString((String) panels[i][0], left + i * CELL_W + 24, H - 30);
		}
		g.setColor(new Color(150, 120, 100));
		g.setStroke(new BasicStroke(2f));
		g.drawLine(left, BASE, img.getWidth(), BASE);
		g.setColor(Color.WHITE);
		g.setFont(new Font("SansSerif", Font.PLAIN, 13));
		g.drawString(String.format("Love Bug is %.0f%% of Kephri's height", 100 * bh / kh), 10, 20);
		g.dispose();
		ImageIO.write(img, "png", new File(args[1]));
		System.out.printf("kephri %.0f, love bug %.0f%n", kh, bh);
	}

	private static double top(List<Tri> mesh)
	{
		double max = 0;
		for (Tri t : mesh)
		{
			for (double[] p : t.v)
			{
				max = Math.max(max, p[1]);
			}
		}
		return max;
	}

	private static void draw(Graphics2D g, List<Tri> mesh, int cx, double yawDeg)
	{
		double yaw = Math.toRadians(yawDeg);
		double cy = Math.cos(yaw);
		double sy = Math.sin(yaw);
		double[] light = norm(new double[]{-0.45, 0.75, 0.5});
		List<double[]> polys = new ArrayList<>();
		for (Tri t : mesh)
		{
			double[] xs = new double[3];
			double[] ys = new double[3];
			double depth = 0;
			for (int k = 0; k < 3; k++)
			{
				double[] p = t.v[k];
				xs[k] = p[0] * cy + p[2] * sy;
				ys[k] = p[1];
				depth += -p[0] * sy + p[2] * cy;
			}
			double[] n = norm(cross(sub(t.v[1], t.v[0]), sub(t.v[2], t.v[0])));
			double shade = 0.5 + 0.5 * Math.abs(dot(n, light));
			polys.add(new double[]{xs[0], ys[0], xs[1], ys[1], xs[2], ys[2], depth / 3, t.rgb, shade});
		}
		// Larger z is nearer the viewer (front of the model faces +z), so draw far ones first.
		polys.sort((p, q) -> Double.compare(p[6], q[6]));
		g.setStroke(new BasicStroke(0.6f));
		for (double[] p : polys)
		{
			Polygon poly = new Polygon(
				new int[]{(int) (cx + p[0] * SCALE), (int) (cx + p[2] * SCALE), (int) (cx + p[4] * SCALE)},
				new int[]{(int) (BASE - p[1] * SCALE), (int) (BASE - p[3] * SCALE), (int) (BASE - p[5] * SCALE)}, 3);
			int rgb = (int) p[7];
			double s = p[8];
			g.setColor(new Color(clamp(((rgb >> 16) & 255) * s), clamp(((rgb >> 8) & 255) * s), clamp((rgb & 255) * s)));
			g.fillPolygon(poly);
			g.drawPolygon(poly);
		}
	}

	/** Jagex 16-bit HSL (6 bits hue, 3 bits saturation, 7 bits lightness) to RGB. */
	private static int hslToRgb(int hsl)
	{
		double h = ((hsl >> 10) & 63) / 64.0 + 0.0078125;
		double s = ((hsl >> 7) & 7) / 8.0 + 0.0625;
		double l = (hsl & 127) / 128.0;
		double q = l < 0.5 ? l * (1 + s) : l + s - l * s;
		double p = 2 * l - q;
		int r = (int) (hue(p, q, h + 1 / 3.0) * 255);
		int gr = (int) (hue(p, q, h) * 255);
		int b = (int) (hue(p, q, h - 1 / 3.0) * 255);
		return (r << 16) | (gr << 8) | b;
	}

	private static double hue(double p, double q, double t)
	{
		if (t < 0)
		{
			t += 1;
		}
		if (t > 1)
		{
			t -= 1;
		}
		if (t < 1 / 6.0)
		{
			return p + (q - p) * 6 * t;
		}
		if (t < 0.5)
		{
			return q;
		}
		if (t < 2 / 3.0)
		{
			return p + (q - p) * (2 / 3.0 - t) * 6;
		}
		return p;
	}

	private static double[] sub(double[] a, double[] b)
	{
		return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	private static double[] cross(double[] a, double[] b)
	{
		return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	private static double dot(double[] a, double[] b)
	{
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}

	private static double[] norm(double[] a)
	{
		double l = Math.sqrt(dot(a, a));
		return l == 0 ? a : new double[]{a[0] / l, a[1] / l, a[2] / l};
	}

	private static int clamp(double v)
	{
		return (int) Math.max(0, Math.min(255, v));
	}
}
