package com.kephricuteness;

import com.kephricuteness.lovebug.LoveBugMesh;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws the Love Bug into the plugin's 48x72 Plugin Hub icon (icon.png). */
public class IconRender
{
	public static void main(String[] args) throws Exception
	{
		int w = 48 * 8;
		int h = 72 * 8;
		BufferedImage big = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = big.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		LoveBugAnimationPreview.draw(g, LoveBugMesh.build(new LoveBugMesh.Pose()), w / 2 - 20, h - 30, 0.74);
		g.dispose();
		BufferedImage icon = new BufferedImage(48, 72, BufferedImage.TYPE_INT_ARGB);
		Graphics2D s = icon.createGraphics();
		s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		s.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		// Step down in halves for a smoother result.
		BufferedImage step = big;
		while (step.getWidth() > 96)
		{
			BufferedImage half = new BufferedImage(step.getWidth() / 2, step.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
			Graphics2D hg = half.createGraphics();
			hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			hg.drawImage(step, 0, 0, half.getWidth(), half.getHeight(), null);
			hg.dispose();
			step = half;
		}
		s.drawImage(step, 0, 0, 48, 72, null);
		s.dispose();
		ImageIO.write(icon, "png", new File(args[0]));
	}
}
