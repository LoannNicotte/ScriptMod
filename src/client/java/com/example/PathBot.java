package com.example;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public class PathBot {

    // Configuration
    private static final double TOLERANCE = 1.0; 
    private static final List<Vec3> waypoints = new ArrayList<>();
    
    private static boolean active = false;
    private static int currentIndex = 0;
    
    // Nouveaux paramètres pour les boucles
    private static int toursRestants = 0;
    private static boolean bouclInfini = false;

    public static void init() {
        // 1. Écoute du Chat (Commandes)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (message.startsWith(".path ")) {
                handleCommand(message);
                return false; // Bloque l'envoi au serveur (reste local)
            }
            return true;
        });

        // 2. Boucle de mouvement (Tick)
        ClientTickEvents.END_CLIENT_TICK.register(client -> onTick(client));
    }

    private static void handleCommand(String message) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        String[] args = message.split(" ");
        if (args.length < 2) return;

        String action = args[1].toLowerCase();

        switch (action) {
            case "add":
                Vec3 pos = client.player.position();
                waypoints.add(pos);
                client.player.displayClientMessage(Component.literal("§a[Bot] Point ajouté (" + waypoints.size() + "): " + 
                    String.format("%.1f, %.1f", pos.x, pos.z)), false);
                break;

            case "clear":
                waypoints.clear();
                currentIndex = 0;
                active = false;
                client.player.displayClientMessage(Component.literal("§c[Bot] Liste effacée."), false);
                break;

            case "start":
                if (waypoints.isEmpty()) {
                    client.player.displayClientMessage(Component.literal("§c[Bot] Aucun point !"), false);
                } else {
                    // Gestion du nombre de tours
                    int tours = 1; // Par défaut 1 seule fois
                    if (args.length >= 3) {
                        try {
                            tours = Integer.parseInt(args[2]);
                        } catch (NumberFormatException e) {
                            client.player.displayClientMessage(Component.literal("§c[Bot] Nombre invalide, par défaut 1."), false);
                        }
                    }

                    if (tours == -1) {
                        bouclInfini = true;
                        client.player.displayClientMessage(Component.literal("§a[Bot] Démarrage : BOUCLE INFINIE"), false);
                    } else {
                        bouclInfini = false;
                        toursRestants = tours;
                        client.player.displayClientMessage(Component.literal("§a[Bot] Démarrage : " + tours + " tour(s) prévu(s)."), false);
                    }

                    active = true;
                    currentIndex = 0;
                }
                break;

            case "stop":
                active = false;
                client.options.keyUp.setDown(false); 
                client.player.displayClientMessage(Component.literal("§6[Bot] Arrêt forcé."), false);
                break;
                
            case "list":
                client.player.displayClientMessage(Component.literal("§e[Bot] " + waypoints.size() + " points en mémoire."), false);
                break;
        }
    }

    private static void onTick(Minecraft client) {
        if (!active || client.player == null) return;

        // --- GESTION DE LA FIN DE LISTE ---
        if (currentIndex >= waypoints.size()) {
            // On a fini un passage complet
            
            if (!bouclInfini) {
                toursRestants--; // On enlève 1 au compteur
            }

            if (!bouclInfini && toursRestants <= 0) {
                // C'est vraiment fini
                client.player.displayClientMessage(Component.literal("§a[Bot] Terminé !"), true);
                active = false;
                client.options.keyUp.setDown(false);
                currentIndex = 0;
                return;
            } else {
                // On recommence
                currentIndex = 0;
                String msg = bouclInfini ? "Boucle infinie..." : ("Encore " + toursRestants + " tours.");
                client.player.displayClientMessage(Component.literal("§e[Bot] Tour terminé. " + msg), true);
            }
        }

        Vec3 target = waypoints.get(currentIndex);
        Vec3 playerPos = client.player.position();

        // Calcul distance (X et Z uniquement)
        double dx = target.x - playerPos.x;
        double dz = target.z - playerPos.z;
        double distSq = dx * dx + dz * dz;

        // Vérification si arrivé
        if (distSq < TOLERANCE * TOLERANCE) {
            currentIndex++;
            return;
        }

        // --- MOUVEMENT ---
        double angle = Math.toDegrees(Math.atan2(dz, dx)) - 90;
        client.player.setYRot((float) angle);
        client.options.keyUp.setDown(true);
    }
}