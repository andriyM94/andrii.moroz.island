package ua.moroz.entity.organism.animal.herbivore;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import ua.moroz.app.anotation.GameObjectEntity;
import ua.moroz.entity.organism.Omnivorous;

import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@GameObjectEntity
@ToString
public class Mouse extends Herbivore implements Omnivorous {
    private static int idCounter = 0;
    @Getter
    private final int id = idCounter++;
    @Getter
    private final double maxWeight = 60;

    @Getter
    @Setter
    private double weight = maxWeight;
    @Getter
    private final int countCellsPerMove = 3;
    @Getter
    private final double amountFoodToFillUp = 10;

    @Getter
    @Setter
    private int hp = 100;

    @Getter
    @Setter
    private int saturation = 100;

    @Getter
    @Setter
    private double processFoodToFillUp = 0;

    @Getter
    @Setter
    private boolean isDead = false;

    @Getter
    private final ReentrantLock lock = new ReentrantLock();

    @Override
    @SuppressWarnings("unchecked")
    protected Mouse createSelf() {
        return new Mouse();
    }
}
