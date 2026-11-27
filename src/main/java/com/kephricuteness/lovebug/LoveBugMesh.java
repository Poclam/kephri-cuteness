package com.kephricuteness.lovebug;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Love Bug: a chubby pastel ladybug with heart spots, standing on a giant heart.
 * Built from simple shapes in code, the way the EV Bloat plugin builds its character.
 *
 * Coordinates here are "up is positive" game units (128 = one tile), centered on the
 * NPC's tile, facing +z. Converting to the game's model space (where up is negative y)
 * happens when the model is made.
 */
public final class LoveBugMesh
{
	public static final class Vec
	{
		public final double x;
		public final double up;
		public final double z;

		public Vec(double x, double up, double z)
		{
			this.x = x;
			this.up = up;
			this.z = z;
		}

		Vec plus(Vec o)
		{
			return new Vec(x + o.x, up + o.up, z + o.z);
		}

		Vec times(double s)
		{
			return new Vec(x * s, up * s, z * s);
		}

		Vec minus(Vec o)
		{
			return new Vec(x - o.x, up - o.up, z - o.z);
		}

		double dot(Vec o)
		{
			return x * o.x + up * o.up + z * o.z;
		}

		Vec cross(Vec o)
		{
			return new Vec(up * o.z - z * o.up, z * o.x - x * o.z, x * o.up - up * o.x);
		}

		double length()
		{
			return Math.sqrt(dot(this));
		}

		Vec unit()
		{
			double l = Math.sqrt(dot(this));
			return l == 0 ? this : times(1 / l);
		}
	}

	public static final class Triangle
	{
		public final Vec a;
		public final Vec b;
		public final Vec c;
		/** Color as 0xRRGGBB. */
		public final int rgb;

		Triangle(Vec a, Vec b, Vec c, int rgb)
		{
			this.a = a;
			this.b = b;
			this.c = c;
			this.rgb = rgb;
		}
	}

	/** How the Love Bug is posed. All zero is standing idle. */
	public static final class Pose
	{
		/** Extra height of the bug above the heart, in game units. */
		public double rise;
		/** 0 = shell closed, 1 = shell fully open with wings out. */
		public double wingsOpen;
		/** Antenna wiggle, -1..1. */
		public double antennaWiggle;
		/** Body roll in radians (positive tips to the bug's left). */
		public double roll;
		/** Head nod in radians (positive looks down). */
		public double nod;
		/** Walk cycle position in radians. Legs step in two alternating sets of three. */
		public double legPhase;
		/** How high a stepping foot lifts, in game units. 0 = feet stay planted. */
		public double legLift;
		/** Heart rocking forward (+) or back (-), in radians, pivoting on its point. */
		public double heartTilt;
		/** Heart size change for a heartbeat: 0.1 = 10% bigger. */
		public double heartPulse;
		/** 0 = antennae up, 1 = antennae drooping (dizzy or defeated). */
		public double droop;
		/** Heart lifted off the ground, in game units (a bounce). The bug rides up with it. */
		public double heartBounce;
		/** Heart leaning to the side (+ = bug's left), in radians, pivoting on its point. The bug rides along. */
		public double heartRoll;
		/** Shell halves' back ends lifting up from the hinge near the head, in radians. */
		public double shellLift;
		/** Shell halves swinging out to the sides, in radians (about 1.6 = flat out sideways, more = sweeping down). */
		public double shellSpread;
		/** 0 = flying wings folded away, 1 = fully out. */
		public double wingsOut;
		/** Heart squished flat by a landing: 0 = normal, 0.3 = 30% shorter (and wider). */
		public double heartSquash;
		/** Heart slumped into a low mound, its sides drooping to the ground (like Kephri's ball when she's
		 * stunned or dies): 0 = normal heart, 1 = fully slumped. */
		public double heartMelt;
		/** Body curved down over the heart, front and back drooping (like Kephri lying on her ball): 0..1. */
		public double drape;
		/** Body pitch in radians (positive tips the nose down). */
		public double pitch;
		/** Body moved sideways (+x) and forward (+z) off the heart, in game units. */
		public double shiftX;
		public double shiftZ;
		/** 0 = feet grip the heart, 1 = legs hang free from the body (off the heart, upside down). */
		public double legsFree;
		/** Legs pulled in tight to the body when hanging free, 0..1. */
		public double legScrunch;
		/** 0 = legs placed as usual, 1 = limp: hanging almost straight down toward the ground, barely bent. */
		public double legsLimp;
	}

	/** What sits on the bug's head. */
	public enum Hat
	{
		CROWN, HELMET, BOW, WIZARD, NONE
	}

	/** Looks that differ between the Love Bug and the little ladybugs standing in for the scarabs. */
	public static final class Style
	{
		/** Whether she stands on the big heart (only the Love Bug does). */
		public boolean heart = true;
		public int shell = SHELL_RED;
		public Hat hat = Hat.CROWN;

		public Style()
		{
		}

		public Style(boolean heart, int shell, Hat hat)
		{
			this.heart = heart;
			this.shell = shell;
			this.hat = hat;
		}
	}

	// Palette
	public static final int HEART_PINK = 0xFF8CC8;
	// Ladybug colors: red shell, black spots, head and legs, with pink touches.
	public static final int SHELL_RED = 0xD9232F;
	public static final int SPOT_BLACK = 0x161013;
	public static final int HEAD_BLACK = 0x1E1619;
	public static final int EYE_WHITE = 0xFFFFFF;
	public static final int PUPIL = 0x0A0608;
	public static final int SHINE = 0xFFFFFF;
	public static final int CHEEK = 0xFF9DB8;
	public static final int LEG = 0x1E1619;
	public static final int LEG_BAND = 0xE0457B;
	public static final int WING = 0xFFD6EC;
	public static final int GOLD = 0xFFCC45;
	public static final int GEM = 0xE8306E;
	public static final int SILVER = 0xC9CDD8;
	public static final int WIZARD_PURPLE = 0x4B2A8A;
	public static final int STAR_GOLD = 0xFFD84A;

