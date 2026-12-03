import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // Data is stored in clinic.db; it is still there the next time the program runs
        try (ClinicSystem system = new ClinicSystem()) {
            new ConsoleApp(system, new Scanner(System.in), System.out).run();
        }
    }
}