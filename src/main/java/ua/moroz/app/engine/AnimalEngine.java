package ua.moroz.app.engine;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;

import java.util.*;

public class AnimalEngine {
    private final Island island;

    public AnimalEngine(Island island) {
        this.island = island;
    }

    public void cleanDeadAnimals() {
        for (Area[] areaLine : island.getAreas()) {
            for (Area currentArea : areaLine) {
                currentArea.getOrganisms().forEach((type, set) -> {
                    if (Animal.class.isAssignableFrom(type)) {
                        set.removeIf(Organism::isDead);
                    }
                });
            }
        }
    }
}
