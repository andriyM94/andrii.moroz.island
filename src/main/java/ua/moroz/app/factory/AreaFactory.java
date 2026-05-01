package ua.moroz.app.factory;

import lombok.Getter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;
import ua.moroz.app.configuration.AppConfiguration;
import ua.moroz.entity.island.Area;
import ua.moroz.entity.organism.Organism;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class AreaFactory {
    private final OrganismPrototypeFactory organismPrototypeFactory;
    @Getter
    private final Map<Class<? extends Organism>, Integer> typeOrganismToMaxCountInArea;

    public AreaFactory(OrganismPrototypeFactory organismPrototypeFactory) {
        this.organismPrototypeFactory = organismPrototypeFactory;
        typeOrganismToMaxCountInArea = loadTypeOrganismToMaxCountInArea();

    }

    public Area createArea(int x, int y) {
        return new Area(x, y, organismPrototypeFactory, typeOrganismToMaxCountInArea);
    }

    private Map<Class<? extends Organism>, Integer> loadTypeOrganismToMaxCountInArea() {
        ObjectMapper mapper = new YAMLMapper();

        File file = AppConfiguration.getFile("area_animal_limits.yaml", this.getClass().getClassLoader());

        TypeReference<Map<String, Integer>> valueTypeRef = new TypeReference<>() {};

        Map<Class<? extends Organism>, Integer> result = new HashMap<>();
        mapper.readValue(file, valueTypeRef).forEach((nameAnimal, maxCount) ->
            {
                Class<? extends Organism> classByName = organismPrototypeFactory.getClassByName(nameAnimal);
                if (classByName == null) {
                    System.out.println("Organism not found in prototype factory: " + nameAnimal + " - skipping");
                    return;
                }
                result.put(organismPrototypeFactory.getClassByName(nameAnimal), maxCount);
            }
        );

        return result;
    }
}
