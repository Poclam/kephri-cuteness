package com.kephricuteness;

import java.awt.Color;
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
		LOVE_BUG("Love Bug", new Color(255, 140, 200)),
		GOLDEN_SAND("Golden sand", new Color(230, 190, 90)),
		SNOW("Snow", new Color(235, 240, 250)),
		SLIME("Slime", new Color(90, 220, 70)),
		LAVA("Lava", new Color(240, 80, 20)),
		AMETHYST("Amethyst", new Color(160, 90, 220)),
		CUSTOM("Custom", null);

		final String label;
		final Color color;

		Theme(String label, Color color)
		{
			this.label = label;
			this.color = color;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum WallStyle
	{
		// Model IDs come from the object definitions in the game cache.
		ROCKFALL("Rockfall", 779),
		BOULDERS("Boulders", 15626),
		ICE_BOULDER("Ice covered boulder", 4956),
		CRYSTAL("Crystal outcrop", 4889),
		STALAGMITE("Stalagmite", 694),
		RECOLOR("Original (Recolored)", -1);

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

	@ConfigSection(name = "Love Bug", description = "Replace Kephri and her scarabs with ladybugs", position = 0)
	String loveBugSection = "loveBug";

	@ConfigSection(name = "Fight", description = "How the rest of the fight looks", position = 1)
	String fightSection = "fight";

	@ConfigSection(name = "Loot", description = "The Scarab dung item", position = 2)
	String lootSection = "loot";

	@ConfigSection(name = "Custom Overrides", description = "Your own names for things this plugin renames", position = 3, closedByDefault = true)
	String overridesSection = "overrides";

	// ---- Love Bug ----

	@ConfigItem(keyName = "loveBug", name = "Love Bug", description = "Replace Kephri with the Love Bug, a ladybug on a giant heart that copies all of her moves. She stays clickable exactly as before. Needs the GPU plugin (or 117 HD).", position = 0, section = loveBugSection)
	default boolean loveBug()
	{
		return true;
	}

	@ConfigItem(keyName = "ladybugScarabs", name = "Ladybug scarabs", description = "Replace the Soldier, Spitting, Arcane and Agile scarabs, the exploding scarabs and the scarabs in the Path of Scabaras puzzle room with ladybugs. Each kind keeps its own color and hat (Soldier: red with a helmet, Spitting: green with a bow, Arcane: purple with a wizard hat) so you can still tell them apart. Needs the GPU plugin (or 117 HD).", position = 1, section = loveBugSection)
	default boolean ladybugScarabs()
	{
		return true;
	}

	// ---- Fight ----

	@ConfigItem(keyName = "theme", name = "Color", description = "Main color for the flying dungballs, eggs, Kephri's ball and the warning flies", position = 0, section = fightSection)
	default Theme theme()
	{
		return Theme.LOVE_BUG;
	}

	@ConfigItem(keyName = "customColor", name = "Custom color", description = "Used when Color is Custom. Hatching eggs use a darker shade of it.", position = 1, section = fightSection)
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

	@ConfigItem(keyName = "swarmColor", name = "Swarm color", description = "Color of the scarab swarms that heal Kephri's shield", position = 7, section = fightSection)
	default Color swarmColor()
	{
		return new Color(255, 140, 200);
	}

	@ConfigItem(keyName = "restyleKephri", name = "Restyle Kephri", description = "Recolor Kephri's dung ball (to the main color) and the flies on her, when the Love Bug is off", position = 8, section = fightSection)
	default boolean restyleKephri()
	{
		return true;
	}

	@ConfigItem(keyName = "blendBallBones", name = "Blend bones on ball", description = "Color the pale bones on Kephri's ball to match the ball", position = 9, section = fightSection)
	default boolean blendBallBones()
	{
		return true;
	}

	@ConfigItem(keyName = "fireballStyle", name = "Fireballs", description = "What Kephri's fireballs look like. They follow exactly the same path and timing, and the landing shadow is unchanged.", position = 10, section = fightSection)
	default FireballStyle fireballStyle()
	{
		return FireballStyle.HEART;
	}

	// ---- Loot ----

	@ConfigItem(keyName = "icon", name = "Item icon", description = "The model used for the Scarab dung icon", position = 0, section = lootSection)
	default Icon icon()
	{
		return Icon.HEART_CRYSTAL;
	}

	@ConfigItem(keyName = "iconColor", name = "Icon color", description = "Tint for the item icon", position = 1, section = lootSection)
	default Color iconColor()
	{
		return new Color(255, 160, 210);
	}

	// ---- Custom Overrides ----

	@ConfigItem(keyName = "bossName", name = "Love Bug name", description = "What Kephri is called in menus while the Love Bug is on. Leave empty to keep \"Kephri\".", position = 0, section = overridesSection)
	default String bossName()
	{
		return "Love Bug";
	}

	@ConfigItem(keyName = "scarabName", name = "Scarab word", description = "Replaces the word \"Scarab\" in the scarabs' names while Ladybug scarabs is on. Leave empty to keep \"Scarab\".", position = 1, section = overridesSection)
	default String scarabName()
	{
		return "Ladybug";
	}

	@ConfigItem(keyName = "eggName", name = "Egg name", description = "What the eggs are called in right-click menus. Leave empty to keep \"Egg\".", position = 2, section = overridesSection)
	default String eggName()
	{
		return "Love bomb";
	}

	@ConfigItem(keyName = "swarmName", name = "Swarm name", description = "What the scarab swarms are called in right-click menus. Leave empty to keep \"Scarab Swarm\".", position = 3, section = overridesSection)
	default String swarmName()
	{
		return "Love Swarm";
	}

	@ConfigItem(keyName = "itemName", name = "Item name", description = "What Scarab dung is called, in your inventory and in drop messages. Leave empty to keep the original name. With Love Bug on, \"Scarab heart\" shows as \"Love Bug heart\".", position = 4, section = overridesSection)
	default String itemName()
	{
		return "Scarab heart";
	}
}
