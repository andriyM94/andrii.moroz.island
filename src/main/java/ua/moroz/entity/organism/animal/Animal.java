package ua.moroz.entity.organism.animal;

import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.Organism;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public abstract class Animal implements Organism {
    public abstract void eat(Area area);
    public abstract double getAmountFoodToFillUp();
    public abstract double getMaxWeight();
    public abstract void setWeight(double weight);
    public abstract double getProcessFoodToFillUp();
    public abstract void setProcessFoodToFillUp(double processFoodToFillUp);
    public abstract int getHp();
    public abstract void setHp(int hp);
    public abstract int getSaturation();
    public abstract void setSaturation(int saturation);
    public abstract int getId();
    public abstract int getCountCellsPerMove();
    protected abstract int getChanceReproduce();
    protected abstract <T> T createSelf();
    protected abstract boolean isFoodHas(Area area);
    protected abstract boolean isSearchedFood(Area area);

    public void lossHealth(int coefficient) {
        if (getSaturation() < 50) {
            setHp(getHp() - 10 * coefficient);
        } else if (getSaturation() == 100) {
            if (getHp() != 100) {
                setHp(getHp() + 10);
            }
        }

        if (getHp() <= 0) {
            setDead(true);
        }
    }

    public void lossSaturation() {
        setSaturation(getSaturation() - 10);
        if (getSaturation() <= 0) {
            lossHealth(5);
        }
    }

    @Override
    public <T> T reproduce(Area area) {
        if (area != null) {
            int maxCount = area.getTypeOrganismToMaxCountInArea().get(this.getClass());

            Set<? extends Organism> animalsByType = area.getAnimalsByType(this.getClass()).stream()
                    .filter(animal -> !animal.isDead())
                    .collect(Collectors.toSet());

            int chance = ThreadLocalRandom.current().nextInt(1, 100);

            boolean isReproduce =
                    (chance > getChanceReproduce()) &&
                            (getSaturation() > 50) &&
                            (getHp() > 70) && isFoodHas(area);

            if (animalsByType.size() >= 2 && animalsByType.size() < maxCount && isReproduce) {
                area.addAnimal(this.getClass());
                return null;
            }
            return null;
        }

        return createSelf();
    }

    public void move(Island island, Area start) {
        int maxY = island.getAreas().length;        // height — Y range [0, maxY)
        int maxX = island.getAreas()[0].length;     // width  — X range [0, maxX)

        ThreadLocalRandom random = ThreadLocalRandom.current();

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int[] currentDir = directions[random.nextInt(4)];

        for (int i = 1; i <= this.getCountCellsPerMove(); i++) {
            int x = start.getX() + currentDir[0];  // nextR is X
            int y = start.getY() + currentDir[1];  // nextC is Y

            if (x < 0 || x >= maxX || y < 0 || y >= maxY) {
                List<int[]> validDirs = new ArrayList<>();

                for (int[] d : directions) {
                    int r = start.getX() + d[0];
                    int c = start.getY() + d[1];
                    if (r >= 0 && r < maxX && c >= 0 && c < maxY) {
                        validDirs.add(d);
                    }
                }

                if (validDirs.isEmpty()) {
                    break; // surrounded — stay in place
                }

                currentDir = validDirs.get(random.nextInt(validDirs.size()));
                x = start.getX() + currentDir[0];
                y = start.getY() + currentDir[1];
            }

            Area area = island.getArea(x, y);

            int maxCountByType = area.getTypeOrganismToMaxCountInArea().get(this.getClass());
            Set<? extends Organism> animalsInDestination = area.getAnimalsByType(this.getClass());
            int size = animalsInDestination != null ? animalsInDestination.size() : 0;

            if (size < maxCountByType) {
                start.removeAnimalInstance(this);
                area.addAnimalInstance(this);
            }

            area.getLock().unlock();
        }
    }

    protected <T extends Organism> @Nullable T getRamdomElement(List<T> list) {
        if (list == null || list.isEmpty()) return null;

        Collections.shuffle(list);

        for (T element : list) {
            if (element.getLock().tryLock()) {
                // Re-check after acquiring the lock — another thread may have killed it.
                if (element.isDead()) {
                    element.getLock().unlock();
                    continue;
                }
                return element;
            }
        }

        return null;
    }
}