	// Overall layout (game units)
	// About the size of Kephri's ball: 290 wide, 245 tall.
	private static final double HEART_SCALE = 128;
	// Squashes the big heart a little, so it isn't taller than her ball.
	private static final double HEART_TALL = 0.85;
	// How much thicker (front to back) the big heart is than a normal heart, so the legs have room to spread.
	private static final double HEART_DEPTH = 1.7;
	private static final double BODY_RX = 125;
	private static final double BODY_RY = 95;
	private static final double BODY_RZ = 145;
	// Gap between the top of the heart and the bottom of the belly, like Kephri's body above her ball.
	private static final double BODY_GAP = 105;
	// The belly's lowest point below the body center.
	private static final double BELLY_DROP = BODY_RY * 0.9;

	private final List<Triangle> faces = new ArrayList<>();
	/** For checking offline: how many legs still cut through the heart in the last build. */
	public static int legsClipping;
	// The inside of the shape being built: a point, or a line segment (pivotA to pivotB) for tubes.
	// Each triangle is turned so its front faces away from it, because the game only draws front faces.
	// Null means leave the triangle as given (shapes drawn deliberately from both sides).
	private Vec pivotA;
	private Vec pivotB;
	// How the big heart is slumped (see deform). Set while building it.
	private double melt;
	private double meltSize;
	private double meltTall;
	private boolean drawingBigHeart;
	private Style style = new Style();
	// Without the heart, how high the body's center stands above the ground.
	private static final double STAND_HEIGHT = 205;

	private LoveBugMesh()
	{
	}

	public static List<Triangle> build(Pose pose)
	{
		return build(pose, new Style());
	}

	public static List<Triangle> build(Pose pose, Style style)
	{
		LoveBugMesh m = new LoveBugMesh();
		legsClipping = 0;
		m.style = style;
		m.make(pose);
		return Collections.unmodifiableList(m.faces);
	}

