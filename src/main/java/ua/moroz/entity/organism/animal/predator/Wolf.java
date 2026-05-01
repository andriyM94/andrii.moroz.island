package ua.moroz.entity.organism.animal.predator;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import java.util.concurrent.locks.ReentrantLock;
import ua.moroz.app.anotation.GameObjectEntity;

@GameObjectEntity
@ToString
public class Wolf extends Predator {
    private static int idCounter = 0;
    @Getter
    private final int id = idCounter++;
    @Getter
    private final double maxWeight = 50;

    @Getter
    @Setter
    private double weight = maxWeight;
    @Getter
    private final int countCellsPerMove = 3;
    @Getter
    private final double amountFoodToFillUp = 8;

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
    protected Wolf createSelf() {
        return new Wolf();
    }
}
