package ua.moroz.app.task;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.animal.Animal;

public class AnimalTask<T extends Animal> implements Runnable {
    private final T animal;
    private final Area area;
    private final Island island;

    public AnimalTask(T animal, Area area, Island island) {
        this.animal = animal;
        this.area = area;
        this.island = island;
    }

    @Override
    public void run() {
        try {
            animal.lossSaturation();
            animal.lossHealth(1);

            animal.eat(area);
            animal.reproduce(area);
            animal.move(island, area);
        } catch (Exception e) {
            System.out.println("Error in AnimalTask: " + e.getMessage());
        }

        // NOTE: Dead animal removal is done by the orchestrator thread (IslandSimulation)
        //       after all tasks finish (after join()), to avoid concurrent HashSet modification.
    }
}