	private void make(Pose pose)
	{
		// The giant heart she stands on, point down on the ground, broad side facing forward.
		double heartBottom = heartExtent(-1);
		// Squish: the heart flattens and spreads out when it lands, then springs back.
		double wide = 1 + 0.45 * pose.heartSquash;
		double heartScale = HEART_SCALE * (1 + pose.heartPulse) * wide;
		double heartTall = HEART_TALL * (1 - pose.heartSquash) / wide;
		double tall = heartScale * heartTall;
		Frame heartFrame = Frame.at(new Vec(0, -heartBottom * tall, 0)).nodded(pose.heartTilt).rolled(pose.heartRoll);
		// Keep the point on the ground while it rocks and sways, then lift it for a bounce.
		Vec tipNow = heartFrame.point(new Vec(0, heartBottom * tall, 0));
		heartFrame = new Frame(heartFrame.o.minus(tipNow).plus(new Vec(0, pose.heartBounce, 0)),
			heartFrame.right, heartFrame.forward, heartFrame.upAxis);
		melt = Math.max(0, Math.min(1, pose.heartMelt));
		meltSize = heartScale;
		meltTall = heartTall;
		if (style.heart)
		{
			drawingBigHeart = true;
			heart(heartFrame, heartScale, HEART_DEPTH, heartTall, 16, 11, HEART_PINK);
			drawingBigHeart = false;
		}
		else
		{
			// No heart: put it far underground so nothing ever touches it.
			heartFrame = Frame.at(new Vec(0, -100000, 0));
			melt = 0;
		}
		double heartTop = (heartExtent(1) - heartBottom) * HEART_SCALE * HEART_TALL;

		// The bug stands on long legs above the heart, like Kephri above her ball,
		// and rides along as the heart sways and bounces.
		Vec topNow = style.heart ? heartFrame.point(deform(new Vec(0, heartExtent(1) * tall, 0)))
			: new Vec(0, STAND_HEIGHT - BODY_GAP - BELLY_DROP + pose.heartBounce, 20);
		Vec bodyCenter = new Vec(topNow.x + pose.shiftX, topNow.up + BODY_GAP + BELLY_DROP + pose.rise, -20 + topNow.z + pose.shiftZ);
		Frame body = Frame.at(bodyCenter).rolled(pose.roll).nodded(pose.pitch);

		int bodyStart = faces.size();
		// Round belly under the shell (shows when the shell opens).
		ellipsoid(body.child(new Vec(0, -BODY_RY * 0.15, 0), new Vec(0, 0, 1), new Vec(0, 1, 0)),
			BODY_RX * 0.9, BODY_RY * 0.75, BODY_RZ * 0.9, 10, 6, HEAD_BLACK);

		// Shell: two red halves (elytra), each hinged at its own front corner near the head. Like a real
		// ladybug taking off, each one tilts up a little and swings out sideways until it sticks straight
		// out from the body, and the wings unfold from underneath. Spreading further than straight out
		// sweeps them down toward the ground (Kephri's big flaps).
		double shellLift = pose.shellLift + 0.45 * pose.wingsOpen;
		double spread = pose.shellSpread + 1.45 * pose.wingsOpen;
		double swing = Math.min(spread, 1.45);
		double sweepDown = Math.max(0, spread - 1.45);
		double wingsOut = Math.min(1, pose.wingsOut + pose.wingsOpen);
		for (int side = -1; side <= 1; side += 2)
		{
			Vec hinge = body.point(new Vec(side * 15, BODY_RY * 0.45, BODY_RZ * 0.75));
			Frame half = body.turnedAbout(hinge, body.right, shellLift)
				.turnedAbout(hinge, body.upAxis, -side * swing)
				.turnedAbout(hinge, body.forward, -side * sweepDown);
			halfEllipsoid(half, BODY_RX, BODY_RY, BODY_RZ, 7, 12, side, style.shell);
			// Black heart spots of different sizes painted onto the shell, each outlined in pink.
			// (how far from the top toward the side, how far toward the front) in radians, then size.
			double[][] spots = {
				{0.36, 0.62, 19}, {0.42, -0.05, 14}, {0.34, -0.72, 17},
				{0.95, 0.38, 12}, {1.0, -0.42, 16},
			};
			for (double[] sp : spots)
			{
				shellSpot(half, side, sp[0], sp[1], sp[2]);
			}
		}
		// Wings unfold from under the shell.
		if (wingsOut > 0.05)
		{
			for (int side = -1; side <= 1; side += 2)
			{
				wing(body, side, wingsOut, WING);
			}
		}

		int bodyEnd = faces.size();
		// Six long insect legs gripping the sides of the heart, set like Kephri's:
		// the front pair reaches forward, the middle pair goes straight down, the back pair angles back a little.
		// Leg lengths come from the standing pose, so the legs bend (rather than stretch) as she moves.
		double[] reach = {-30, 0, 70}; // back, middle, front: how far forward each foot lands from its hip
		Frame restBody = style.heart ? Frame.at(new Vec(0, heartTop + BODY_GAP + BELLY_DROP, -20)) : Frame.at(new Vec(0, STAND_HEIGHT, 0));
		Frame restHeart = Frame.at(new Vec(0, -heartBottom * HEART_SCALE * HEART_TALL, 0));
		for (int side = -1; side <= 1; side += 2)
		{
			for (int i = -1; i <= 1; i++)
			{
				Vec hipLocal = new Vec(side * BODY_RX * 0.6, -BODY_RY * 0.6, i * BODY_RZ * 0.3);
				Vec restHip = restBody.point(hipLocal);
				double meltNow = melt;
				melt = 0;
				Vec restFoot = style.heart
					? heartSurface(restHeart, HEART_SCALE, HEART_TALL, side, restHip.z + reach[i + 1]).plus(new Vec(side * 6, 0, 0))
					: new Vec(restHip.x + side * 110, 0, restHip.z + reach[i + 1] * 1.4);
				melt = meltNow;
				Vec restKnee = restHip.plus(restFoot.minus(restHip).times(0.45)).plus(new Vec(side * 28, 12, 0));
				double upper = restKnee.minus(restHip).length();
				double lower = restFoot.minus(restKnee).length();

				// Walking: legs step in two sets of three (front and back of one side with the middle of the other).
				int set = (i + side + 2) % 2;
				double step = pose.legPhase + set * Math.PI;
				double stride = pose.legLift > 0 ? 30 * Math.cos(step) : 0;
				double lift = pose.legLift * Math.max(0, Math.sin(step));

				Vec hip = drape(body.point(hipLocal), body, pose.drape);
				Vec grip = style.heart
					? heartSurface(heartFrame, heartScale, heartTall, side, restHip.z + reach[i + 1] + stride)
						.plus(new Vec(side * (6 + lift * 0.5), lift, 0))
					: new Vec(bodyCenter.x + hipLocal.x + side * 110, lift, bodyCenter.z + hipLocal.z + reach[i + 1] * 1.4 + stride);
				// Hanging free from the body (knocked off the heart, or upside down): legs splay out
				// below the belly, pulled in by legScrunch, wiggling with the walk cycle.
				double reachDown = (upper + lower) * 0.8 * (1 - 0.55 * pose.legScrunch);
				double kick = pose.legLift * Math.sin(pose.legPhase + i * 2.1 + side);
				Vec free = body.point(new Vec(side * (BODY_RX * 0.6 + 70 * (1 - 0.6 * pose.legScrunch)),
					-BODY_RY * 0.6 - reachDown * 0.75 + kick, hipLocal.z + reach[i + 1] * 0.6 + kick * 0.5));
				Vec foot = grip.times(1 - pose.legsFree).plus(free.times(pose.legsFree));
				// Limp: the leg just hangs, nearly straight, down toward the ground and a little out to the side.
				if (pose.legsLimp > 0)
				{
					Vec hang = hip.plus(new Vec(side * 0.4, -1, i * 0.15).unit().times((upper + lower) * 0.97));
					foot = foot.times(1 - pose.legsLimp).plus(hang.times(pose.legsLimp));
				}
				// Never let a leg pass through the heart (it matters when she's lying on it), and never stretch it:
				// the foot sits on or outside the heart within the leg's reach, and the knee always comes from
				// the leg's real lengths, bending away from the heart. If a leg still cuts through, the foot
				// slides further out from the heart and the knee is worked out again.
				foot = outOfHeart(foot, heartFrame, heartScale, heartTall, 16);
				foot = withinReach(hip, foot, upper + lower - 1);
				foot = new Vec(foot.x, Math.max(foot.up, 6), foot.z); // never below the ground
				Vec bend = body.dir(new Vec(side, 0.4, 0));
				Vec knee = knee(hip, foot, upper, lower, bend.plus(hip.plus(foot).times(0.5).minus(heartFrame.o).unit().times(1.5)));
				for (int k = 0; k < 12 && (cutsHeart(hip, knee, heartFrame, heartScale, heartTall)
					|| cutsHeart(knee, foot, heartFrame, heartScale, heartTall)); k++)
				{
					foot = withinReach(hip, heartFrame.o.plus(foot.minus(heartFrame.o).times(1.12)), upper + lower - 1);
					foot = new Vec(foot.x, Math.max(foot.up, 6), foot.z);
					knee = knee(hip, foot, upper, lower, bend.plus(knee.minus(heartFrame.o).unit().times(2)));
				}
				if (cutsHeart(hip, knee, heartFrame, heartScale, heartTall) || cutsHeart(knee, foot, heartFrame, heartScale, heartTall))
				{
					legsClipping++;
				}
				leg(hip, knee, foot);
			}
		}

		int headStart = faces.size();
		// Head at the front, with big eyes and blushing cheeks.
		Vec headCenter = body.point(new Vec(0, 0, BODY_RZ * 0.92));
		Frame head = new Frame(headCenter, body.right, body.forward, body.upAxis).nodded(pose.nod);
		ellipsoid(head, 78, 68, 62, 10, 7, HEAD_BLACK);
		for (int side = -1; side <= 1; side += 2)
		{
			Frame eye = head.child(new Vec(side * 32, 14, 48), new Vec(side * 0.35, 0.1, 1).unit(), new Vec(0, 1, 0));
			ellipsoid(eye, 26, 30, 14, 8, 5, EYE_WHITE);
			Frame pupil = eye.child(new Vec(0, -3, 11), new Vec(0, 0, 1), new Vec(0, 1, 0));
			ellipsoid(pupil, 15, 18, 7, 6, 4, PUPIL);
			Frame shine = pupil.child(new Vec(-5, 7, 6), new Vec(0, 0, 1), new Vec(0, 1, 0));
			ellipsoid(shine, 5, 5, 3, 4, 3, SHINE);
			Frame cheek = head.child(new Vec(side * 50, -22, 38), new Vec(side * 0.6, 0, 1).unit(), new Vec(0, 1, 0));
			ellipsoid(cheek, 15, 10, 5, 6, 3, CHEEK);

			// Antennae with heart tips.
			double wiggle = pose.antennaWiggle * 0.25 * side;
			Vec root = head.point(new Vec(side * 32, 48, 34));
			Vec tip = head.point(new Vec(side * (80 + 30 * wiggle + 40 * pose.droop), 150 - 120 * pose.droop, 75 + 40 * wiggle + 20 * pose.droop));
			tube(root, tip, 5, 5, LEG);
			Frame tipHeart = Frame.at(tip).child(new Vec(0, 10, 0), new Vec(0, 0, 1), new Vec(0, 1, 0));
			heart(tipHeart, 22, 6, 5, HEART_PINK);
		}

		// Centered 6.6 further forward than before it shrank, so its front edge stays in the same place.
		Frame top = head.child(new Vec(0, 64, 2.6), new Vec(0, 0, 1), new Vec(0, 1, 0)).nodded(-0.2);
		switch (style.hat)
		{
			case CROWN:
				crown(top);
				break;
			case HELMET:
				helmet(head);
				break;
			case BOW:
				bow(head);
				break;
			case WIZARD:
				wizardHat(head);
				break;
			default:
				break;
		}

		// Curve the body (shell, belly, wings) and head down over the heart.
		if (pose.drape > 0)
		{
			for (int i = 0; i < faces.size(); i++)
			{
				if ((i >= bodyStart && i < bodyEnd) || i >= headStart)
				{
					Triangle t = faces.get(i);
					faces.set(i, new Triangle(drape(t.a, body, pose.drape), drape(t.b, body, pose.drape),
						drape(t.c, body, pose.drape), t.rgb));
				}
			}
		}
	}

