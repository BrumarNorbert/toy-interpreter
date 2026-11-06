package interpreter.view;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.MyDictionary;
import interpreter.model.adt.MyList;
import interpreter.model.adt.MyStack;
import interpreter.model.stmt.IStmt;
import interpreter.repository.Repository;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class TextMenu {
    private final List<IStmt> programs;
    private final Scanner in = new Scanner(System.in);
    private int selected = -1; // index of the selected program, -1 = none

    public TextMenu(List<IStmt> programs) { this.programs = programs; }

    public void run() {
        try {
            while (true) {
                printMenu();
                String choice = in.nextLine().trim();
                switch (choice) {
                    case "1" -> selectProgram();
                    case "2" -> runSelected();
                    case "0" -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            }
        } catch (NoSuchElementException e) { // end of input (Ctrl+D)
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("\n---------- Toy interpreter ----------");
        System.out.println("1. Select a program" + (selected >= 0 ? " (selected: Ex" + (selected + 1) + ")" : ""));
        System.out.println("2. Run the selected program");
        System.out.println("0. Exit");
        System.out.print("> ");
    }

    private void selectProgram() {
        for (int i = 0; i < programs.size(); i++)
            System.out.println("  " + (i + 1) + ") " + programs.get(i));
        System.out.print("Program number: ");
        try {
            int n = Integer.parseInt(in.nextLine().trim());
            if (n < 1 || n > programs.size()) System.out.println("No such program.");
            else selected = n - 1;
        } catch (NumberFormatException e) {
            System.out.println("Please enter a number.");
        }
    }

    private void runSelected() {
        if (selected < 0) {
            System.out.println("Select a program first.");
            return;
        }
        PrgState state = new PrgState(new MyStack<>(), new MyDictionary<>(), new MyList<>(),
                programs.get(selected));
        try {
            new Controller(new Repository(state), true).allStep();
        } catch (MyException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
