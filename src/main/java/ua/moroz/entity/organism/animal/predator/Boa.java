package ua.moroz.entity.organism.animal.predator;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ua.moroz.app.anotation.GameObjectEntity;

import java.util.concurrent.locks.ReentrantLock;

@GameObjectEntity
@ToString
public class Boa extends Predator {
    private static int idCounter = 0;
    @Getter
    private final int id = idCounter++;
    @Getter
    private final double maxWeight = 15;

    @Getter
    @Setter
    private double weight = maxWeight;
    @Getter
    private final int countCellsPerMove = 1;
    @Getter
    private final double amountFoodToFillUp = 3;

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
    protected Boa createSelf() {
        return new Boa();
    }
}
