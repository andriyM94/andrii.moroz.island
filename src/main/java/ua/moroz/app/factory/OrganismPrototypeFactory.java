package ua.moroz.app.factory;

import lombok.Getter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;
import ua.moroz.app.configuration.AppConfiguration;
import ua.moroz.entity.organism.Organism;

import java.io.File;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class OrganismPrototypeFactory {
    @Getter
    private final Map<Class<? extends Organism>, Organism> prototypes = new HashMap<>();
    private final Map<String, Class<? extends Organism>> REGISTRY = new HashMap<>();
    @Getter
    private final Map<Class<? extends Organism>, Map<Class<? extends Organism>, Integer>> probabilities = new HashMap<>();

    private void registryPrototype(Set<Class<? extends Organism>> organismClasses) {
        organismClasses
                .forEach(organismClass ->
                    REGISTRY.put(organismClass.getSimpleName().toLowerCase(), organismClass)
                );
    }

    private void loadPrototype() {
        REGISTRY.forEach((name, organismClass) -> {
            try {
                Constructor<? extends Organism> constructor = organismClass.getDeclaredConstructor();
                constructor.setAccessible(true);
                Organism newOrganism = constructor.newInstance();
                prototypes.put(organismClass, newOrganism);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public Class<? extends Organism> getClassByName(String name) {
        return REGISTRY.get(name.toLowerCase());
    }

    public <T> T create(Class<T> clazz) {
        if (!prototypes.containsKey(clazz)) {
            throw new RuntimeException("No such class " + clazz.getSimpleName() + " in prototype");
        }

        return prototypes.get(clazz).reproduce(null);
    }

    public void init(Set<Class<? extends Organism>> organismClasses) {
        registryPrototype(organismClasses);
        loadPrototype();
        loadProbabilities();
    }

    private void loadProbabilities() {
        ObjectMapper mapper = new YAMLMapper();

        File file = AppConfiguration.getFile("eating_probabilities_conf.yaml", this.getClass().getClassLoader());

        TypeReference<Map<String, Map<String, Integer>>> valueTypeRef = new TypeReference<>() {};

        Map<String, Map<String, Integer>> yamlData = mapper.readValue(file, valueTypeRef);

        yamlData.forEach((predatorName, preyMap) -> {
            Class<? extends Organism> predatorClass = getClassByName(predatorName);

            if (predatorClass == null) {
                System.out.println("Predator class not found for name: " + predatorName + " — skipping.");
                return;
            }

            Map<Class<? extends Organism>, Integer> preyProbabilities = probabilities.computeIfAbsent(
                    predatorClass, k -> new HashMap<>()
            );

            preyMap.forEach((preyName, chance) -> {
                Class<? extends Organism> preyClass = getClassByName(preyName);
                if (preyClass == null) {
                    System.out.println("Prey class not found for name: " + preyName + " — skipping.");
                    return;
                }
                preyProbabilities.put(preyClass, chance);
            });
        });
    }
}
