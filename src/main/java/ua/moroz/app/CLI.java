package ua.moroz.app;

import lombok.AllArgsConstructor;
import ua.moroz.app.factory.AreaFactory;
import ua.moroz.entity.organism.animal.Animal;
import ua.moroz.entity.organism.plant.Plant;

import java.util.Comparator;
import java.util.Map;
import java.util.Scanner;

@AllArgsConstructor
public class CLI {

    public enum SimulationAction {
        RUN_SIMULATION,
        EXIT
    }

    private static final String BORDER    = "╔══════════════════════════════════════════════════╗";
    private static final String BORDER_B  = "╚══════════════════════════════════════════════════╝";
    private static final String SEPARATOR = "╠══════════════════════════════════════════════════╣";
    private static final String SIDE      = "║";

    private final AreaFactory areaFactory;
    private final Map<String, Integer> configurations;
    private final Map<String, String> mapOrganismSimbol;

    private final Scanner scanner = new Scanner(System.in);

    /**
     * Runs the interactive main menu.
     *
     * @return the action the caller should perform after the menu exits.
     */
    public SimulationAction run() {
        while (true) {
            printMainMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> { showIslandSize();             pauseForReturn(); }
                case "2" -> { changeIslandSize();           pauseForReturn(); }
                case "3" -> { showAnimalLimits();           pauseForReturn(); }
                case "4" -> { changeAnimalLimit();          pauseForReturn(); }
                case "5" -> { changeSimulationFrequencies(); pauseForReturn(); }
                case "6" -> { printBanner("Starting full simulation…"); return SimulationAction.RUN_SIMULATION; }
                case "0" -> { printBanner("Goodbye!");                  return SimulationAction.EXIT; }
                default  -> printWarning("Unknown option '" + choice + "'. Please enter a number from the menu.");
            }
        }
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println(BORDER);
        printRow("          🌿  ISLAND SIMULATOR  🌿");
        System.out.println(SEPARATOR);
        printRow("  [1]  Show island dimensions");
        printRow("  [2]  Change island dimensions");
        System.out.println(SEPARATOR);
        printRow("  [3]  Show animal limits per zone");
        printRow("  [4]  Change animal limit per zone");
        System.out.println(SEPARATOR);
        printRow("  [5]  Change simulation frequencies");
        printRow("  [6]  Start full simulation");
        System.out.println(SEPARATOR);
        printRow("  [0]  Exit");
        System.out.println(BORDER_B);
        System.out.print("  → Your choice: ");
    }

    private void printRow(String text) {
        // pad to fixed inner width of 50 chars
        System.out.printf("%s %-48s %s%n", SIDE, text, SIDE);
    }

    private void printBanner(String message) {
        System.out.println();
        System.out.println("  ✔  " + message);
        System.out.println();
    }

    private void printWarning(String message) {
        System.out.println();
        System.out.println("  ⚠  " + message);
        System.out.println();
    }

    private void showIslandSize() {
        int width  = configurations.getOrDefault("width",  0);
        int height = configurations.getOrDefault("height", 0);

        System.out.println();
        System.out.println(BORDER);

        printRow("  Current Island Dimensions");

        System.out.println(SEPARATOR);

        printRow(String.format("  Width  : %d", width));
        printRow(String.format("  Height : %d", height));
        printRow(String.format("  Total zones  : %d", width * height));

        System.out.println(BORDER_B);
    }

    private void changeIslandSize() {
        System.out.println();
        System.out.println("  ── Change Island Dimensions ──────────────────────");

        int width  = promptPositiveInt("  New width  (current: " + configurations.getOrDefault("width",  0) + "): ");
        int height = promptPositiveInt("  New height (current: " + configurations.getOrDefault("height", 0) + "): ");

        configurations.put("width",  width);
        configurations.put("height", height);

        printBanner(String.format("Island size updated to %d × %d.", width, height));
    }

    private void showAnimalLimits() {
        Map<Class<? extends ua.moroz.entity.organism.Organism>, Integer> limits =
                areaFactory.getTypeOrganismToMaxCountInArea();

        System.out.println();
        System.out.println(BORDER);

        printRow("  Organism Limits per Zone");

        System.out.println(SEPARATOR);

        printRow("  🐾  ANIMALS");

        System.out.println(SEPARATOR);

        limits.entrySet().stream()
                .filter(e -> Animal.class.isAssignableFrom(e.getKey()))
                .sorted(Comparator.comparing(e -> e.getKey().getSimpleName()))
                .forEach(entry -> printLimitRow(entry.getKey(), entry.getValue()));

        System.out.println(SEPARATOR);

        printRow("  🌱  PLANTS");

        System.out.println(SEPARATOR);

        limits.entrySet().stream()
                .filter(e -> Plant.class.isAssignableFrom(e.getKey()))
                .sorted(Comparator.comparing(e -> e.getKey().getSimpleName()))
                .forEach(entry -> printLimitRow(entry.getKey(), entry.getValue()));

        System.out.println(BORDER_B);
    }

    private void printLimitRow(Class<?> cls, int limit) {
        String name   = cls.getSimpleName().toLowerCase();
        String symbol = mapOrganismSimbol.getOrDefault(name, "?");

        printRow(String.format("  %s %-14s : %d", symbol, capitalize(name), limit));
    }

    private void changeAnimalLimit() {
        Map<Class<? extends ua.moroz.entity.organism.Organism>, Integer> limits =
                areaFactory.getTypeOrganismToMaxCountInArea();

        System.out.println();
        System.out.println("  ── Change Animal Limit ───────────────────────────");

        Class<? extends ua.moroz.entity.organism.Organism> targetClass = null;

        while (targetClass == null) {
            System.out.print("  Enter organism name (e.g. wolf, rabbit, clover): ");
            String name = scanner.nextLine().trim().toLowerCase();

            targetClass = limits.keySet().stream()
                    .filter(cls -> cls.getSimpleName().equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null);

            if (targetClass == null) {
                System.out.println();
                System.out.println("  ⚠  Unknown organism '" + name + "'. Valid names are:");
                System.out.println();

                String animals = limits.keySet().stream()
                        .filter(Animal.class::isAssignableFrom)
                        .map(c -> c.getSimpleName().toLowerCase())
                        .sorted()
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("—");

                String plants = limits.keySet().stream()
                        .filter(Plant.class::isAssignableFrom)
                        .map(c -> c.getSimpleName().toLowerCase())
                        .sorted()
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("—");

                System.out.println("  🐾 Animals : " + animals);
                System.out.println("  🌱 Plants  : " + plants);
                System.out.println();
            }
        }

        String displayName = targetClass.getSimpleName().toLowerCase();

        int current  = limits.get(targetClass);
        int newLimit = promptPositiveInt(
                "  New max count per zone for '" + displayName + "' (current: " + current + "): ");

        limits.put(targetClass, newLimit);
        printBanner(String.format("Limit for '%s' updated to %d per zone.", capitalize(displayName), newLimit));
    }

    private void changeSimulationFrequencies() {
        System.out.println();
        System.out.println("  ── Change Simulation Frequencies ─────────────────");

        int plantFreq = promptPositiveInt(
                "  Plant rebirth frequency in seconds (current: "
                + configurations.getOrDefault("plant_rebirth_frequency", 0) + "): ");
        configurations.put("plant_rebirth_frequency", plantFreq);

        int statsFreq = promptPositiveInt(
                "  Statistics display frequency in seconds (current: "
                + configurations.getOrDefault("displaying_statistics_frequency", 0) + "): ");
        configurations.put("displaying_statistics_frequency", statsFreq);

        printBanner(String.format(
                "Frequencies updated: plant rebirth = %ds, statistics = %ds.", plantFreq, statsFreq));
    }

    private void pauseForReturn() {
        System.out.println();
        System.out.print("  Press Enter to return to the main menu...");
        scanner.nextLine();
    }

    private int promptPositiveInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value > 0) {
                    return value;
                }
                System.out.println("  ⚠  Value must be greater than 0. Try again.");
            } catch (NumberFormatException e) {
                System.out.println("  ⚠  Invalid number. Try again.");
            }
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }

        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
