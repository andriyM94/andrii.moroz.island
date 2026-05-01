package ua.moroz.app.configuration;

import lombok.Getter;
import org.reflections.Reflections;
import ua.moroz.app.anotation.GameObjectEntity;
import ua.moroz.app.factory.OrganismPrototypeFactory;
import ua.moroz.entity.organism.Organism;

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Set;
import java.util.stream.Collectors;

public class AppConfiguration {

    @Getter
    private final OrganismPrototypeFactory organismPrototypeFactory;
    private final Reflections reflections;

    public AppConfiguration(
            OrganismPrototypeFactory organismPrototypeFactory,
            Reflections reflections) {
        this.organismPrototypeFactory = organismPrototypeFactory;
        this.reflections = reflections;

    }

    public void init() {
        organismPrototypeFactory.init(getAllCameObjects());
    }

    private Set<Class<? extends Organism>> getAllCameObjects() {
        return reflections.getSubTypesOf(Organism.class)
                .stream()
                .filter((obj) -> obj.isAnnotationPresent(GameObjectEntity.class))
                .collect(Collectors.toSet());
    }

    public static File getFile(String fileName, ClassLoader classLoader) {
        URL resource = classLoader.getResource(fileName);
        File file = null;

        if (resource != null) {
            try {
                file = new File(resource.toURI());
            } catch (URISyntaxException e) {
                throw new RuntimeException(e);
            }
        }

        if (file == null) {
            throw new RuntimeException("Error file");
        }

        return file;
    }

}