	/**
	 * Bends a point of the body down the further it is toward the front or back, so the body arches
	 * over whatever is under it. The middle (where the legs attach) hardly moves; the head droops most.
	 */
	private static Vec drape(Vec p, Frame body, double amount)
	{
		if (amount <= 0)
		{
			return p;
		}
		double along = p.minus(body.o).dot(body.forward) / BODY_RZ;
		double sag = amount * 60 * along * along;
		return p.minus(body.upAxis.times(sag));
	}

	/** A knight's helmet: a silver dome over the top of the head, a visor brim and a pink heart plume. */
	private void helmet(Frame head)
	{
		Frame f = head.child(new Vec(0, 40, -12), new Vec(0, 0, 1), new Vec(0, 1, 0));
		dome(f, 74, 52, 66, 10, 4, SILVER);
		// Brim across the front, above the eyes.
		ellipsoid(head.child(new Vec(0, 44, 36), new Vec(0, 0, 1), new Vec(0, 1, 0)), 60, 6, 16, 8, 3, SILVER);
		// Plume on top.
		Vec base = f.point(new Vec(0, 50, -6));
		Vec tip = f.point(new Vec(0, 95, -26));
		tube(base, tip, 6, 4, SILVER);
		heart(Frame.at(tip).child(new Vec(0, 6, 0), new Vec(0, 0, 1), new Vec(0, 1, 0)), 22, 6, 5, HEART_PINK);
	}

	/** A big pink ribbon bow on top of the head. */
	private void bow(Frame head)
	{
		Frame f = head.child(new Vec(0, 74, 8), new Vec(0, 0, 1), new Vec(0, 1, 0));
		for (int side = -1; side <= 1; side += 2)
		{
			Frame loop = f.child(new Vec(side * 40, 10, 0), new Vec(side, 0.45, 0).unit(), new Vec(0, 1, 0));
			ellipsoid(loop, 24, 28, 42, 8, 4, HEART_PINK);
			Frame tail = f.child(new Vec(side * 18, -20, 6), new Vec(side * 0.5, -1, 0.2).unit(), new Vec(0, 0, 1));
			ellipsoid(tail, 10, 5, 26, 6, 3, GEM);
		}
		ellipsoid(f, 16, 16, 16, 6, 4, GEM);
	}

	/** A tall pointy wizard hat with a wide brim and a gold star on the tip. */
	private void wizardHat(Frame head)
	{
		Frame f = head.child(new Vec(0, 52, -4), new Vec(0, 0, 1), new Vec(0, 1, 0)).nodded(-0.15);
		ellipsoid(f, 92, 6, 92, 12, 3, WIZARD_PURPLE);
		Vec base = f.point(new Vec(0, 0, 0));
		Vec bend = f.point(new Vec(0, 95, -10));
		Vec tip = f.point(new Vec(0, 150, -45));
		taper(base, bend, 58, 26, 10, WIZARD_PURPLE);
		taper(bend, tip, 26, 2, 8, WIZARD_PURPLE);
		// Pink band around the hat.
		taper(f.point(new Vec(0, 4, 0)), f.point(new Vec(0, 18, -1)), 59, 54, 10, HEART_PINK);
		heart(Frame.at(tip).child(new Vec(0, 4, 0), new Vec(0, 0, 1), new Vec(0, 1, 0)), 18, 6, 5, STAR_GOLD);
	}

