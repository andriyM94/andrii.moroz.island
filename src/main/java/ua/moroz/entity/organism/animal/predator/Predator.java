package ua.moroz.entity.organism.animal.predator;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public abstract class Predator extends Animal {
    protected int getChanceReproduce() {
        return 50;
    }

    public void eat(Area area) {
        if (isDead()) {
            return;
        }

        Map<Class<? extends Organism>, Integer> preyToChanceMap = area.getOrganismPrototypeFactory().getProbabilities().get(this.getClass());
        Set<Class<? extends Organism>> preyClasses = preyToChanceMap.keySet();

        while (getSaturation() < 100 && isSearchedFood(area)) {
            Set<Animal> allAnimals = area.getAllAnimals();

            Animal randomFreeElement = getRandomFreeElement(allAnimals, preyClasses);

            // No unlocked live animal(prey) available right now — stop trying this turn.
            if (randomFreeElement == null) {
                break;
            }

            double weightPrey = randomFreeElement.getWeight();

            if (!randomFreeElement.isDead()) {

                int currentChance = ThreadLocalRandom.current().nextInt(0, 100);
                int chance = preyToChanceMap.get(randomFreeElement.getClass());

                if (currentChance <= chance) {
                    continue;
                }

                if (weightPrey > getAmountFoodToFillUp()) {
                    // Prey has enough weight to fill the wolf completely.
                    randomFreeElement.setWeight(weightPrey - getAmountFoodToFillUp());
                    setSaturation(100);

                    if (randomFreeElement.getWeight() < randomFreeElement.getMaxWeight() / 2) {
                        randomFreeElement.setDead(true);
                    }
                    // Always release the lock — previously missing in the healthy-prey branch.
                    randomFreeElement.getLock().unlock();

                } else if (weightPrey > 0) {
                    // Clover only partially satisfies hunger — consume what's left.
                    double remaining = getAmountFoodToFillUp() - getProcessFoodToFillUp();
                    double difference = weightPrey - remaining;

                    if (difference > 0) {
                        setProcessFoodToFillUp(getAmountFoodToFillUp() + remaining);
                        randomFreeElement.setWeight(difference);
                    } else {
                        setProcessFoodToFillUp(getAmountFoodToFillUp() + weightPrey);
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

    protected boolean isFoodHas(Area area) {
        Set<Class<? extends Organism>> preyClasses = area.getOrganismPrototypeFactory().getProbabilities().get(this.getClass()).keySet();
        return area.getAllAnimals().stream()
                .anyMatch(animal -> preyClasses.contains(animal.getClass()) && !animal.isDead());
    }

    @SuppressWarnings("unchecked")
    public boolean isSearchedFood(Area area) {
        Map<Class<? extends Organism>, Integer> preyToChanceMap = area.getOrganismPrototypeFactory().getProbabilities().get(this.getClass());
        Set<Class<? extends Organism>> preyClasses = preyToChanceMap.keySet();

        Set<? extends Organism> predatorSet = area.getAnimalsByType(this.getClass());
        int countPredator = predatorSet != null ? predatorSet.size() : 0;

        AtomicInteger countPrey = new AtomicInteger(0);

        preyClasses.forEach(animal -> {
            if (animal == null) {
                return;
            }

            Set<? extends Organism> preySet = area.getAnimalsByType((Class<? extends Animal>) animal);
            if (preySet != null) {
                // Count only living prey to avoid spinning on dead-but-not-yet-cleaned animals.
                long living = preySet.stream()
                        .filter(organism -> !organism.isDead())
                        .count();
                countPrey.addAndGet((int) living);
            }
        });

        if (countPrey.get() == 0) {
            return false;
        }

        if (countPredator < countPrey.get()) {
            return true;
        } else {
            int i = ThreadLocalRandom.current().nextInt(1, 100);
            return i > 50;
        }
    }

    public <T extends Organism> T getRandomFreeElement(Set<T> allAnimals, Set<Class<? extends Organism>> preyClasses) {
        if (allAnimals == null || allAnimals.isEmpty()) return null;

        List<T> list = allAnimals.stream()
                .filter(animal -> preyClasses.contains(animal.getClass()))
                .filter(animal -> !animal.isDead())   // skip already-dead prey — prevents infinite loop
                .collect(Collectors.toList());

        return getRamdomElement(list);
    }
}
