package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugMesh;
import com.kephricuteness.lovebug.ScarabBugAnimation;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** A still sheet of every scarab ladybug move: one row per move, six moments across. */
public class ScarabAnimationPreview
{
	public static void main(String[] args) throws Exception
	{
		ScarabBugAnimation[] moves = ScarabBugAnimation.values();
		LoveBugMesh.Style style = new LoveBugMesh.Style(false, 0xD9232F, LoveBugMesh.Hat.HELMET);
		int steps = 6;
		int w = 200;
		int h = 190;
		BufferedImage img = new BufferedImage(w * steps + 120, h * moves.length, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0x3B2F2A));
		g.fillRect(0, 0, img.getWidth(), img.getHeight());
		for (int m = 0; m < moves.length; m++)
		{
			g.setColor(Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 13));
			g.drawString(moves[m].name(), 8, m * h + h / 2);
			for (int k = 0; k < steps; k++)
			{
				double t = (double) k / (steps - (moves[m].loops ? 0 : 1));
				LoveBugAnimationPreview.draw(g, LoveBugMesh.build(moves[m].at(t), style), 120 + k * w + w / 2, m * h + h - 20, 0.3);
			}
		}
		g.dispose();
		ImageIO.write(img, "png", new File(args[0]));
	}
}
