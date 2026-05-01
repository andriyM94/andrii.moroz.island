package ua.moroz.entity.island;

import lombok.*;
import ua.moroz.app.factory.OrganismPrototypeFactory;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;
import ua.moroz.entity.organism.plant.Plant;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

// NOTE: All organism sets MUST be thread-safe (ConcurrentHashMap.newKeySet()), because:
// - AnimalTask threads iterate/read sets concurrently in eat() via getPlants()/getAllAnimals()
// - PlantEngine.growPlants() adds to the Clover set from a ScheduledExecutorService thread
// Using a plain HashSet causes ConcurrentModificationException, silently kills the orchestrator.

@ToString
public class Area {
    private static int idCounter = 0;
    @Getter
    private final int id = idCounter++;
    @Getter
    private final int x;
    @Getter
    private final int y;
    @Getter
    private final Map<Class<? extends Organism>, Set<? extends Organism>> organisms = new ConcurrentHashMap<>();
    @Getter
    private final OrganismPrototypeFactory organismPrototypeFactory;
    @Getter
    private final Map<Class<? extends Organism>, Integer> typeOrganismToMaxCountInArea;

    @Getter
    private final ReentrantLock lock = new ReentrantLock();

    public Area(int x, int y, OrganismPrototypeFactory organismPrototypeFactory,
                Map<Class<? extends Organism>, Integer> typeOrganismToMaxCountInArea) {
        this.organismPrototypeFactory = organismPrototypeFactory;
        this.typeOrganismToMaxCountInArea = typeOrganismToMaxCountInArea;
        this.x = x;
        this.y = y;
    }

    public void populate() {
        typeOrganismToMaxCountInArea.forEach((type, maxCount) -> {
            Set<? extends Organism> setCurrentOrganism = createOrganismSet(type, maxCount);

            if (!setCurrentOrganism.isEmpty()) {
                organisms.put(type, setCurrentOrganism);
            }
        });
    }

    private <T extends Organism> Set<T> createOrganismSet(Class<T> type, int maxCount) {
        int random = ThreadLocalRandom.current().nextInt(type.isAssignableFrom(Plant.class) ? (maxCount / 2) : 0, maxCount);
        // Use a thread-safe set: AnimalTask threads and the growPlants scheduled thread
        // can access the same set concurrently, so HashSet is not safe here.
        Set<T> set = ConcurrentHashMap.newKeySet();

        for (int i = 0; i < random; i++) {
            set.add(organismPrototypeFactory.create(type));
        }

        return set;
    }

    public Set<? extends Plant> getPlants() {
        return organisms.entrySet().stream()
                .filter(entry -> Plant.class.isAssignableFrom(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .map(organism -> (Plant) organism)
                .collect(Collectors.toSet());
    }

    @SuppressWarnings("unchecked")
    public Set<Animal> getAllAnimals() {
        return (Set<Animal>) organisms.entrySet().stream()
            .filter(entry -> !Plant.class.isAssignableFrom(entry.getKey()))
            .flatMap(entry -> entry.getValue().stream())
            .collect(Collectors.toSet());
    }

    public Set<? extends Organism> getAnimalsByType(Class<? extends Animal> type) {
        return organisms.get(type);
    }

    @SuppressWarnings("unchecked")
    public <T extends Animal> void addAnimal(Class<T> type) {
        T animal = organismPrototypeFactory.create(type);
        Set<T> set = (Set<T>) organisms.computeIfAbsent(type, k -> ConcurrentHashMap.newKeySet());
        set.add(animal);
    }

    @SuppressWarnings("unchecked")
    public <T extends Animal> void addAnimalInstance(T animal) {
        Set<T> set = (Set<T>) organisms.computeIfAbsent(animal.getClass(), k -> ConcurrentHashMap.newKeySet());
        set.add(animal);
    }

    @SuppressWarnings("unchecked")
    public <T extends Animal> void removeAnimalInstance(T animal) {
        Set<T> set = (Set<T>) organisms.get(animal.getClass());
        if (set != null) {
            set.remove(animal);
        }
    }
}