	/** The top half of an ellipsoid, closed by nothing underneath (it sits on a head). */
	private void dome(Frame f, double rx, double ry, double rz, int around, int rings, int rgb)
	{
		around(f.o, null, () ->
		{
			Vec[][] p = new Vec[rings + 1][around];
			for (int i = 0; i <= rings; i++)
			{
				double v = (Math.PI / 2) * i / rings;
				for (int j = 0; j < around; j++)
				{
					double u = 2 * Math.PI * j / around;
					p[i][j] = f.point(new Vec(rx * Math.sin(v) * Math.cos(u), ry * Math.cos(v), rz * Math.sin(v) * Math.sin(u)));
				}
			}
			for (int i = 0; i < rings; i++)
			{
				for (int j = 0; j < around; j++)
				{
					int k = (j + 1) % around;
					if (i == 0)
					{
						tri(p[0][j], p[1][k], p[1][j], rgb);
					}
					else
					{
						quad(p[i][j], p[i][k], p[i + 1][k], p[i + 1][j], rgb);
					}
				}
			}
		});
	}

	/** A little gold crown with five points, gem tips and a heart gem on the front. */
	private void crown(Frame f)
	{
		int n = 10;
		double r = 44 * 0.85; // 85% of the original size
		double bandHeight = 20;
		double pointHeight = 34;
		Vec[] low = new Vec[n];
		Vec[] high = new Vec[n];
		for (int i = 0; i < n; i++)
		{
			double a = 2 * Math.PI * i / n;
			low[i] = f.point(new Vec(r * Math.sin(a), 0, r * Math.cos(a)));
			high[i] = f.point(new Vec(r * Math.sin(a), bandHeight, r * Math.cos(a)));
		}
		for (int i = 0; i < n; i++)
		{
			int k = (i + 1) % n;
			// Both sides, so the inside of the band shows too.
			quad(low[i], low[k], high[k], high[i], GOLD);
			quad(low[i], high[i], high[k], low[k], GOLD);
		}
		// Five points rising from the band, every other band segment.
		for (int i = 0; i < n; i += 2)
		{
			int k = (i + 1) % n;
			int m = (i + 2) % n;
			double a = 2 * Math.PI * (i + 1) / n;
			Vec tip = f.point(new Vec(r * 1.05 * Math.sin(a), bandHeight + pointHeight, r * 1.05 * Math.cos(a)));
			tri(high[i], high[k], tip, GOLD);
			tri(high[i], tip, high[k], GOLD);
			tri(high[k], high[m], tip, GOLD);
			tri(high[k], tip, high[m], GOLD);
			Frame gem = f.child(new Vec(r * 1.05 * Math.sin(a), bandHeight + pointHeight + 4, r * 1.05 * Math.cos(a)),
				new Vec(0, 0, 1), new Vec(0, 1, 0));
			ellipsoid(gem, 9, 9, 9, 5, 3, GEM);
		}
		// Heart gem on the front of the band.
		Frame front = f.child(new Vec(0, bandHeight * 0.55, r + 2), new Vec(0, 0, 1), new Vec(0, 1, 0));
		heart(front, 14, 6, 4, GEM);
	}

	// ---- Shapes ----

	/** A local coordinate frame: origin plus right / forward / up axes. */
	static final class Frame
	{
		final Vec o;
		final Vec right;
		final Vec forward;
		final Vec upAxis;

		Frame(Vec o, Vec right, Vec forward, Vec upAxis)
		{
			this.o = o;
			this.right = right;
			this.forward = forward;
			this.upAxis = upAxis;
		}

		static Frame at(Vec o)
		{
			return new Frame(o, new Vec(1, 0, 0), new Vec(0, 0, 1), new Vec(0, 1, 0));
		}

		Vec point(Vec local)
		{
			return o.plus(right.times(local.x)).plus(upAxis.times(local.up)).plus(forward.times(local.z));
		}

		Vec dir(Vec local)
		{
			return right.times(local.x).plus(upAxis.times(local.up)).plus(forward.times(local.z));
		}

		/** A child frame at a local position whose forward axis points along a local direction. */
		Frame child(Vec localPos, Vec localForward, Vec localUpHint)
		{
			Vec f = dir(localForward).unit();
			Vec hint = dir(localUpHint).unit();
			if (Math.abs(f.dot(hint)) > 0.95)
			{
				hint = dir(new Vec(1, 0, 0)).unit();
			}
			Vec r = hint.cross(f).unit();
			Vec u = f.cross(r).unit();
			return new Frame(point(localPos), r, f, u);
		}

		/** This frame turned by an angle around an axis through a pivot point (a hinge). */
		Frame turnedAbout(Vec pivot, Vec axis, double angle)
		{
			Vec offset = rot(o.minus(pivot), axis, angle);
			return new Frame(pivot.plus(offset), rot(right, axis, angle), rot(forward, axis, angle), rot(upAxis, axis, angle));
		}

		Frame rolled(double angle)
		{
			return rotate(forward, angle);
		}

		Frame nodded(double angle)
		{
			return rotate(right, angle);
		}

		Frame rotatedAboutZ(double angle)
		{
			return rotate(forward, angle);
		}

		private Frame rotate(Vec axis, double angle)
		{
			return new Frame(o, rot(right, axis, angle), rot(forward, axis, angle), rot(upAxis, axis, angle));
		}

		private static Vec rot(Vec v, Vec k, double a)
		{
			k = k.unit();
			double c = Math.cos(a);
			double s = Math.sin(a);
			return v.times(c).plus(k.cross(v).times(s)).plus(k.times(k.dot(v) * (1 - c)));
		}
	}

	private void tri(Vec a, Vec b, Vec c, int rgb)
	{
		if (pivotA != null)
		{
			Vec centroid = a.plus(b).plus(c).times(1 / 3.0);
			Vec inside = pivotA;
			if (pivotB != null)
			{
				Vec axis = pivotB.minus(pivotA);
				double t = Math.max(0, Math.min(1, centroid.minus(pivotA).dot(axis) / Math.max(1e-9, axis.dot(axis))));
				inside = pivotA.plus(axis.times(t));
			}
			Vec normal = b.minus(a).cross(c.minus(a));
			if (normal.dot(centroid.minus(inside)) < 0)
			{
				Vec swap = b;
				b = c;
				c = swap;
			}
		}
		faces.add(new Triangle(a, b, c, rgb));
	}

	/** Runs a shape-building step with the given inside point (or segment), restoring the previous one after. */
	private void around(Vec a, Vec b, Runnable shape)
	{
		Vec oldA = pivotA;
		Vec oldB = pivotB;
		pivotA = a;
		pivotB = b;
		shape.run();
		pivotA = oldA;
		pivotB = oldB;
	}

