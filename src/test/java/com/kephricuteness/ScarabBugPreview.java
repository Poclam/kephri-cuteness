package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugMesh;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders the little ladybugs designed for each of Kephri's scarabs, side by side. */
public class ScarabBugPreview
{
	public static void main(String[] args) throws Exception
	{
		Object[][] bugs = {
			{"Soldier (melee)", new LoveBugMesh.Style(false, 0xD9232F, LoveBugMesh.Hat.NONE), false, 1.0},
			{"Spitting (ranged)", new LoveBugMesh.Style(false, 0x3FB04A, LoveBugMesh.Hat.NONE), false, 1.0},
			{"Arcane (magic)", new LoveBugMesh.Style(false, 0x8E46D8, LoveBugMesh.Hat.WIZARD), true, 1.0},
			{"Agile / exploding", new LoveBugMesh.Style(false, 0xFF6FAE, LoveBugMesh.Hat.NONE), true, 0.17 / 0.55},
		};
		int w = 380;
		BufferedImage img = new BufferedImage(w * bugs.length, 420, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0x3B2F2A));
		g.fillRect(0, 0, img.getWidth(), img.getHeight());
		for (int i = 0; i < bugs.length; i++)
		{
			LoveBugMesh.Pose pose = new LoveBugMesh.Pose();
			if ((boolean) bugs[i][2])
			{
				// Flying: wings out, legs dangling.
				pose.rise = 110;
				pose.shellLift = 0.45;
				pose.shellSpread = 1.4;
				pose.wingsOut = 1;
				pose.legsFree = 1;
				pose.legScrunch = 0.4;
			}
			// Drawn to scale: the Agile ladybug is about a third the size of the others in game.
			LoveBugAnimationPreview.draw(g, LoveBugMesh.build(pose, (LoveBugMesh.Style) bugs[i][1]), i * w + w / 2, 360, 0.55 * (double) bugs[i][3]);
			g.setColor(Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 15));
			String label = (String) bugs[i][0];
			g.drawString(label, i * w + 14, 26);
		}
		g.dispose();
		ImageIO.write(img, "png", new File(args[0]));
	}
}
