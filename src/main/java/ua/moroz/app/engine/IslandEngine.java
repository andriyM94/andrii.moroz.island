package ua.moroz.app.engine;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class IslandEngine {
    private final Island island;

    public IslandEngine(Island island) {
        this.island = island;
    }

    public AtomicInteger getTotalOrganisms() {
        AtomicInteger animalCount = new AtomicInteger();

        getStat().forEach((organismClass, integer) -> {
            if (Animal.class.isAssignableFrom(organismClass)) {
                animalCount.addAndGet(integer);
            }
        });

        return animalCount;
    }

    public Map<Class<? extends Organism>, Integer> getStat() {
        Map<Class<? extends Organism>, Integer> classIntegerHashMap = new HashMap<>();

        for (Area[] areaLine : island.getAreas()) {
            for (Area area : areaLine) {
                area.getOrganisms().forEach((organismClass, organism) -> {
                    if (classIntegerHashMap.containsKey(organismClass)) {
                        classIntegerHashMap.put(organismClass, organism.size() + classIntegerHashMap.get(organismClass));
                    } else {
                        classIntegerHashMap.put(organismClass, organism.size());
                    }
                });
            }
        }

        return classIntegerHashMap;
    }

    public void fillAllArea() {
        for (Area[] area : island.getAreas()) {
            for (Area curretnArea : area) {
                curretnArea.populate();
            }
        }
    }
}
