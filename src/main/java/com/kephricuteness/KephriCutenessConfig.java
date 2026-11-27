package com.kephricuteness;

import java.awt.Color;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(KephriCutenessConfig.GROUP)
public interface KephriCutenessConfig extends Config
{
	String GROUP = "kephricuteness";

	enum Theme
	{
		GOLDEN_SAND(new Color(230, 190, 90)),
		SNOW(new Color(235, 240, 250)),
		SLIME(new Color(90, 220, 70)),
		LAVA(new Color(240, 80, 20)),
		AMETHYST(new Color(160, 90, 220)),
		CUSTOM(null);

		final Color color;

		Theme(Color color)
		{
			this.color = color;
		}
	}

	enum WallStyle
	{
		// Model IDs come from the object definitions in the game cache.
		ROCKFALL("Rockfall (Motherlode Mine)", 779),
		BOULDERS("Boulders", 15626),
		ICE_BOULDER("Ice covered boulder", 4956),
		CRYSTAL("Crystal outcrop", 4889),
		STALAGMITE("Stalagmite", 694),
		RECOLOR("Recolored dung (theme color)", -1);

		final String label;
		final int modelId;
		WallStyle(String label, int modelId)
		{
			this.label = label;
			this.modelId = modelId;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum FliesStyle
	{
		RECOLOR("Recolored"),
		ORIGINAL("Original");

		final String label;

		FliesStyle(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum FlySound
	{
		FAIRY("Fairy", SoundEffectID._100_FAIRY_APPEAR),
		ORIGINAL("Original", -1);

		final String label;
		final int soundId;

		FlySound(String label, int soundId)
		{
			this.label = label;
			this.soundId = soundId;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum FireballStyle
	{
		HEART("Heart"),
		ORIGINAL("Original");

		final String label;

		FireballStyle(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum SplatStyle
	{
		HIDE,
		RECOLOR,
		ORIGINAL
	}

	enum Icon
	{
		SCARAB_EGG("Scarab egg", ItemID.TOA_SCARAB_EGG),
		HEART_CRYSTAL("Heart crystal", ItemID.HEARTCRYSTAL),
		ORIGINAL("Original", -1);

		final String label;
		final int sourceItemId;

		Icon(String label, int sourceItemId)
		{
			this.label = label;
			this.sourceItemId = sourceItemId;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum ViewerAnimation
	{
		ALL("All, one after another", -1),
		IDLE("Idle", AnimationID.NPC_KEPHRI_IDLE),
		WALK("Walk", AnimationID.NPC_KEPHRI_WALK01),
		TURN_LEFT("Turn left", AnimationID.NPC_KEPHRI_TURN_LEFT),
		TURN_RIGHT("Turn right", AnimationID.NPC_KEPHRI_TURN_RIGHT),
		RANGED("Ranged attack", AnimationID.NPC_KEPHRI_ATTACK_RANGED),
		RANGED_RADIAL("Ranged radial attack", AnimationID.NPC_KEPHRI_ATTACK_RANGED_RADIAL),
		MAGIC_RADIAL("Magic radial attack", AnimationID.NPC_KEPHRI_ATTACK_MAGIC_RADIAL),
		EGG_SPECIAL("Egg special", AnimationID.NPC_KEPHRI_ATTACK_SPECIAL_EGGS),
		STUNNED("Stunned", AnimationID.NPC_KEPHRI_STUNNED),
		STUNNED_IDLE("Stunned (idle)", AnimationID.NPC_KEPHRI_STUNNED_IDLE),
		STUNNED_WAKEUP("Stunned (waking up)", AnimationID.NPC_KEPHRI_STUNNED_WAKEUP),
		DEATH("Death", AnimationID.NPC_KEPHRI_DEATH),
		DEAD("Dead", AnimationID.NPC_KEPHRI_DEAD);

		final String label;
		final int animationId;

		ViewerAnimation(String label, int animationId)
		{
			this.label = label;
			this.animationId = animationId;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigSection(name = "Fight", description = "How the dung looks during the fight", position = 0)
	String fightSection = "fight";

	@ConfigSection(name = "Loot", description = "The Scarab dung item", position = 1)
	String lootSection = "loot";

	@ConfigSection(name = "Debug", description = "Finding IDs", position = 2, closedByDefault = true)
	String debugSection = "debug";

	@ConfigItem(keyName = "theme", name = "Projectile color", description = "Color of the flying dungballs, splashes and warning flies", position = 0, section = fightSection)
	default Theme theme()
	{
		return Theme.GOLDEN_SAND;
	}

	@ConfigItem(keyName = "customColor", name = "Custom color", description = "Used when Projectile color is Custom", position = 1, section = fightSection)
	default Color customColor()
	{
		return new Color(255, 140, 200);
	}

	@ConfigItem(keyName = "keepShading", name = "Keep shading", description = "Keep the original light/dark shading so recolored models still look 3D", position = 2, section = fightSection)
	default boolean keepShading()
	{
		return true;
	}

	@ConfigItem(keyName = "wallStyle", name = "Dung wall", description = "What the dung wall on the ground looks like", position = 3, section = fightSection)
	default WallStyle wallStyle()
	{
		return WallStyle.ROCKFALL;
	}

	@ConfigItem(keyName = "fliesStyle", name = "Warning flies", description = "The flies that buzz around a player before Kephri's dung attack", position = 4, section = fightSection)
	default FliesStyle fliesStyle()
	{
		return FliesStyle.RECOLOR;
	}

	@ConfigItem(keyName = "fireballStyle", name = "Fireballs", description = "What Kephri's fireballs look like. They follow exactly the same path and timing, and the landing shadow is unchanged.", position = 14, section = fightSection)
	default FireballStyle fireballStyle()
	{
		return FireballStyle.HEART;
	}

	@ConfigItem(keyName = "restyleKephri", name = "Restyle Kephri", description = "Recolor Kephri's dung ball and the flies on her", position = 12, section = fightSection)
	default boolean restyleKephri()
	{
		return true;
	}

	@ConfigItem(keyName = "loveBug", name = "Love Bug", description = "Replace Kephri with the Love Bug, a ladybug on a giant heart that copies all of her moves. She stays clickable exactly as before. Needs the GPU plugin (or 117 HD).", position = 16, section = fightSection)
	default boolean loveBug()
	{
		return false;
	}

	@ConfigItem(keyName = "ladybugScarabs", name = "Ladybug scarabs", description = "Replace the Soldier, Spitting, Arcane and Agile scarabs and the exploding scarabs with ladybugs. Each kind keeps its own color and hat (Soldier: red with a helmet, Spitting: green with a bow, Arcane: purple with a wizard hat) so you can still tell them apart. Needs the GPU plugin (or 117 HD).", position = 17, section = fightSection)
	default boolean ladybugScarabs()
	{
		return false;
	}

	@ConfigItem(keyName = "blendBallBones", name = "Blend bones on ball", description = "Color the pale bones on Kephri's ball to match the ball", position = 15, section = fightSection)
	default boolean blendBallBones()
	{
		return true;
	}

	@ConfigItem(keyName = "kephriBallColor", name = "Kephri ball color", description = "Color of the ball Kephri rolls", position = 13, section = fightSection)
	default Color kephriBallColor()
	{
		return new Color(255, 140, 200);
	}

	@ConfigItem(keyName = "flySound", name = "Fly sound", description = "Sound played instead of the fly buzz. Picking one plays it so you can hear it.", position = 5, section = fightSection)
	default FlySound flySound()
	{
		return FlySound.FAIRY;
	}

	@ConfigItem(keyName = "splatStyle", name = "Floor splats", description = "The little dung splats on the floor", position = 6, section = fightSection)
	default SplatStyle splatStyle()
	{
		return SplatStyle.HIDE;
	}

	@ConfigItem(keyName = "explodeEggColor", name = "Egg color", description = "Color of the eggs that explode after landing", position = 7, section = fightSection)
	default Color explodeEggColor()
	{
		return new Color(255, 140, 200);
	}

	@ConfigItem(keyName = "eggName", name = "Egg name", description = "What the eggs are called in right-click menus. Leave empty to keep \"Egg\".", position = 9, section = fightSection)
	default String eggName()
	{
		return "Love bomb";
	}

	@ConfigItem(keyName = "swarmColor", name = "Swarm color", description = "Color of the scarab swarms that heal Kephri's shield", position = 10, section = fightSection)
	default Color swarmColor()
	{
		return new Color(255, 140, 200);
	}

	@ConfigItem(keyName = "swarmName", name = "Swarm name", description = "What the scarab swarms are called in right-click menus. Leave empty to keep \"Scarab Swarm\".", position = 11, section = fightSection)
	default String swarmName()
	{
		return "Love Swarm";
	}

	@ConfigItem(keyName = "hatchEggColor", name = "Hatching egg color", description = "Color of the darker eggs that hatch agile scarabs. Keep it darker than Egg color so you can tell them apart.", position = 8, section = fightSection)
	default Color hatchEggColor()
	{
		return new Color(165, 45, 110);
	}

	@ConfigItem(keyName = "itemName", name = "Item name", description = "What Scarab dung is called. Leave empty to keep the original name. With Love Bug on, Scarab heart shows as Love Bug heart.", position = 0, section = lootSection)
	default String itemName()
	{
		return "Scarab heart";
	}

	@ConfigItem(keyName = "icon", name = "Item icon", description = "The model used for the Scarab dung icon", position = 1, section = lootSection)
	default Icon icon()
	{
		return Icon.HEART_CRYSTAL;
	}

	@ConfigItem(keyName = "iconColor", name = "Icon color", description = "Tint for the item icon", position = 2, section = lootSection)
	default Color iconColor()
	{
		return new Color(255, 160, 210);
	}

	@ConfigItem(keyName = "flySoundIds", name = "Extra fly sound IDs", description = "Extra comma-separated sound IDs to treat as the fly buzz (the known ones are built in)", position = 0, section = debugSection)
	default String flySoundIds()
	{
		return "";
	}

	@ConfigItem(keyName = "testSoundId", name = "Play sound ID", description = "Type a sound ID to hear it in game", position = 4, section = debugSection)
	default String testSoundId()
	{
		return "";
	}

	@ConfigItem(keyName = "extraObjectIds", name = "Extra object IDs", description = "Comma-separated object IDs to recolor too", position = 1, section = debugSection)
	default String extraObjectIds()
	{
		return "";
	}

	@ConfigItem(keyName = "extraSpotanimIds", name = "Extra graphic IDs", description = "Comma-separated projectile/graphic IDs to recolor too", position = 2, section = debugSection)
	default String extraSpotanimIds()
	{
		return "";
	}

	@ConfigItem(keyName = "animViewer", name = "Kephri animation viewer", description = "Show a copy of Kephri next to you playing her animations, so you can study them anywhere. Only you can see it.", position = 5, section = debugSection)
	default boolean animViewer()
	{
		return false;
	}

	@ConfigItem(keyName = "animViewerAnimation", name = "Viewer animation", description = "Which of Kephri's animations the viewer plays", position = 6, section = debugSection)
	default ViewerAnimation animViewerAnimation()
	{
		return ViewerAnimation.ALL;
	}

	@ConfigItem(keyName = "animViewerSeconds", name = "Viewer seconds each", description = "When playing all of them, how long to show each animation", position = 7, section = debugSection)
	default int animViewerSeconds()
	{
		return 6;
	}

	@ConfigItem(keyName = "animViewerLoveBug", name = "Viewer Love Bug", description = "Also show the Love Bug beside the viewer's Kephri, doing the matching move in time with her", position = 8, section = debugSection)
	default boolean animViewerLoveBug()
	{
		return true;
	}

	@ConfigItem(keyName = "logIds", name = "Log IDs", description = "Print IDs of objects, graphics and sounds during the fight to the chatbox", position = 3, section = debugSection)
	default boolean logIds()
	{
		return false;
	}
}
