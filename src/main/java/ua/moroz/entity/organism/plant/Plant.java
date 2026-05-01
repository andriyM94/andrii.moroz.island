package ua.moroz.entity.organism.plant;

import ua.moroz.entity.organism.Organism;

public abstract class Plant implements Organism {
    public abstract double getWeight();
    public abstract void setWeight(double weight);
    public abstract void setDead(boolean isDead);
}
