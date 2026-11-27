package com.kephricuteness;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class KephriCutenessPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(KephriCutenessPlugin.class);
		RuneLite.main(args);
	}
}
