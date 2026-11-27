package com.kephricuteness.lovebug;

import net.runelite.api.gameval.AnimationID;

/**
 * Moves for the little ladybugs that stand in for Kephri's scarabs, one for each of the scarabs'
 * own animations. Each turns a time from 0 to 1 into a pose.
 */
public enum ScarabBugAnimation
{
	IDLE(true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				double a = 2 * Math.PI * t;
				p.rise = 6 * Math.sin(2 * a);
				p.antennaWiggle = 0.7 * Math.sin(2 * a);
				p.nod = 0.05 * Math.sin(a);
			}
		},
	WALK(true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				double a = 4 * Math.PI * t;
				p.legPhase = a;
				p.legLift = 30;
				p.rise = 6 * Math.abs(Math.sin(a));
				p.roll = 0.05 * Math.sin(a);
				p.antennaWiggle = 0.6 * Math.sin(a + 1);
			}
		},
	/** Melee: rear back, then lunge forward and headbutt. */
	ATTACK(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				double back = Math.sin(Math.PI * clamp01(t / 0.45));
				double lunge = Math.sin(Math.PI * clamp01((t - 0.4) / 0.35));
				p.pitch = -0.3 * back + 0.35 * lunge;
				p.nod = -0.2 * back + 0.4 * lunge;
				p.shiftZ = -25 * back + 60 * lunge;
				p.rise = 25 * back - 15 * lunge;
				p.antennaWiggle = back - lunge;
			}
		},
	/** Ranged: rear up with the shell cracked open, then spit forward. */
	SPIT(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				double up = Math.sin(Math.PI * clamp01(t / 0.5));
				double spit = Math.sin(Math.PI * clamp01((t - 0.45) / 0.25));
				p.pitch = -0.35 * up + 0.2 * spit;
				p.nod = -0.3 * up + 0.45 * spit;
				p.rise = 35 * up;
				p.shellSpread = 0.5 * up;
				p.shellLift = 0.25 * up;
				p.antennaWiggle = up - spit;
			}
		},
	/** Popping up out of the ground. */
	SPAWN(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				double up = ease(clamp01(t / 0.7));
				double hop = Math.sin(Math.PI * clamp01((t - 0.55) / 0.3));
				p.rise = -260 * (1 - up) + 30 * hop;
				p.legsFree = 1 - up;
				p.antennaWiggle = Math.sin(8 * Math.PI * t) * (1 - up);
			}
		},
	/**
	 * Like the real scarabs: it lifts up into the air with its wings buzzing, the shell bursts open at
	 * the top, then it shoots up out of sight (the real one bursts into a puff there and is gone).
	 */
	DEATH(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				dieUpward(p, t, 0);
			}
		},
	/** Hovering in the air, shell held open and wings buzzing. */
	FLY(true)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, 1);
			}
		},
	/** Flying attack: hover, then dip forward at the target. */
	FLY_ATTACK(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, 1);
				double dip = Math.sin(Math.PI * clamp01((t - 0.3) / 0.4));
				p.pitch = 0.4 * dip;
				p.nod = 0.35 * dip;
				p.shiftZ = 50 * dip;
				p.rise -= 30 * dip;
			}
		},
	TAKEOFF(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, ease(clamp01(t)));
			}
		},
	LANDING(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, 1 - ease(clamp01(t)));
			}
		},
	/**
	 * Already flying: same as the ground death, but it starts from a hover.
	 */
	FLY_DEATH(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				dieUpward(p, t, 1);
			}
		},
	/** Teleporting away: shoots straight up out of sight. */
	FLY_AWAY(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, 1);
				double up = clamp01(t / 0.8);
				p.rise += 1400 * up * up;
				p.pitch = -0.4 * Math.min(1, up * 3);
			}
		},
	/** Arriving after a teleport: drops down from high up into a hover. */
	FLY_IN(false)
		{
			@Override
			void pose(LoveBugMesh.Pose p, double t)
			{
				flying(p, t, 1);
				double down = 1 - ease(clamp01(t / 0.7));
				p.rise += 1400 * down * down;
			}
		};

	/** How high above its normal standing height a flying ladybug hovers. */
	private static final double HOVER = 130;

	public final boolean loops;

	ScarabBugAnimation(boolean loops)
	{
		this.loops = loops;
	}

	/** The pose at time t, from 0 (start) to 1 (end). */
	public LoveBugMesh.Pose at(double t)
	{
		LoveBugMesh.Pose p = new LoveBugMesh.Pose();
		pose(p, t);
		return p;
	}

	abstract void pose(LoveBugMesh.Pose p, double t);

	/** The ladybug move that stands in for one of the scarabs' animations. */
	public static ScarabBugAnimation forScarab(int animationId)
	{
		switch (animationId)
		{
			case AnimationID.NPC_SCARAB_WALK:
			case AnimationID.NPC_SCARAB_WALK_BACKWARDS:
				return WALK;
			case AnimationID.NPC_SCARAB_ATTACK:
				return ATTACK;
			case AnimationID.NPC_SCARAB_RANGED_ATTACK:
				return SPIT;
			case AnimationID.NPC_SCARAB_SPAWN:
				return SPAWN;
			case AnimationID.NPC_SCARAB_DEATH:
				return DEATH;
			case AnimationID.NPC_SCARAB_FLYING_TAKEOFF:
				return TAKEOFF;
			case AnimationID.NPC_SCARAB_FLYING_IDLE:
			case AnimationID.NPC_SCARAB_FLYING_IDLE02:
			case AnimationID.NPC_SCARAB_FLYING_EXPLODE01:
				return FLY;
			case AnimationID.NPC_SCARAB_FLYING_SPAWN:
				return FLY_IN;
			case AnimationID.NPC_SCARAB_FLYING_ATTACK:
				return FLY_ATTACK;
			case AnimationID.NPC_SCARAB_FLYING_LANDING:
				return LANDING;
			case AnimationID.NPC_SCARAB_FLYING_DEATH:
			case AnimationID.NPC_SCARAB_FLYING_DEATH02:
			case AnimationID.NPC_SCARAB_FLYING_DEATH03:
				return FLY_DEATH;
			default:
				return IDLE;
		}
	}

	/** Dying: rises (from the ground, or from a hover if startAir is 1), bursts the shell open, and is gone. */
	private static void dieUpward(LoveBugMesh.Pose p, double t, double startAir)
	{
		double rise = ease(clamp01(t / 0.5));
		double burst = ease(clamp01((t - 0.45) / 0.15));
		double gone = clamp01((t - 0.6) / 0.35);
		flying(p, t, Math.max(startAir, Math.min(1, rise * 2)));
		p.rise += 140 * rise + 1500 * gone * gone;
		p.shellSpread += 1.0 * burst;
		p.shellLift += 0.4 * burst;
		p.legsLimp = burst;
		p.droop = burst;
	}

	/** Pose for flying: air = 0 on the ground, 1 fully up. Wings buzz quickly. */
	private static void flying(LoveBugMesh.Pose p, double t, double air)
	{
		double buzz = Math.sin(16 * Math.PI * t);
		p.rise = air * (HOVER + 10 * Math.sin(4 * Math.PI * t));
		p.shellLift = 0.45 * air;
		p.shellSpread = air * (1.35 + 0.08 * buzz);
		p.wingsOut = air * (0.85 + 0.15 * buzz);
		p.legsFree = air;
		p.legScrunch = 0.4 * air;
		p.antennaWiggle = 0.6 * Math.sin(4 * Math.PI * t);
	}

	private static double clamp01(double v)
	{
		return Math.max(0, Math.min(1, v));
	}

	private static double ease(double v)
	{
		return v * v * (3 - 2 * v);
	}
}
