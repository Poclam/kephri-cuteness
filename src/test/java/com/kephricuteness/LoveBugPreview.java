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
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Renders the Love Bug offline to a PNG, so the design can be reviewed without the game.
 * Usage: LoveBugPreview <output.png>
 */
public class LoveBugPreview
{
	private static final int CELL = 420;

	public static void main(String[] args) throws Exception
	{
		File out = new File(args.length > 0 ? args[0] : "lovebug-preview.png");

		LoveBugMesh.Pose idle = new LoveBugMesh.Pose();
		LoveBugMesh.Pose open = new LoveBugMesh.Pose();
		open.wingsOpen = 1;
		open.rise = 60;
		open.antennaWiggle = 1;

		Object[][] views = {
			{"Front", idle, 0.0, 12.0},
			{"Game camera", idle, 35.0, 38.0},
			{"Side", idle, 90.0, 8.0},
			{"Egg special pose", open, 35.0, 38.0},
		};

		BufferedImage img = new BufferedImage(CELL * views.length, CELL + 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0x3B2F2A));
		g.fillRect(0, 0, img.getWidth(), img.getHeight());

		int faces = 0;
		for (int i = 0; i < views.length; i++)
		{
			List<LoveBugMesh.Triangle> mesh = LoveBugMesh.build((LoveBugMesh.Pose) views[i][1]);
			faces = Math.max(faces, mesh.size());
			draw(g, mesh, i * CELL, (double) views[i][2], (double) views[i][3]);
			g.setColor(Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 16));
			g.drawString((String) views[i][0], i * CELL + 12, CELL + 26);
		}
		g.setFont(new Font("SansSerif", Font.PLAIN, 13));
		g.drawString("triangles: " + faces + " / 2133", 12, 20);
		g.dispose();
		ImageIO.write(img, "png", out);
		System.out.println("wrote " + out.getAbsolutePath() + " (" + faces + " triangles)");
	}

	private static void draw(Graphics2D g, List<LoveBugMesh.Triangle> mesh, int ox, double yawDeg, double pitchDeg)
	{
		double yaw = Math.toRadians(yawDeg);
		double pitch = Math.toRadians(pitchDeg);
		double cy = Math.cos(yaw);
		double sy = Math.sin(yaw);
		double cp = Math.cos(pitch);
		double sp = Math.sin(pitch);
		double[] light = norm(new double[]{-0.45, 0.75, 0.5});

		List<double[]> polys = new ArrayList<>();
		for (LoveBugMesh.Triangle t : mesh)
		{
			double[][] v = {view(t.a, cy, sy, cp, sp), view(t.b, cy, sy, cp, sp), view(t.c, cy, sy, cp, sp)};
			double[] n = norm(cross(sub(world(t.b), world(t.a)), sub(world(t.c), world(t.a))));
			double shade = 0.5 + 0.5 * Math.max(0, Math.abs(dot(n, light)));
			double depth = (v[0][2] + v[1][2] + v[2][2]) / 3;
			polys.add(new double[]{v[0][0], v[0][1], v[1][0], v[1][1], v[2][0], v[2][1], depth, t.rgb, shade});
		}
		polys.sort((p, q) -> Double.compare(q[6], p[6]));

		double scale = 0.48;
		int cx = ox + CELL / 2;
		int base = CELL - 40;
		g.setStroke(new BasicStroke(0.6f));
		for (double[] p : polys)
		{
			Polygon poly = new Polygon(
				new int[]{(int) (cx + p[0] * scale), (int) (cx + p[2] * scale), (int) (cx + p[4] * scale)},
				new int[]{(int) (base - p[1] * scale), (int) (base - p[3] * scale), (int) (base - p[5] * scale)}, 3);
			int rgb = (int) p[7];
			double s = p[8];
			Color c = new Color(clamp(((rgb >> 16) & 255) * s), clamp(((rgb >> 8) & 255) * s), clamp((rgb & 255) * s));
			g.setColor(c);
			g.fillPolygon(poly);
			g.drawPolygon(poly);
		}
	}

	/** Rotate by yaw around the up axis, then tilt the camera down by pitch. Returns screen x, screen up, depth. */
	private static double[] view(LoveBugMesh.Vec p, double cy, double sy, double cp, double sp)
	{
		double x = p.x * cy + p.z * sy;
		double z = -p.x * sy + p.z * cy;
		double up = p.up * cp - z * sp;
		double depth = p.up * sp + z * cp;
		return new double[]{x, up, -depth};
	}

	private static double[] world(LoveBugMesh.Vec v)
	{
		return new double[]{v.x, v.up, v.z};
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
