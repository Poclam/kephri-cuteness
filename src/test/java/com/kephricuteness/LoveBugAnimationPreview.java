package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugAnimation;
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
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/**
 * Renders every Love Bug animation into one looping animated GIF, a panel each, from the game camera angle.
 * Usage: LoveBugAnimationPreview <output.gif>
 */
public class LoveBugAnimationPreview
{
	private static final int PANEL_W = 330;
	private static final int PANEL_H = 360;
	private static final int COLS = 4;
	private static final int FRAMES = 36;
	private static final int DELAY_CS = 6; // hundredths of a second per frame
	private static final double SCALE = 0.40;
	private static final double YAW = 35;
	private static final double PITCH = 30;

	public static void main(String[] args) throws Exception
	{
		File out = new File(args.length > 0 ? args[0] : "lovebug-animations.gif");
		LoveBugAnimation[] anims = LoveBugAnimation.values();
		int rows = (anims.length + COLS - 1) / COLS;

		ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
		try (ImageOutputStream stream = ImageIO.createImageOutputStream(out))
		{
			writer.setOutput(stream);
			writer.prepareWriteSequence(null);
			for (int f = 0; f < FRAMES; f++)
			{
				BufferedImage img = new BufferedImage(PANEL_W * COLS, PANEL_H * rows, BufferedImage.TYPE_INT_RGB);
				Graphics2D g = img.createGraphics();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(new Color(0x3B2F2A));
				g.fillRect(0, 0, img.getWidth(), img.getHeight());
				for (int a = 0; a < anims.length; a++)
				{
					LoveBugAnimation anim = anims[a];
					// One-shot animations play through, then hold their last pose briefly before looping the GIF.
					double t = anim.loops ? (double) f / FRAMES : Math.min(1, f / (FRAMES * 0.8));
					int ox = (a % COLS) * PANEL_W;
					int oy = (a / COLS) * PANEL_H;
					draw(g, LoveBugMesh.build(anim.at(t)), ox + PANEL_W / 2, oy + PANEL_H - 50, SCALE);
					g.setColor(Color.WHITE);
					g.setFont(new Font("SansSerif", Font.BOLD, 15));
					g.drawString(anim.label, ox + 12, oy + PANEL_H - 18);
				}
				g.dispose();
				writer.writeToSequence(new IIOImage(img, null, frameMetadata(writer, img, f == 0)), null);
			}
			writer.endWriteSequence();
		}
		System.out.println("wrote " + out.getAbsolutePath());

		// Optional still contact sheet: one row per animation, six moments across.
		if (args.length > 1)
		{
			int steps = 6;
			int w = 240;
			int h = 300;
			BufferedImage sheet = new BufferedImage(w * steps + 130, h * anims.length, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = sheet.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(new Color(0x3B2F2A));
			g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
			for (int a = 0; a < anims.length; a++)
			{
				g.setColor(Color.WHITE);
				g.setFont(new Font("SansSerif", Font.BOLD, 14));
				g.drawString(anims[a].label, 8, a * h + h / 2);
				for (int k = 0; k < steps; k++)
				{
					double t = (double) k / (steps - (anims[a].loops ? 0 : 1));
					draw(g, LoveBugMesh.build(anims[a].at(t)), 130 + k * w + w / 2, a * h + h - 25, 0.32);
				}
			}
			g.dispose();
			ImageIO.write(sheet, "png", new File(args[1]));
		}
	}

	private static IIOMetadata frameMetadata(ImageWriter writer, BufferedImage img, boolean first) throws Exception
	{
		ImageWriteParam param = writer.getDefaultWriteParam();
		IIOMetadata md = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(img), param);
		String format = md.getNativeMetadataFormatName();
		IIOMetadataNode root = (IIOMetadataNode) md.getAsTree(format);
		IIOMetadataNode gce = node(root, "GraphicControlExtension");
		gce.setAttribute("disposalMethod", "none");
		gce.setAttribute("userInputFlag", "FALSE");
		gce.setAttribute("transparentColorFlag", "FALSE");
		gce.setAttribute("delayTime", Integer.toString(DELAY_CS));
		gce.setAttribute("transparentColorIndex", "0");
		if (first)
		{
			IIOMetadataNode apps = node(root, "ApplicationExtensions");
			IIOMetadataNode app = new IIOMetadataNode("ApplicationExtension");
			app.setAttribute("applicationID", "NETSCAPE");
			app.setAttribute("authenticationCode", "2.0");
			app.setUserObject(new byte[]{1, 0, 0}); // loop forever
			apps.appendChild(app);
		}
		md.setFromTree(format, root);
		return md;
	}

	private static IIOMetadataNode node(IIOMetadataNode root, String name)
	{
		for (int i = 0; i < root.getLength(); i++)
		{
			if (root.item(i).getNodeName().equalsIgnoreCase(name))
			{
				return (IIOMetadataNode) root.item(i);
			}
		}
		IIOMetadataNode n = new IIOMetadataNode(name);
		root.appendChild(n);
		return n;
	}

	static void draw(Graphics2D g, List<LoveBugMesh.Triangle> mesh, int cx, int base, double scale)
	{
		double yaw = Math.toRadians(YAW);
		double pitch = Math.toRadians(PITCH);
		double cy = Math.cos(yaw);
		double sy = Math.sin(yaw);
		double cp = Math.cos(pitch);
		double sp = Math.sin(pitch);
		double[] light = norm(new double[]{-0.45, 0.75, 0.5});

		// Ground shadow ellipse under the heart.
		g.setColor(new Color(0x2E2420));
		int sw = (int) (175 * scale);
		g.fillOval(cx - sw, base - sw / 3, sw * 2, sw * 2 / 3);

		List<double[]> polys = new ArrayList<>();
		for (LoveBugMesh.Triangle t : mesh)
		{
			LoveBugMesh.Vec[] vs = {t.a, t.b, t.c};
			double[] p = new double[9];
			double depth = 0;
			for (int k = 0; k < 3; k++)
			{
				LoveBugMesh.Vec v = vs[k];
				double x = v.x * cy + v.z * sy;
				double z = -v.x * sy + v.z * cy;
				p[k * 2] = x;
				p[k * 2 + 1] = v.up * cp - z * sp;
				depth += v.up * sp + z * cp;
			}
			double[] n = norm(cross(sub(vs[1], vs[0]), sub(vs[2], vs[0])));
			p[6] = depth / 3;
			p[7] = t.rgb;
			p[8] = 0.5 + 0.5 * Math.abs(dot(n, light));
			polys.add(p);
		}
		polys.sort((p, q) -> Double.compare(p[6], q[6]));
		g.setStroke(new BasicStroke(0.6f));
		for (double[] p : polys)
		{
			Polygon poly = new Polygon(
				new int[]{(int) (cx + p[0] * scale), (int) (cx + p[2] * scale), (int) (cx + p[4] * scale)},
				new int[]{(int) (base - p[1] * scale), (int) (base - p[3] * scale), (int) (base - p[5] * scale)}, 3);
			int rgb = (int) p[7];
			double s = p[8];
			g.setColor(new Color(clamp(((rgb >> 16) & 255) * s), clamp(((rgb >> 8) & 255) * s), clamp((rgb & 255) * s)));
			g.fillPolygon(poly);
			g.drawPolygon(poly);
		}
	}

	private static double[] sub(LoveBugMesh.Vec a, LoveBugMesh.Vec b)
	{
		return new double[]{a.x - b.x, a.up - b.up, a.z - b.z};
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
