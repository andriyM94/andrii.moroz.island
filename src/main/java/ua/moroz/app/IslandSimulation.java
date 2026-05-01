package ua.moroz.app;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;
import ua.moroz.app.configuration.AppConfiguration;
import ua.moroz.app.engine.AnimalEngine;
import ua.moroz.app.engine.IslandEngine;
import ua.moroz.app.engine.PlantEngine;
import ua.moroz.app.factory.AreaFactory;
import ua.moroz.app.factory.OrganismPrototypeFactory;
import ua.moroz.app.task.AnimalTask;
import ua.moroz.entity.island.Area;
import ua.moroz.entity.island.Island;
import ua.moroz.entity.organism.Organism;
import ua.moroz.entity.organism.animal.Animal;
import ua.moroz.entity.organism.plant.Plant;

import javax.annotation.Nonnull;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class IslandSimulation {
    private final ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(
            Runtime.getRuntime().availableProcessors()
    );
    private final ExecutorService orchestratorExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService animalTaskExecutor = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors()
    );
    private final Island island;
    private final PlantEngine plantEngine;
    private final IslandEngine islandEngine;
    private final AtomicInteger simulationDays = new AtomicInteger(0);
    private final Map<String, Integer> configurations;
    private final Map<String, String> mapOrganismSimbol;
    private final AnimalEngine animalEngine;
    private final CLI cli;

    // Stores counts from the previous statistics render to calculate deltas.
    private final Map<Class<? extends Organism>, Integer> previousStat = new HashMap<>();

    private static final String ANSI_BOLD  = "\u001B[1m";
    private static final String ANSI_GREEN = "\u001B[92m";
    private static final String ANSI_RED   = "\u001B[91m";
    private static final String ANSI_RESET = "\u001B[0m";

    public IslandSimulation(OrganismPrototypeFactory organismPrototypeFactory, AreaFactory areaFactory) {
        configurations = loadConfigurations();
        mapOrganismSimbol = loadMapOrganismSimbol();
        cli = new CLI(areaFactory, configurations, mapOrganismSimbol);

        island = new Island(areaFactory);

        this.plantEngine = new PlantEngine(island, organismPrototypeFactory);
        this.islandEngine = new IslandEngine(island);
        this.animalEngine = new AnimalEngine(island);
    }

    private Map<String, String> loadMapOrganismSimbol() {
        ObjectMapper mapper = new YAMLMapper();

        File file = AppConfiguration.getFile("organism_simbols.yaml", this.getClass().getClassLoader());

        TypeReference<Map<String, String>> valueTypeRef = new TypeReference<>() {};

        return mapper.readValue(file, valueTypeRef);
    }

    private Map<String, Integer> loadConfigurations() {
        ObjectMapper mapper = new YAMLMapper();

        File file = AppConfiguration.getFile("island_simulation_conf.yaml", this.getClass().getClassLoader());

        TypeReference<Map<String, Integer>> valueTypeRef = new TypeReference<>() {};

        return mapper.readValue(file, valueTypeRef);
    }

    public void start() {
        CLI.SimulationAction action = cli.run();

        if (action == CLI.SimulationAction.EXIT) {
            return;
        }

        island.initialize(configurations.get("width"), configurations.get("height"));

        islandEngine.fillAllArea();

        printStatistics();


        scheduledExecutorService.scheduleAtFixedRate(
                plantEngine::growPlants, 0, configurations.get("plant_rebirth_frequency"), TimeUnit.SECONDS
        );

        scheduledExecutorService.scheduleAtFixedRate(
                this::printStatistics, 0, configurations.get("displaying_statistics_frequency"), TimeUnit.SECONDS
        );

        orchestratorExecutor.submit(this::runAnimalsTasks);

    }

    private void runAnimalsTasks() {
        while (!animalTaskExecutor.isShutdown()) {
            simulationDays.incrementAndGet();

            List<CompletableFuture<Void>> futures = new ArrayList<>();

            for (Area[] areaLine : island.getAreas()) {
                for (Area currentArea : areaLine) {
                    List<Animal> animals = new ArrayList<>(currentArea.getAllAnimals());

                    for (Animal animal : animals) {
                        if (!animal.isDead()) {
                            CompletableFuture<Void> future = CompletableFuture.runAsync(
                                    new AnimalTask<>(animal, currentArea, island),
                                    animalTaskExecutor
                            );
                            futures.add(future);
                        }
                    }
                }
            }

            try {
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            } catch (Exception e) {
                // Log and continue — an exception in one task must not kill the whole simulation.
                System.err.println("[ERROR] Exception in AnimalTask: " + e.getMessage());
            }

            // Clean dead animals in a single thread after all tasks finish,
            // avoiding concurrent HashSet modification.
            animalEngine.cleanDeadAnimals();

            plantEngine.cleanDeadPlants();

            checkStopCondition();
        }

    }

    private void printStatistics() {
        Map<Class<? extends Organism>, Integer> stat = islandEngine.getStat();

        Map<Class<? extends Organism>, Integer> plants = new HashMap<>();
        Map<Class<? extends Organism>, Integer> animals = new HashMap<>();

        stat.forEach((cls, count) -> {
            if (Plant.class.isAssignableFrom(cls)) {
                plants.put(cls, count);
            } else if (Animal.class.isAssignableFrom(cls)) {
                animals.put(cls, count);
            }
        });

        int totalPlants  = plants.values().stream().mapToInt(Integer::intValue).sum();
        int totalAnimals = animals.values().stream().mapToInt(Integer::intValue).sum();

        String border  = "╔" + "═".repeat(48) + "╗";
        String divider = "╠" + "═".repeat(48) + "╣";
        String footer  = "╚" + "═".repeat(48) + "╝";

        System.out.println(border);
        System.out.printf("║  %-44s  ║%n", "🌍  Island Statistics  —  Day " + simulationDays.get());
        System.out.println(divider);

        System.out.printf("║  %-44s  ║%n", "🌿  PLANTS  (total: " + totalPlants + ")");
        System.out.println("╠" + "─".repeat(48) + "╣");
        if (plants.isEmpty()) {
            System.out.printf("║  %-44s  ║%n", "  (no plants)");
        } else {
            plants.forEach((cls, count) -> System.out.println(buildOrganismLine(
                    mapOrganismSimbol.getOrDefault(cls.getSimpleName().toLowerCase(), "🌱"),
                    cls.getSimpleName(), count, cls)));
        }

        System.out.println(divider);
        System.out.printf("║  %-44s  ║%n", "🐾  ANIMALS  (total: " + totalAnimals + ")");
        System.out.println("╠" + "─".repeat(48) + "╣");
        if (animals.isEmpty()) {
            System.out.printf("║  %-44s  ║%n", "  (no animals)");
        } else {
            animals.forEach((cls, count) -> System.out.println(buildOrganismLine(
                    mapOrganismSimbol.getOrDefault(cls.getSimpleName().toLowerCase(), "🐾"),
                    cls.getSimpleName(), count, cls)));
        }

        System.out.println(footer);
        System.out.println();

        // Save current counts for delta calculation on the next call.
        previousStat.clear();
        previousStat.putAll(stat);
    }

    private String buildOrganismLine(String symbol, String name, int count, Class<?> cls) {
        // --- Name: 18 chars, left-aligned ---
        String namePart = name.length() <= 18
                ? name + " ".repeat(18 - name.length())
                : name.substring(0, 18);

        // --- Delta: 12 chars, centered, coloured ---
        Integer prev = previousStat.get(cls);
        String deltaPart = getDeltaPart(count, prev);

        // --- Count: 10 chars, right-aligned, bold ---
        String countStr  = String.valueOf(count);
        int    cPad      = Math.max(0, 10 - countStr.length());
        String countPart = " ".repeat(cPad) + ANSI_BOLD + countStr + ANSI_RESET;

        return "║  " + symbol + "  " + namePart + deltaPart + countPart + "  ║";
    }

    @Nonnull
    private String getDeltaPart(int count, Integer prev) {
        String deltaVisible;
        String deltaAnsi;

        if (prev == null) {
            deltaVisible = "";
            deltaAnsi    = "";
        } else {
            int d = count - prev;
            if (d > 0) {
                deltaVisible = "▲ +" + d;
                deltaAnsi    = ANSI_GREEN + deltaVisible + ANSI_RESET;
            } else if (d < 0) {
                deltaVisible = "▼ " + d;
                deltaAnsi    = ANSI_RED + deltaVisible + ANSI_RESET;
            } else {
                deltaVisible = "─";
                deltaAnsi    = deltaVisible;
            }
        }

        int dPad   = Math.max(0, 12 - deltaVisible.length());
        int dLeft  = dPad / 2;
        int dRight = dPad - dLeft;

        return " ".repeat(dLeft) + deltaAnsi + " ".repeat(dRight);
    }

    private void checkStopCondition() {
        if (islandEngine.getTotalOrganisms().get() == 0) {
            System.out.println("No animals in Island");

            shutdownAllExecutors();
        }

        if (orchestratorExecutor.isShutdown()) {
            printStatistics();
        }
    }

    private void shutdownAllExecutors() {
        orchestratorExecutor.shutdown();
        animalTaskExecutor.shutdown();
        scheduledExecutorService.shutdown();
    }
}