	private void quad(Vec a, Vec b, Vec c, Vec d, int rgb)
	{
		tri(a, b, c, rgb);
		tri(a, c, d, rgb);
	}

	private void ellipsoid(Frame f, double rx, double ry, double rz, int around, int rings, int rgb)
	{
		around(f.o, null, () -> ellipsoidShape(f, rx, ry, rz, around, rings, rgb));
	}

	private void ellipsoidShape(Frame f, double rx, double ry, double rz, int around, int rings, int rgb)
	{
		Vec[][] p = new Vec[rings + 1][around];
		for (int i = 0; i <= rings; i++)
		{
			double v = Math.PI * i / rings;
			for (int j = 0; j < around; j++)
			{
				double u = 2 * Math.PI * j / around;
				p[i][j] = f.point(new Vec(rx * Math.sin(v) * Math.cos(u), ry * Math.cos(v), rz * Math.sin(v) * Math.sin(u)));
			}
		}
		grid(p, around, rings, true, rgb);
	}

	/** One side (left = -1, right = +1) of a domed shell. */
	private void halfEllipsoid(Frame f, double rx, double ry, double rz, int around, int rings, int side, int rgb)
	{
		around(f.o, null, () -> halfEllipsoidShape(f, rx, ry, rz, around, rings, side, rgb));
	}

