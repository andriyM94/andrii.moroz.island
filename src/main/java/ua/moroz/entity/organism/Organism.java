package ua.moroz.entity.organism;

import ua.moroz.entity.island.Area;

import java.util.concurrent.locks.ReentrantLock;

public interface Organism {
    <T> T reproduce(Area area);
    boolean isDead();
    void setDead(boolean isDead);
    ReentrantLock getLock();
    double getWeight();
    void setWeight(double weight);
}
