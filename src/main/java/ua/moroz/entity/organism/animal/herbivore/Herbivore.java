package ua.moroz.entity.organism.animal.herbivore;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.organism.Omnivorous;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;
import ua.moroz.entity.organism.plant.Plant;


import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;


public abstract class Herbivore extends Animal {
    protected int getChanceReproduce() {
        return 50;
    }

    protected boolean isFoodHas(Area area) {
        return area.getPlants().stream().filter(plant -> !plant.isDead()).count() > 1;
    }

    public void eat(Area area) {
        if (isDead()) {
            return;
        }

        while (getSaturation() < 100 && isSearchedFood(area)) {
            Organism randomFreeElement = getRandomFreeElement(area);

            // No unlocked live clover available right now — stop trying this turn.
            if (randomFreeElement == null) {
                break;
            }

            double weightPlant = randomFreeElement.getWeight();

            if (!randomFreeElement.isDead()) {

                if (weightPlant > getAmountFoodToFillUp()) {
                    // One clover has enough weight to fill the rabbit completely.
                    randomFreeElement.setWeight(weightPlant - getAmountFoodToFillUp());
                    setSaturation(100);
                    randomFreeElement.getLock().unlock();

                } else if (weightPlant > 0) {
                    // Clover only partially satisfies hunger — consume what's left.
                    double remaining = getAmountFoodToFillUp() - getProcessFoodToFillUp();
                    double difference = weightPlant - remaining;

                    if (difference > 0) {
                        setProcessFoodToFillUp(getProcessFoodToFillUp() + remaining);
                        randomFreeElement.setWeight(difference);
                    } else {
                        setProcessFoodToFillUp(getProcessFoodToFillUp() + weightPlant);
                        randomFreeElement.setWeight(0);
                        randomFreeElement.setDead(true);
                    }

                    // Use >= instead of == to avoid floating-point precision issues.
                    if (getProcessFoodToFillUp() >= getAmountFoodToFillUp()) {
                        setSaturation(100);
                        setProcessFoodToFillUp(0);
                    }

                    randomFreeElement.getLock().unlock();

                } else {
                    // Weight is 0 — mark as dead and try next clover on the next iteration.
                    randomFreeElement.setDead(true);
                    randomFreeElement.getLock().unlock();
                }
            } else {
                randomFreeElement.getLock().unlock();
            }
        }
    }

    public boolean isSearchedFood(Area area) {
        int countHerbivore = area.getAnimalsByType(this.getClass()).size();
        int countPlants = area.getPlants().size();

        if (countPlants < countHerbivore) {
            return true;
        } else {
            int i = ThreadLocalRandom.current().nextInt(25, 100);
            return i > 50;
        }
    }

    public  Organism getRandomFreeElement(Area area) {
        Set<? extends Plant> plants = area.getPlants();
        List<? extends Organism> list = new ArrayList<>(plants);

        if (this instanceof Omnivorous && plants.isEmpty()) {
            Map<Class<? extends Organism>, Integer> preyToChanceMap = area.getOrganismPrototypeFactory().getProbabilities().get(this.getClass());
            Set<Class<? extends Organism>> preyClasses = preyToChanceMap.keySet();

            Set<Animal> allAnimals = area.getAllAnimals();

            if (allAnimals == null || allAnimals.isEmpty()) return null;

            list = allAnimals.stream()
                    .filter(animal -> preyClasses.contains(animal.getClass()))
                    .filter(animal -> !animal.isDead())   // skip already-dead prey — prevents infinite loop
                    .collect(Collectors.toList());
        } else {
            if (plants.isEmpty()) {
                return null;
            }
        }

        return getRamdomElement(list);
    }
}
