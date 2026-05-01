package ua.moroz;

import org.reflections.Reflections;
import ua.moroz.app.configuration.AppConfiguration;
import ua.moroz.app.IslandSimulation;
import ua.moroz.app.factory.AreaFactory;
import ua.moroz.app.factory.OrganismPrototypeFactory;

public class Main {
    public static void main(String[] args) {
        Reflections reflections = new Reflections("ua.moroz");
        OrganismPrototypeFactory organismPrototypeFactory = new OrganismPrototypeFactory();

        AppConfiguration appConfiguration = new AppConfiguration(organismPrototypeFactory, reflections);

        appConfiguration.init();

        AreaFactory areaFactory = new AreaFactory(organismPrototypeFactory);

        IslandSimulation islandSimulation = new IslandSimulation(organismPrototypeFactory, areaFactory);

        islandSimulation.start();
    }
}