	private void halfEllipsoidShape(Frame f, double rx, double ry, double rz, int around, int rings, int side, int rgb)
	{
		Vec[][] p = new Vec[rings + 1][around + 1];
		for (int i = 0; i <= rings; i++)
		{
			double v = Math.PI * i / rings - Math.PI / 2; // front to back
			for (int j = 0; j <= around; j++)
			{
				double u = (Math.PI / 2) * j / around; // top center to side
				double sx = Math.cos(v) * Math.sin(u);
				double sy = Math.cos(v) * Math.cos(u);
				double sz = Math.sin(v);
				p[i][j] = f.point(new Vec(side * rx * sx, ry * sy * 0.95 - ry * 0.05, rz * sz));
			}
		}
		for (int i = 0; i < rings; i++)
		{
			for (int j = 0; j < around; j++)
			{
				if (side > 0)
				{
					quad(p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1], rgb);
				}
				else
				{
					quad(p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j], rgb);
				}
			}
		}
	}

	private void grid(Vec[][] p, int around, int rings, boolean wrap, int rgb)
	{
		for (int i = 0; i < rings; i++)
		{
			for (int j = 0; j < around; j++)
			{
				int k = (j + 1) % around;
				if (i == 0)
				{
					tri(p[0][j], p[1][k], p[1][j], rgb);
				}
				else if (i == rings - 1)
				{
					tri(p[i][j], p[i][k], p[i + 1][j], rgb);
				}
				else
				{
					quad(p[i][j], p[i][k], p[i + 1][k], p[i + 1][j], rgb);
				}
			}
		}
	}

	/**
	 * One insect leg, styled like Kephri's: a thick black thigh that swells in the middle, then a slimmer
	 * shin made of three tapering bead-like segments in alternating black and pink bands, ending in a
	 * pink claw point.
	 */
	private void leg(Vec hip, Vec knee, Vec foot)
	{
		Vec mid = hip.plus(knee.minus(hip).times(0.45));
		taper(hip, mid, 9, 15, 5, LEG);
		taper(mid, knee, 15, 8, 5, LEG);
		double[] at = {0, 0.36, 0.7, 1};
		double[] wide = {8.5, 8, 6.5};
		double[] thin = {5.5, 4.5, 0.8};
		int[] color = {LEG, LEG_BAND, LEG};
		for (int k = 0; k < 3; k++)
		{
			Vec a = knee.plus(foot.minus(knee).times(at[k]));
			Vec b = knee.plus(foot.minus(knee).times(at[k + 1]));
			taper(a, b, wide[k], thin[k], 5, k == 2 ? LEG_BAND : color[k]);
		}
	}

	/** An open-ended tube that narrows (or widens) from radius r0 at one end to r1 at the other. */
	private void taper(Vec from, Vec to, double r0, double r1, int sides, int rgb)
	{
		around(from, to, () ->
		{
			Vec axis = to.minus(from).unit();
			Vec hint = Math.abs(axis.up) > 0.9 ? new Vec(1, 0, 0) : new Vec(0, 1, 0);
			Vec r = hint.cross(axis).unit();
			Vec u = axis.cross(r).unit();
			for (int i = 0; i < sides; i++)
			{
				double t0 = 2 * Math.PI * i / sides;
				double t1 = 2 * Math.PI * (i + 1) / sides;
				Vec o0 = r.times(Math.cos(t0)).plus(u.times(Math.sin(t0)));
				Vec o1 = r.times(Math.cos(t1)).plus(u.times(Math.sin(t1)));
				quad(from.plus(o0.times(r0)), from.plus(o1.times(r0)), to.plus(o1.times(r1)), to.plus(o0.times(r1)), rgb);
			}
		});
	}

	private void tube(Vec from, Vec to, double radius, int sides, int rgb)
	{
		around(from, to, () -> tubeShape(from, to, radius, sides, rgb));
	}

	private void tubeShape(Vec from, Vec to, double radius, int sides, int rgb)
	{
		Vec axis = to.minus(from).unit();
		Vec hint = Math.abs(axis.up) > 0.9 ? new Vec(1, 0, 0) : new Vec(0, 1, 0);
		Vec r = hint.cross(axis).unit();
		Vec u = axis.cross(r).unit();
		Vec[] a = new Vec[sides];
		Vec[] b = new Vec[sides];
		for (int i = 0; i < sides; i++)
		{
			double t = 2 * Math.PI * i / sides;
			Vec off = r.times(Math.cos(t) * radius).plus(u.times(Math.sin(t) * radius));
			a[i] = from.plus(off);
			b[i] = to.plus(off.times(0.8));
		}
		for (int i = 0; i < sides; i++)
		{
			int k = (i + 1) % sides;
			quad(a[i], a[k], b[k], b[i], rgb);
		}
		for (int i = 1; i < sides - 1; i++)
		{
			tri(b[0], b[i + 1], b[i], rgb);
		}
	}

	/**
	 * A long see-through-looking flying wing, folded under the shell when closed. As it opens it
	 * swings out to the side and back, like a ladybug's wings in flight. Drawn from both sides.
	 */
	private void wing(Frame body, int side, double open, int rgb)
	{
		Vec base = body.point(new Vec(side * 25, BODY_RY * 0.55, BODY_RZ * 0.45));
		int steps = 8;
		double sweep = 1.3; // radians from pointing straight out to pointing back
		double length = 300 * open;
		Vec prev = null;
		for (int i = 0; i <= steps; i++)
		{
			double a = sweep * i / steps;
			// Leaf shape: longest in the middle of the sweep.
			double len = length * (0.55 + 0.45 * Math.sin(Math.PI * i / steps));
			Vec tip = body.point(new Vec(side * len * Math.cos(a), BODY_RY * 0.55 + len * 0.3 * Math.cos(a),
				BODY_RZ * 0.45 - len * Math.sin(a)));
			if (prev != null)
			{
				tri(base, prev, tip, rgb);
				tri(base, tip, prev, rgb);
			}
			prev = tip;
		}
	}

	/**
	 * A point on a shell half's surface. u goes from the top of the shell (0) down its side (pi/2);
	 * v goes from the back (-pi/2) to the front (pi/2). Matches halfEllipsoid exactly.
	 */
	private static Vec shellPoint(int side, double u, double v, double lift)
	{
		double sx = Math.cos(v) * Math.sin(u);
		double sy = Math.cos(v) * Math.cos(u);
		double sz = Math.sin(v);
		double rx = BODY_RX + lift;
		double ry = BODY_RY + lift;
		double rz = BODY_RZ + lift;
		return new Vec(side * rx * sx, ry * sy * 0.95 - BODY_RY * 0.05, rz * sz);
	}

	/**
	 * A heart-shaped black spot painted onto a shell half, with a pink outline around it.
	 * It follows the curve of the shell, sitting just a hair above it.
	 */
	private void shellSpot(Frame half, int side, double u0, double v0, double size)
	{
		int n = 10;
		Vec[] inner = new Vec[n];
		Vec[] outer = new Vec[n];
		// How many radians one game unit is in each direction at this spot.
		double perU = 1 / (Math.max(1, (BODY_RX + BODY_RY) / 2 * Math.cos(v0)));
		double perV = 1 / BODY_RZ;
		for (int i = 0; i < n; i++)
		{
			double t = 2 * Math.PI * i / n;
			// Classic heart curve, about 1 unit across; lobes point toward the head.
			double hx = Math.pow(Math.sin(t), 3);
			double hy = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16.0 + 0.1;
			inner[i] = half.point(shellPoint(side, u0 + hx * size * perU, v0 + hy * size * perV, 1.5));
			outer[i] = half.point(shellPoint(side, u0 + hx * size * 1.35 * perU, v0 + hy * size * 1.35 * perV, 1.5));
		}
		Vec center = half.point(shellPoint(side, u0, v0 + 0.1 * size * perV, 1.5));
		Vec inside = half.o;
		around(inside, null, () ->
		{
			for (int i = 0; i < n; i++)
			{
				int k = (i + 1) % n;
				tri(center, inner[i], inner[k], SPOT_BLACK);
				quad(inner[i], outer[i], outer[k], inner[k], HEART_PINK);
			}
		});
	}

	/**
	 * A 3D heart (Taubin's heart surface), broad side facing the frame's forward axis,
	 * lobes up. size is roughly the half-width in game units.
	 */
	private void heart(Frame f, double size, int around, int rings, int rgb)
	{
		heart(f, size, 1, 1, around, rings, rgb);
	}

	/**
	 * A point on the side of the big heart (side -1 = left, 1 = right), a little above its
	 * widest point, at the given front-to-back position z.
	 */
	private Vec heartSurface(Frame heart, double scale, double heartTall, int side, double z)
	{
		double hx = side * 0.85;
		double hz = 0.2;
		double hy = z / (scale * HEART_DEPTH);
		double r = 0;
		for (int k = 0; k < 30; k++)
		{
			r = heartRadius(hx, hy, hz, HEART_DEPTH) * scale;
			double got = hy * r;
			if (Math.abs(got) < 1e-6 || Math.abs(got - z) < 0.5)
			{
				break;
			}
			hy *= z / got;
		}
		return heart.point(deform(new Vec(hx * r, hz * r * heartTall, hy * r)));
	}

	/** The foot pulled back toward the hip if it's further away than the leg can reach. */
	private static Vec withinReach(Vec hip, Vec foot, double reach)
	{
		Vec toFoot = foot.minus(hip);
		return toFoot.length() > reach ? hip.plus(toFoot.unit().times(reach)) : foot;
	}

	/** Whether the leg segment from a to b passes through (or just touches) the big heart. */
	private boolean cutsHeart(Vec a, Vec b, Frame heart, double size, double heartTall)
	{
		for (int k = 0; k <= 6; k++)
		{
			Vec p = a.plus(b.minus(a).times(k / 6.0));
			if (outOfHeart(p, heart, size, heartTall, 16).minus(p).length() > 0.5)
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * If p is inside the big heart (or within margin of its surface), moves it straight out from the
	 * heart's center until it's margin units outside. Otherwise returns p unchanged.
	 */
	private Vec outOfHeart(Vec p, Frame heart, double size, double heartTall, double margin)
	{
		Vec world = p.minus(heart.o);
		// Undo the slump, so the test can be done against the plain heart shape.
		Vec d = undeform(new Vec(world.dot(heart.right), world.dot(heart.upAxis), world.dot(heart.forward)));
		double lx = d.x;
		double lup = d.up;
		double lz = d.z;
		// Heart space: x sideways, y depth, z up (see heartShape).
		double hx = lx / size;
		double hy = lz / size;
		double hz = lup / (size * heartTall);
		double len = Math.sqrt(hx * hx + hy * hy + hz * hz);
		if (len < 1e-6)
		{
			return p;
		}
		double surface = heartRadius(hx / len, hy / len, hz / len, HEART_DEPTH);
		// Distance from the center to p and to the surface, in game units, along this direction.
		double unitToGame = Math.sqrt(Math.pow(hx / len * size, 2) + Math.pow(hy / len * size, 2)
			+ Math.pow(hz / len * size * heartTall, 2));
		double pDist = len * unitToGame;
		double wanted = surface * unitToGame + margin;
		if (pDist >= wanted)
		{
			return p;
		}
		return heart.point(deform(d.times(wanted / pDist)));
	}

	/**
	 * Slumps a point of the big heart (in its local space, centered on the heart: x sideways, up, z depth)
	 * toward a mound: a wide flat base on the ground, sides sloping in, and a rounded flat-ish top, about
	 * three quarters of the heart's height. Every point moves straight toward or away from the heart's
	 * center, so the shape stays smooth. Does nothing when melt is 0.
	 */
	private Vec deform(Vec local)
	{
		if (melt <= 0)
		{
			return local;
		}
		return local.times(slumpScale(local));
	}

	/** Finds the unslumped point that deform() moves to the given point. */
	private Vec undeform(Vec target)
	{
		if (melt <= 0)
		{
			return target;
		}
		// deform only scales along the direction from the center, so the direction is unchanged.
		return target.times(1 / slumpScale(target));
	}

	/** How much deform scales points in this direction from the heart's center. */
	private double slumpScale(Vec dir)
	{
		double len = dir.length();
		if (len < 1e-6)
		{
			return 1;
		}
		Vec d = dir.times(1 / len);
		// Distance from the center to the heart's surface in this direction, in game units.
		double hx = d.x / meltSize;
		double hy = d.z / meltSize;
		double hz = d.up / (meltSize * meltTall);
		double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
		double heartR = heartRadius(hx / hl, hy / hl, hz / hl, HEART_DEPTH) / hl;
		double moundR = moundRadius(d);
		return 1 + melt * (moundR / heartR - 1);
	}

	/** Distance from the heart's center to the mound's surface in a direction, found by halving the search. */
	private double moundRadius(Vec d)
	{
		double lo = 0;
		double hi = 4 * meltSize;
		for (int k = 0; k < 30; k++)
		{
			double mid = (lo + hi) / 2;
			if (insideMound(d.times(mid)))
			{
				lo = mid;
			}
			else
			{
				hi = mid;
			}
		}
		return lo;
	}

	/** The mound the heart slumps into (see the drawing): local space, centered on the heart. */
	private boolean insideMound(Vec p)
	{
		double heartHeight = 2.24 * meltSize * meltTall; // tip to the top of the lobes
		double ground = -meltSize * meltTall; // where the heart's tip touches the ground
		double moundHeight = 0.77 * heartHeight;
		double baseHalfWidth = 0.97 * meltSize; // a little narrower than the heart at its widest
		double y = (p.up - ground) / moundHeight;
		if (y < 0 || y > 1)
		{
			return false;
		}
		// Sides slope in as they rise, then round off into a broad top.
		double halfWidth = baseHalfWidth * (1 - 0.5 * Math.pow(y, 1.6)) * Math.sqrt(1 - Math.pow(y, 6));
		double r2 = p.x * p.x + p.z * p.z;
		return r2 <= halfWidth * halfWidth;
	}

	/** Where the knee goes for a two-part leg of the given lengths, bending toward the bend direction. */
	private static Vec knee(Vec hip, Vec foot, double upper, double lower, Vec bend)
	{
		Vec d = foot.minus(hip);
		double len = Math.max(1, d.length());
		Vec dir = d.times(1 / len);
		double along = (upper * upper - lower * lower + len * len) / (2 * len);
		double out = Math.sqrt(Math.max(0, upper * upper - along * along));
		Vec perp = bend.minus(dir.times(bend.dot(dir))).unit();
		return hip.plus(dir.times(along)).plus(perp.times(out));
	}

	/** Like the heart above, but depth stretches it front to back. */
	private void heart(Frame f, double size, double depth, double tall, int around, int rings, int rgb)
	{
		around(f.o, null, () -> heartShape(f, size, depth, tall, around, rings, rgb));
	}

	private void heartShape(Frame f, double size, double depth, double tall, int around, int rings, int rgb)
	{
		Vec[][] p = new Vec[rings + 1][around];
		for (int i = 0; i <= rings; i++)
		{
			double v = Math.PI * i / rings;
			for (int j = 0; j < around; j++)
			{
				double u = 2 * Math.PI * j / around;
				// Direction in heart space: hx sideways, hy depth, hz up.
				double hx = Math.sin(v) * Math.cos(u);
				double hy = Math.sin(v) * Math.sin(u);
				double hz = Math.cos(v);
				double r = heartRadius(hx, hy, hz, depth);
				Vec local = new Vec(hx * r * size, hz * r * size * tall, hy * r * size);
				p[i][j] = f.point(drawingBigHeart ? deform(local) : local);
			}
		}
		grid(p, around, rings, true, rgb);
	}

	private static double heartF(double x, double y, double z)
	{
		double a = x * x + 2.25 * y * y + z * z - 1;
		return a * a * a - x * x * z * z * z - 0.1125 * y * y * z * z * z;
	}

	private static double heartRadius(double dx, double dy, double dz)
	{
		return heartRadius(dx, dy, dz, 1);
	}

	/** Distance from the heart's center to its surface along a direction, with the depth stretched. */
	private static double heartRadius(double dx, double dy, double dz, double depth)
	{
		double lo = 0;
		double hi = 2;
		for (int k = 0; k < 40; k++)
		{
			double mid = (lo + hi) / 2;
			if (heartF(dx * mid, dy * mid / depth, dz * mid) < 0)
			{
				lo = mid;
			}
			else
			{
				hi = mid;
			}
		}
		return lo;
	}

	/** Highest (dir = 1) or lowest (dir = -1) point of the unit heart. */
	private static double heartExtent(int dir)
	{
		return dir * heartRadius(0, 0, dir);
	}
}
