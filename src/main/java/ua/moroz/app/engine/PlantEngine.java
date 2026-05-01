package ua.moroz.app.engine;

import ua.moroz.app.factory.OrganismPrototypeFactory;
import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.plant.grass.Clover;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PlantEngine {
    private final Island island;
    private final OrganismPrototypeFactory organismPrototypeFactory;

    public PlantEngine(Island island, OrganismPrototypeFactory organismPrototypeFactory) {
        this.island = island;
        this.organismPrototypeFactory = organismPrototypeFactory;
    }

    public void cleanDeadPlants() {
        for (Area[] area : island.getAreas()) {
            for (Area currentArea : area) {
                currentArea.getPlants().forEach(plant -> {
                    if (plant.isDead()) {
                        currentArea.getOrganisms().get(plant.getClass()).remove(plant);
                    }
                });
            }
        }
    }

    @SuppressWarnings("unchecked")
    public void growPlants() {
        for (Area[] areaLine : island.getAreas()) {
            for (Area area : areaLine) {
                // Use computeIfAbsent with a thread-safe set so that if Clover.class
                // was never added (random gave 0 initially), we can still grow plants.
                Set<Clover> clovers = (Set<Clover>) area.getOrganisms()
                        .computeIfAbsent(Clover.class, k -> ConcurrentHashMap.newKeySet());

                Integer maxCount = area.getTypeOrganismToMaxCountInArea().get(Clover.class);

                if (maxCount != null) {
                    processReproduction(clovers, Clover.class, maxCount);
                }
            }
        }
    }

    private <T extends Organism> void processReproduction(Set<T> plants, Class<T> clazz, int maxCount) {
        if (plants == null) return;
        int size = plants.size();
        if (size < maxCount) {
            // Grow by 10% of current size, but always at least 1 so the population can recover from 0
            int toAdd = Math.max(1, size / 10);
            for (int i = 0; i < toAdd; i++) {
                plants.add(organismPrototypeFactory.create(clazz));
                if (plants.size() >= maxCount) break;
            }
        }
    }
}
