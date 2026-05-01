package ua.moroz.entity.organism.plant.grass;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ua.moroz.app.anotation.GameObjectEntity;
import ua.moroz.entity.island.Area;

import java.util.concurrent.locks.ReentrantLock;

@GameObjectEntity
@ToString
public class Clover extends Grass {
    private static int idCounter = 0;
    @Getter
    private final int id = idCounter++;
    @Getter
    @Setter
    private double weight = 1;

    @Getter
    @Setter
    private boolean isDead = false;

    private final ReentrantLock lock = new ReentrantLock();

    @Override
    @SuppressWarnings("unchecked")
    public Clover reproduce(Area area) {

        if (area != null) {
            return null;
        }

        return new Clover();
    }

    @Override
    public ReentrantLock getLock() {
        return lock;
    }
}
