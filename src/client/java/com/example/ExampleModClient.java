package com.example;

import net.fabricmc.api.ClientModInitializer;

public class ExampleModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// On initialise notre bot au démarrage du client
		PathBot.init();
		
		System.out.println("PathBot initialisé avec succès !");
	}
}