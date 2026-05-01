package ua.moroz.entity.island;

import lombok.Getter;
import lombok.ToString;
import ua.moroz.app.factory.AreaFactory;

@ToString
public class Island {
    @Getter
    private Area[][] areas;
    private int width;
    private int height;
    private final AreaFactory areaFactory;


    public Island(AreaFactory areaFactory) {
        this.areaFactory = areaFactory;
    }

    public void initialize(int width, int height) {
        this.width = width;
        this.height = height;
        areas = createAreas();
    }

    private Area[][] createAreas() {
        Area[][] areas = new Area[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                areas[y][x] = areaFactory.createArea(x, y);
            }
        }

        return areas;
    }

    public Area getArea(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IllegalArgumentException("Invalid coordinates: (" + x + ", " + y + ")");
        }

        Area area = areas[y][x];
        area.getLock().lock();
        return area;
    }
}
