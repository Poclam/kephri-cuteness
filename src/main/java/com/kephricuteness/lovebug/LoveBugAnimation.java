package com.kephricuteness.lovebug;

/**
 * The Love Bug's moves, one for each of Kephri's animations.
 * Each one turns a time from 0 to 1 (one play-through) into a pose.
 *
 * They follow what Kephri's own animations do. Her striped fans are the Love Bug's shell halves
 * and wings, and her ball is the heart.
 */
public enum LoveBugAnimation
{
	IDLE("Idle", true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Shell closed; she bobs and sways, and the heart sways under her (never changes size).
				double a = 2 * Math.PI * t;
				p.heartRoll = 0.12 * Math.sin(a);
				p.heartTilt = 0.07 * Math.cos(a);
				p.rise = 18 * Math.sin(2 * a);
				p.roll = -0.1 * Math.sin(a + 0.6);
				p.nod = 0.08 * Math.sin(2 * a + 1);
				p.antennaWiggle = 0.8 * Math.sin(2 * a);
			}
		},
	WALK("Walk", true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri's walk, with the shell closed: steady steps, a gentle bob and the heart rocking a little.
				double a = 4 * Math.PI * t;
				p.legPhase = a;
				p.legLift = 28;
				p.heartBounce = 10 * Math.abs(Math.sin(a));
				p.heartTilt = 0.1 * Math.sin(a / 2);
				p.heartRoll = 0.04 * Math.sin(a);
				p.rise = 8 * Math.abs(Math.sin(a + 0.5));
				p.roll = 0.05 * Math.sin(a);
				p.nod = 0.05 * Math.sin(a + 1);
				p.antennaWiggle = 0.6 * Math.sin(a + 1);
			}
		},
	ATTACK("Fireball attack", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri's ranged attack: the fans sweep out flat to the sides while she rears back,
				// then she lunges forward to throw with a big bounce, and the fans sweep back up.
				// The heart squishes each time it lands.
				double windUp = ease(clamp01(t / 0.4));
				double snap = ease(clamp01((t - 0.4) / 0.12));
				double settle = ease(clamp01((t - 0.6) / 0.4));
				double back = windUp * (1 - snap);
				double forward = snap * (1 - settle);
				double out = Math.sin(Math.PI * clamp01(t / 0.8));
				p.shellLift = 0.5 * out;
				p.shellSpread = 1.6 * out;
				p.wingsOut = out;
				p.rise = 60 * back - 20 * forward;
				p.pitch = -0.3 * back + 0.25 * forward;
				p.nod = -0.3 * back + 0.4 * forward;
				p.heartTilt = -0.2 * back + 0.3 * forward;
				p.heartBounce = 90 * Math.max(0, Math.sin(Math.PI * clamp01((t - 0.42) / 0.3)))
					+ 35 * Math.max(0, Math.sin(Math.PI * clamp01((t - 0.74) / 0.18)));
				p.heartSquash = 0.22 * squish(t, 0.72, 0.08) + 0.12 * squish(t, 0.92, 0.06);
				p.antennaWiggle = back - forward;
			}
		},
	RADIAL("Radial attack", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri's radial attacks: two huge flaps, the fans sweeping from up high, out flat,
				// right down low and back, with the heart slamming down (and squishing) on each downstroke.
				double flap = 0.5 - 0.5 * Math.cos(4 * Math.PI * t); // 0 = up, 1 = down; twice per play
				double env = Math.sin(Math.PI * clamp01(t / 0.95));
				p.shellLift = (0.5 - 0.3 * flap) * env;
				p.shellSpread = (0.6 + 1.7 * flap) * env;
				p.wingsOut = env;
				p.rise = 40 * (1 - flap) * env;
				p.heartBounce = 70 * (1 - flap) * env;
				p.heartSquash = 0.22 * Math.pow(flap, 6) * env;
				p.pitch = 0.15 * flap * env;
				p.roll = 0.1 * Math.sin(4 * Math.PI * t) * env;
				p.antennaWiggle = Math.sin(6 * Math.PI * t) * env;
			}
		},
	EGG_SPECIAL("Egg special", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri: a quick crouch, then she and the heart spring up together with her legs scrunched
				// tight around it and stay up in the air, bobbing, for most of the move. Then they slam back down
				// and the heart squishes flat on impact.
				double crouch = Math.sin(Math.PI * clamp01(t / 0.1));
				double up = ease(clamp01((t - 0.06) / 0.14));
				double fall = clamp01((t - 0.8) / 0.08);
				fall = fall * fall; // speeds up as it falls
				double air = up * (1 - fall);
				double impact = Math.sin(Math.PI * clamp01((t - 0.88) / 0.1));
				p.heartBounce = air * (150 + 20 * Math.sin(6 * Math.PI * t));
				p.heartSquash = 0.3 * impact + 0.12 * crouch;
				p.heartTilt = -0.15 * air + 0.12 * impact;
				p.rise = -35 * crouch - 75 * air - 50 * impact;
				p.shellLift = 0.4 * air;
				p.shellSpread = 0.7 * air;
				p.wingsOut = 0.8 * air;
				p.pitch = -0.1 * air;
				p.nod = 0.25 * crouch - 0.2 * air + 0.3 * impact;
				p.antennaWiggle = Math.sin(10 * Math.PI * t) * air - impact;
				p.droop = 0.5 * impact;
			}
		},
	STUNNED("Stunned", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri: a slow, floaty leap high into the air together with the heart (up for about the
				// first third, coming back down by just past halfway), shell flaring open. When the heart hits
				// the ground its sides droop and it slumps into a mound, and she flops down belly-first onto the top of it, body level, legs spread around it.
				double rising = Math.sin(0.5 * Math.PI * clamp01(t / 0.3));
				double falling = 1 - ease(clamp01((t - 0.3) / 0.28));
				double up = t < 0.3 ? rising : falling;
				double flop = ease(clamp01((t - 0.45) / 0.17));
				double thud = Math.sin(Math.PI * clamp01((t - 0.56) / 0.14));
				p.heartBounce = 200 * up;
				p.shellSpread = 1.3 * up; // shell flares open in the leap, like Kephri's fans, and is closed again by the landing
				p.shellLift = 0.5 * up;
				p.wingsOut = up;
				p.heartMelt = ease(clamp01((t - 0.58) / 0.16));
				p.rise = 70 * up + BELLY_DOWN * flop + 25 * thud; // she bounces up a little off the heart as it squishes
				p.pitch = -0.2 * up + 0.08 * flop;
				p.legsFree = 0.4 * up + 0.7 * flop;
				p.heartSquash = 0.2 * thud;
				p.nod = -0.2 * up + 0.55 * flop;
				p.drape = flop; // body curves down over the heart
				p.legsLimp = flop; // legs go limp, hanging toward the ground
				p.droop = flop;
			}
		},
	STUNNED_IDLE("Stunned (lying down)", true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Lying belly-down on top of the slumped heart, body level, like Kephri. The heart stays exactly as the stun left it;
				// she rocks a little. Her legs stay still (she is stunned).
				double a = 2 * Math.PI * t;
				p.heartMelt = 1;
				p.rise = BELLY_DOWN + 4 * Math.sin(2 * a);
				p.roll = 0.04 * Math.sin(a);
				p.pitch = 0.08;
				p.legsFree = 0.7;
				p.nod = 0.55 + 0.05 * Math.sin(a);
				p.drape = 1;
				p.legsLimp = 1;
				p.droop = 1;
			}
		},
	STUNNED_WAKEUP("Getting up", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Starts exactly where lying down left off, on the slumped heart. She lies still a moment, then pushes herself
				// up with a little hop while the heart puffs back up into its normal shape under her.
				double rise = ease(clamp01((t - 0.35) / 0.3));
				double hop = Math.sin(Math.PI * clamp01((t - 0.45) / 0.25));
				double land = Math.sin(Math.PI * clamp01((t - 0.7) / 0.12));
				p.heartMelt = 1 - rise;
				p.rise = BELLY_DOWN * (1 - rise) + 80 * hop - 25 * land;
				p.pitch = 0.08 * (1 - rise);
				p.legsFree = 0.7 * (1 - rise);
				p.heartBounce = 35 * hop;
				p.shellSpread = 0.8 * hop; // a flare of the shell as she hops back up
				p.shellLift = 0.3 * hop;
				p.wingsOut = hop;
				p.heartSquash = 0.22 * land;
				p.nod = 0.55 * (1 - rise);
				p.drape = 1 - rise;
				p.legsLimp = 1 - rise;
				p.droop = 1 - rise;
			}
		},
	DEATH("Death", false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				// Like Kephri: her shell flares as she and the heart rear up into the air, then they come down.
				// When the heart hits the ground its sides droop and it slumps into a low mound that stays that way,
				// with her lying belly-down on top of it, body level, like Kephri.
				double rear = ease(clamp01(t / 0.2)) * (1 - ease(clamp01((t - 0.35) / 0.2)));
				double fall = ease(clamp01((t - 0.4) / 0.3));
				double thud = Math.sin(Math.PI * clamp01((t - 0.55) / 0.14));
				p.heartBounce = 160 * rear;
				p.shellSpread = 1.2 * rear; // shell flares high as she rears up, closed again when she comes down
				p.shellLift = 0.7 * rear;
				p.wingsOut = rear;
				p.heartMelt = ease(clamp01((t - 0.55) / 0.17));
				p.rise = 80 * rear + BELLY_DOWN * fall + 20 * thud; // a little bounce off the heart as it squishes
				p.heartSquash = 0.2 * thud;
				p.pitch = -0.3 * rear + 0.08 * fall;
				p.legsFree = 0.4 * rear + 0.6 * fall;
				p.legScrunch = 0.5 * fall;
				p.nod = -0.2 * rear + 0.65 * fall;
				p.drape = fall;
				p.legsLimp = fall;
				p.droop = fall;
			}
		};

	/** rise that rests her belly right on top of the (slumped) heart, body level, as Kephri lies when stunned. */
	private static final double BELLY_DOWN = -100;

	public final String label;
	/** Whether it plays over and over (idle, walk) or once (attacks). */
	public final boolean loops;

	LoveBugAnimation(String label, boolean loops)
	{
		this.label = label;
		this.loops = loops;
	}

	/** The Love Bug move that stands in for one of Kephri's animations (idle for anything else). */
	public static LoveBugAnimation forKephri(int animationId)
	{
		switch (animationId)
		{
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_WALK01:
				return WALK;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_ATTACK_RANGED:
				return ATTACK;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_ATTACK_RANGED_RADIAL:
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_ATTACK_MAGIC_RADIAL:
				return RADIAL;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_ATTACK_SPECIAL_EGGS:
				return EGG_SPECIAL;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_STUNNED:
				return STUNNED;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_STUNNED_IDLE:
				return STUNNED_IDLE;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_STUNNED_WAKEUP:
				return STUNNED_WAKEUP;
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_DEATH:
			case net.runelite.api.gameval.AnimationID.NPC_KEPHRI_DEAD:
				return DEATH;
			default:
				return IDLE;
		}
	}

	/** The pose at time t, from 0 (start) to 1 (end). */
	public LoveBugMesh.Pose at(double t)
	{
		LoveBugMesh.Pose p = new LoveBugMesh.Pose();
		pose(p, t);
		return p;
	}

	abstract void pose(LoveBugMesh.Pose p, double t);

	private static double clamp01(double v)
	{
		return Math.max(0, Math.min(1, v));
	}

	/** A quick squish that peaks at time "at" and lasts about "width" either side. */
	private static double squish(double t, double at, double width)
	{
		return Math.max(0, 1 - Math.abs(t - at) / width);
	}

	private static double ease(double v)
	{
		return v * v * (3 - 2 * v);
	}
}
