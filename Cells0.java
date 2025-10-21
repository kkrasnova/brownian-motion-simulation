import java.util.Scanner;
import java.util.concurrent.TimeUnit;
import java.util.Locale;

public class Cells0 {
    private static int[] cells;
    private static int N;
    private static int K;
    private static double p;
    private static volatile boolean running = true;
    private static Thread[] threads;
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in).useLocale(Locale.US);
        
        System.out.println("=== Моделювання броунівського руху (версія без блокування) ===");
        System.out.print("Введіть кількість клітинок (N): ");
        N = scanner.nextInt();
        System.out.print("Введіть кількість атомів домішки (K): ");
        K = scanner.nextInt();
        System.out.print("Введіть ймовірність переходу вправо (p): ");
        try {
            p = scanner.nextDouble();
        } catch (Exception e) {
            System.out.println("Помилка введення. Спробуйте ввести число з крапкою (наприклад: 0.7)");
            System.out.print("Введіть ймовірність переходу вправо (p): ");
            p = scanner.nextDouble();
        }
        
        scanner.close();
        
        cells = new int[N];
        cells[0] = K;
        
        System.out.println("\nПочатковий стан:");
        printState();
        
        threads = new Thread[K];
        for (int i = 0; i < K; i++) {
            final int atomId = i;
            threads[i] = new Thread(new AtomThread(atomId));
            threads[i].start();
        }
        for (int second = 1; second <= 60; second++) {
            try {
                Thread.sleep(1000);
                System.out.println("\nСтан після " + second + " секунд:");
                printState();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        
        running = false;
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        
        int totalAtoms = 0;
        for (int i = 0; i < N; i++) {
            totalAtoms += cells[i];
        }
        
        System.out.println("\n=== Фінальний стан ===");
        printState();
        System.out.println("Загальна кількість атомів: " + totalAtoms + " (очікувалось: " + K + ")");
        
        if (totalAtoms == K) {
            System.out.println("✓ Кількість атомів збережена коректно");
        } else {
            System.out.println("✗ ПОМИЛКА: Кількість атомів не збережена! Втрачено: " + (K - totalAtoms));
        }
    }
    
    public static int getCell(int i) {
        return cells[i];
    }
    
    private static void printState() {
        System.out.print("Клітинки: ");
        for (int i = 0; i < N; i++) {
            System.out.print("[" + i + ":" + cells[i] + "] ");
        }
        System.out.println();
    }
    
    static class AtomThread implements Runnable {
        private int position;
        private final int atomId;
        
        public AtomThread(int atomId) {
            this.atomId = atomId;
            this.position = 0;
        }
        
        @Override
        public void run() {
            while (running) {
                try {
                    Thread.sleep(1);
                    double m = Math.random();
                    boolean moveRight = m > p;
                    if (moveRight) {
                        if (position < N - 1) {
                            cells[position]--;
                            position++;
                            cells[position]++;
                        }
                    } else {
                        if (position > 0) {
                            cells[position]--;
                            position--;
                            cells[position]++;
                        }
                    }
                    
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }
}
