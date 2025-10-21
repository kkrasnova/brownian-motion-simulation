import java.util.Scanner;
import java.util.Locale;

public class Cells1 {
    private static int[] cells;
    private static int N;                 // кількість клітинок
    private static int K;                 // кількість атомів
    private static double p;              // поріг імовірності
    private static volatile boolean running = true;
    private static Thread[] threads;

    // Грубозернисте блокування всього масиву
    private static final Object cellsLock = new Object();

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US); // десятковий розділювач — крапка

        // --- Ввід параметрів: або з аргументів, або з консолі ---
        if (args.length == 3) {
            try {
                N = Integer.parseInt(args[0]);
                K = Integer.parseInt(args[1]);
                p = Double.parseDouble(args[2]);
                System.out.printf("Args mode: N=%d, K=%d, p=%.3f%n", N, K, p);
            } catch (Exception ex) {
                System.err.println("Usage: java Cells1 <N> <K> <p>");
                return;
            }
        } else {
            Scanner sc = new Scanner(System.in).useLocale(Locale.US);
            System.out.print("Введіть кількість клітинок (N): ");
            N = sc.nextInt();
            System.out.print("Введіть кількість атомів (K): ");
            K = sc.nextInt();
            System.out.print("Введіть імовірність p (0..1): ");
            p = sc.nextDouble();
            sc.close();
            System.out.printf("Input mode: N=%d, K=%d, p=%.3f%n", N, K, p);
        }

        if (N <= 0 || K < 0 || p < 0.0 || p > 1.0) {
            System.err.println("Помилка параметрів: N>0, K>=0, 0<=p<=1");
            return;
        }

        // --- Ініціалізація стану ---
        cells = new int[N];
        synchronized (cellsLock) {
            cells[0] = K; // всі атоми стартують у лівій клітинці
        }

        System.out.println("\n=== Моделювання броунівського руху (версія з блокуванням) ===");
        System.out.println("Початковий стан:");
        printState();

        // --- Запуск K потоків (по одному на атом) ---
        threads = new Thread[K];
        for (int i = 0; i < K; i++) {
            threads[i] = new Thread(new AtomThread(i), "Atom-" + i);
            threads[i].start();
        }

        // --- 60 “моментальних знімків” щосекунди ---
        for (int second = 1; second <= 60; second++) {
            Thread.sleep(1000);
            System.out.println("\nСтан після " + second + " секунд:");
            printState();
        }

        // --- Зупинка потоків і очікування завершення ---
        running = false;
        for (Thread t : threads) t.join();

        // --- Фінальна перевірка інваріанта ---
        int totalAtoms;
        synchronized (cellsLock) {
            totalAtoms = 0;
            for (int i = 0; i < N; i++) totalAtoms += cells[i];
        }

        System.out.println("\n=== Фінальний стан ===");
        printState();
        System.out.println("Загальна кількість атомів: " + totalAtoms + " (очікувалось: " + K + ")");
        if (totalAtoms == K) {
            System.out.println("✓ Кількість атомів збережена коректно");
        } else {
            System.out.println("✗ ПОМИЛКА: Кількість атомів не збережена! Різниця: " + (K - totalAtoms));
        }
    }

    // Метод доступу 
    public static int getcell(int i) {
        return getCell(i);
    }

    public static int getCell(int i) {
        synchronized (cellsLock) {
            return cells[i];
        }
    }

    private static void printState() {
        synchronized (cellsLock) {
            StringBuilder sb = new StringBuilder("Клітинки: ");
            for (int i = 0; i < N; i++) {
                if (i > 0) sb.append(' ');
                sb.append('[').append(i).append(':').append(cells[i]).append(']');
            }
            System.out.println(sb);
        }
    }

    // Потік, що моделює один атом
    static class AtomThread implements Runnable {
        private int position = 0; // стартуємо з лівого краю
        private final int atomId;

        public AtomThread(int atomId) {
            this.atomId = atomId;
        }

        @Override
        public void run() {
            while (running) {
                try {
                    // Трішки “yield”, аби не душити CPU
                    Thread.sleep(1);

                    // Вибір напряму робимо ПОЗА критичним розділом
                    double m = Math.random();       // m ∈ [0,1)
                    boolean moveRight = (m > p);    // якщо m > p — вправо, інакше — вліво

                    synchronized (cellsLock) {
                        if (moveRight) {
                            if (position < N - 1) {
                                cells[position]--; // вийшли зі старої
                                position++;        // оновили позицію
                                cells[position]++; // зайшли в нову
                            }
                            // на правому краї — “віддзеркалення”: лишаємось на місці
                        } else {
                            if (position > 0) {
                                cells[position]--;
                                position--;
                                cells[position]++;
                            }
                            // на лівому краї — “віддзеркалення”: лишаємось на місці
                        }
                    }
                } catch (InterruptedException ie) {
                    // коректне завершення при перериванні
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}
